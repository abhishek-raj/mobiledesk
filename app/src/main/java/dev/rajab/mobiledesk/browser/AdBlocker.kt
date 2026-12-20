package dev.rajab.mobiledesk.browser

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/**
 * uBlock Origin, the ad and tracker blocker, bundled in assets/ublock as Mozilla signed it on
 * addons.mozilla.org (or, should that copy fail to install, downloaded from there). It is
 * installed on the first start and kept by Gecko across restarts; a newer bundled version
 * replaces an older installed one, and when the browser starts, at most once a day, Gecko asks
 * addons.mozilla.org for a newer one. The settings switch enables or disables it, never
 * removing it, so its settings and filter lists stay.
 *
 * Only uBlock Origin's own permission prompts (install, update) are accepted, without asking:
 * MobileDesk chose to bundle it. Any other extension a page tries to install is refused.
 *
 * Threading: main thread.
 */
class AdBlocker(context: Context, private val host: Host) {
    /** Where uBlock Origin's tabs and popup go: the window shown. */
    interface Host {
        /** Opens [url] in a new tab. */
        fun openTab(url: String)

        /** A new, unopened tab's session for the extension to load, selected if [select]; null if there is nowhere to put it. */
        fun newTab(select: Boolean): GeckoSession?

        /** Shows [popup] over the page; false if it cannot. */
        fun showPopup(popup: GeckoSession): Boolean

        fun closePopup()

        /** [extension] is installed or changed: tabs take its toolbar badge from now on. */
        fun onReady(extension: WebExtension)
    }

    enum class Status { NOT_STARTED, INSTALLING, READY, FAILED }

    data class State(
        val status: Status = Status.NOT_STARTED,
        val version: String? = null,
        val enabled: Boolean = false,
        val icon: Bitmap? = null,
    )

    private val preferences = context.getSharedPreferences("ad_blocker", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    var extension: WebExtension? = null
        private set

    private var runtime: GeckoRuntime? = null
    private var wantEnabled = true
    private var changingEnabled = false

    // The toolbar button's action, for opening the popup, and the popup while it is open.
    private var defaultAction: WebExtension.Action? = null
    private var popup: GeckoSession? = null

    private val prompts = object : WebExtensionController.PromptDelegate {
        override fun onInstallPromptRequest(
            extension: WebExtension,
            permissions: Array<String>,
            origins: Array<String>,
            dataCollectionPermissions: Array<String>,
        ): GeckoResult<WebExtension.PermissionPromptResponse> {
            val trusted = extension.id == ID
            // MobileDesk has no private tabs, so there is nothing to allow there.
            return GeckoResult.fromValue(WebExtension.PermissionPromptResponse(trusted, false, false))
        }

        override fun onUpdatePrompt(
            extension: WebExtension,
            newPermissions: Array<String>,
            newOrigins: Array<String>,
            newDataCollectionPermissions: Array<String>,
        ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(if (extension.id == ID) AllowOrDeny.ALLOW else AllowOrDeny.DENY)

        override fun onOptionalPrompt(
            extension: WebExtension,
            permissions: Array<String>,
            origins: Array<String>,
            dataCollectionPermissions: Array<String>,
        ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(if (extension.id == ID) AllowOrDeny.ALLOW else AllowOrDeny.DENY)
    }

    private val actions = object : WebExtension.ActionDelegate {
        override fun onBrowserAction(extension: WebExtension, session: GeckoSession?, action: WebExtension.Action) {
            if (session == null) defaultAction = action
        }

        override fun onTogglePopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? =
            openPopup(toggle = true)

        override fun onOpenPopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? =
            openPopup(toggle = false)
    }

    private val tabs = object : WebExtension.TabDelegate {
        override fun onNewTab(extension: WebExtension, createDetails: WebExtension.CreateTabDetails): GeckoResult<GeckoSession>? =
            host.newTab(select = createDetails.active != false)?.let { GeckoResult.fromValue(it) }

        override fun onOpenOptionsPage(extension: WebExtension) {
            openDashboard()
        }
    }

    /** Installs uBlock Origin if needed, once the browser engine has started. */
    fun start(runtime: GeckoRuntime) {
        if (this.runtime != null) return
        this.runtime = runtime
        val controller = runtime.webExtensionController
        controller.promptDelegate = prompts
        _state.update { it.copy(status = Status.INSTALLING) }
        controller.list().accept(
            { list ->
                val installed = list?.firstOrNull { it.id == ID }
                if (installed != null && !ExtensionVersion.isNewer(BUNDLED_VERSION, installed.metaData.version)) {
                    onReady(installed)
                } else {
                    install(controller)
                }
            },
            { error -> fail("Could not list extensions", error) },
        )
    }

    /** Turns blocking on or off; uBlock Origin stays installed either way. */
    fun setEnabled(enabled: Boolean) {
        wantEnabled = enabled
        if (!enabled) host.closePopup()
        applyEnabled()
    }

    /** Opens uBlock Origin's dashboard (its settings and filter lists) in a new tab. */
    fun openDashboard(): Boolean {
        val ext = extension?.takeIf { it.metaData.enabled } ?: return false
        val url = ext.metaData.optionsPageUrl ?: return false
        host.openTab(url)
        return true
    }

    /** The toolbar button: opens uBlock Origin's popup for the page shown, or closes it. */
    fun togglePopup() {
        if (popup?.isOpen == true) {
            host.closePopup()
            return
        }
        val action = defaultAction
        if (action != null) action.click() else openDashboard()
    }

    /** The popup was closed (a click elsewhere, Esc, or the popup closed itself). */
    fun onPopupClosed(session: GeckoSession) {
        if (session.isOpen) session.close()
        if (popup === session) popup = null
    }

    /** Installs the bundled copy, or if that fails, the latest from addons.mozilla.org. */
    private fun install(controller: WebExtensionController, uri: String = BUNDLED_URI) {
        controller.install(uri).accept(
            { installed -> if (installed != null) onReady(installed) else fail("Install was cancelled", null) },
            { error ->
                if (uri == BUNDLED_URI) {
                    Log.w(TAG, "Could not install the bundled uBlock Origin; trying addons.mozilla.org", error)
                    install(controller, AMO_URI)
                } else {
                    fail("Could not install uBlock Origin", error)
                }
            },
        )
    }

    private fun onReady(installed: WebExtension) {
        extension = installed
        installed.setActionDelegate(actions)
        installed.setTabDelegate(tabs)
        host.onReady(installed)
        publish(installed)
        installed.metaData.icon?.getBitmap(ICON_SIZE_PX)?.accept(
            { bitmap -> _state.update { it.copy(icon = bitmap) } },
            { error -> Log.w(TAG, "No uBlock Origin icon", error) },
        )
        applyEnabled()
        checkForUpdate(installed)
    }

    private fun applyEnabled() {
        val ext = extension ?: return
        val controller = runtime?.webExtensionController ?: return
        if (changingEnabled || ext.metaData.enabled == wantEnabled) return
        changingEnabled = true
        val source = WebExtensionController.EnableSource.USER
        val change = if (wantEnabled) controller.enable(ext, source) else controller.disable(ext, source)
        change.accept(
            { changed ->
                changingEnabled = false
                if (changed != null) {
                    extension = changed
                    changed.setActionDelegate(actions)
                    changed.setTabDelegate(tabs)
                    host.onReady(changed)
                    publish(changed)
                }
                // The switch may have moved again meanwhile.
                applyEnabled()
            },
            { error ->
                changingEnabled = false
                Log.w(TAG, "Could not ${if (wantEnabled) "enable" else "disable"} uBlock Origin", error)
            },
        )
    }

    private fun checkForUpdate(installed: WebExtension) {
        val now = System.currentTimeMillis()
        val last = preferences.getLong(KEY_LAST_UPDATE_CHECK, 0)
        if (now - last in 0 until UPDATE_INTERVAL_MS) return
        preferences.edit { putLong(KEY_LAST_UPDATE_CHECK, now) }
        val controller = runtime?.webExtensionController ?: return
        controller.update(installed).accept(
            { updated -> if (updated != null) onReady(updated) },
            { error -> Log.w(TAG, "Could not check for a uBlock Origin update", error) },
        )
    }

    private fun openPopup(toggle: Boolean): GeckoResult<GeckoSession>? {
        if (popup?.isOpen == true) {
            if (toggle) host.closePopup()
            return null
        }
        val runtime = runtime ?: return null
        val session = GeckoSession()
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onCloseRequest(session: GeckoSession) = host.closePopup()
        }
        session.open(runtime)
        if (!host.showPopup(session)) {
            session.close()
            return null
        }
        popup = session
        return GeckoResult.fromValue(session)
    }

    private fun publish(ext: WebExtension) {
        _state.update { it.copy(status = Status.READY, version = ext.metaData.version, enabled = ext.metaData.enabled) }
    }

    private fun fail(message: String, error: Throwable?) {
        Log.w(TAG, message, error)
        _state.update { it.copy(status = Status.FAILED) }
    }

    private companion object {
        const val TAG = "AdBlocker"
        const val ID = "uBlock0@raymondhill.net"

        /** The version in assets/ublock; update both together. */
        const val BUNDLED_VERSION = "1.77.4"
        const val BUNDLED_URI = "resource://android/assets/ublock/ublock-origin.xpi"
        const val AMO_URI = "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
        const val ICON_SIZE_PX = 32
        const val KEY_LAST_UPDATE_CHECK = "last_update_check"
        const val UPDATE_INTERVAL_MS = 24 * 60 * 60 * 1000L
    }
}

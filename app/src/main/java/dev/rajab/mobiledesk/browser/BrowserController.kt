package dev.rajab.mobiledesk.browser

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import android.view.Surface
import dev.rajab.mobiledesk.display.FrameSize
import dev.rajab.mobiledesk.screen.VirtualScreen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.json.JSONObject
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension

/** The browser's windows in order, and which one is on the phone's screen (-1 if none). */
data class BrowserWindows(val windows: List<TabbedWindow>, val active: Int) {
    val activeWindow: TabbedWindow? get() = windows.getOrNull(active)
}

/**
 * Owns the browser: the GeckoView runtime, the virtual screen and the windows on it, each with
 * its own tabs. Which window the phone shows is up to the [placement]; the others are hidden
 * and paused. Windows
 * and tabs are saved as they change and restored when the browser starts again. Everything
 * starts on first use; the runtime is large and there can be only one per process.
 *
 * Threading: main thread only, as GeckoView requires.
 */
class BrowserController(private val context: Context) : TabbedWindow.Controller {
    /** Decides where windows are shown. */
    interface Placement {
        /** Shows [window] instead of the one shown now ([near], if not null). */
        fun showWindow(window: TabbedWindow, near: TabbedWindow?)

        /** The screen [window] is on, or null while it is hidden. */
        fun screenOf(window: TabbedWindow): String?
    }

    var placement: Placement? = null

    private var runtime: GeckoRuntime? = null

    override var extension: WebExtension? = null
        private set

    override val extensions = Extensions(
        context,
        object : Extensions.Host {
            // Options pages and the add-ons site, from the settings: in a normal window, as an
            // extension not allowed in private windows cannot show its pages there.
            override fun openTab(url: String): Boolean {
                val shown = shownWindow() ?: return false
                val window = normalWindowFor(shown)
                if (window !== shown) placement?.showWindow(window, near = shown)
                window.newTab(url)
                return true
            }

            // In the window shown, unless it is private and [extension] may not run there: then
            // in a normal window, which is shown.
            override fun newTab(extension: WebExtension, select: Boolean): GeckoSession? {
                val shown = shownWindow() ?: return null
                val window = if (shown.runsHere(extension)) shown else normalWindowFor(shown)
                if (window !== shown) placement?.showWindow(window, near = shown)
                return window.newTabForExtension(select)
            }

            override fun showPopup(popup: GeckoSession): Boolean = shownWindow()?.showExtensionPopup(popup) ?: false

            override fun closePopup() = windows.forEach(TabbedWindow::closeExtensionPopup)

            override fun onReady(extension: WebExtension) = windows.forEach { it.attachExtension(extension) }

            override fun onGone(extension: WebExtension) = windows.forEach { it.detachExtension(extension) }

            // In the window shown, or the first one, which shows it when it is shown.
            override fun ask(request: Extensions.PermissionRequest): GeckoResult<Boolean> =
                (shownWindow() ?: windows.firstOrNull())?.askExtension(request) ?: GeckoResult.fromValue(false)

            override fun onInstallFailed(name: String?, code: Int) {
                (shownWindow() ?: windows.firstOrNull())?.showExtensionInstallFailed(name, code)
            }
        },
    )

    private val _showLinkAddresses = MutableStateFlow(true)
    override val showLinkAddresses: StateFlow<Boolean> = _showLinkAddresses.asStateFlow()

    fun setShowLinkAddresses(show: Boolean) {
        _showLinkAddresses.value = show
    }

    override val places = Places(context)
    private val placesBridge = PlacesBridge(context, places)

    override fun onPlacesRequest(request: JSONObject, private: Boolean): GeckoResult<Any> = placesBridge.handle(request, private)

    private val certExceptions = CertExceptions()

    /** Forgets every "Accept the Risk and Continue" answer; [onDone] gets whether that worked. */
    fun clearCertificateExceptions(onDone: (Boolean) -> Unit) = certExceptions.clear(onDone)

    override val downloads = BrowserDownloads(context)
    override val clipboard = BrowserClipboard(context)
    private val zoomStore = ZoomStore(context)

    override fun zoomFor(site: String): Float = zoomStore.zoomFor(site)

    override fun setZoom(site: String, zoom: Float) = zoomStore.setZoom(site, zoom)

    override fun saveUrl(url: String, referrer: String?, private: Boolean) {
        val engine = runtime ?: return
        downloads.saveUrl(engine, url, referrer, private)
    }
    private val windows = mutableListOf<TabbedWindow>()
    private var nextWindowId = 1

    // The window shown, or -1.
    private var active = -1

    // The window that was focused when the browser was last saved, until it is first shown.
    private var restoredActive: TabbedWindow? = null

    private val _windows = MutableStateFlow(BrowserWindows(emptyList(), -1))
    val windowsState: StateFlow<BrowserWindows> = _windows.asStateFlow()

    /** The selected tab of the window shown, or null if there is none. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedTab: StateFlow<BrowserSession?> = _windows
        .flatMapLatest { state -> state.activeWindow?.tabs?.map { it.selectedTab } ?: flowOf(null) }
        .stateIn(MainScope(), SharingStarted.Eagerly, null)

    val isRunning: Boolean get() = windows.isNotEmpty()

    private val store = BrowserStateStore(context.filesDir)
    private val handler = Handler(Looper.getMainLooper())
    private val saveTask = Runnable(::save)

    // The virtual screen's size, which pages are also told the screen has.
    private var size = FrameSize(1280, 720)

    // The one virtual screen all windows are on, created with the first window, and where it renders.
    private var screen: VirtualScreen? = null
    private var surface: Surface? = null

    /** Starts the browser with the windows and tabs it had, or a new tab, if it is not running. */
    fun start() {
        if (windows.isNotEmpty()) return
        val saved = store.load()
        if (saved == null) {
            addWindow(restored = null).newTab()
        } else {
            saved.windows.forEach(::addWindow)
            restoredActive = windows.getOrNull(saved.activeWindow)
        }
        publish()
    }

    /**
     * A window to show on a screen that asks for the browser: the one last focused if it is
     * hidden, else another hidden one, else a new one. Starts the browser if needed.
     */
    fun windowToShow(): TabbedWindow {
        start()
        val hidden = windows.filter { placement?.screenOf(it) == null }
        return restoredActive?.takeIf { it in hidden }
            ?: hidden.firstOrNull()
            ?: addWindow(restored = null).also {
                publish()
                it.newTab()
                scheduleSave()
            }
    }

    /** Closes every window, saving them to come back next time. */
    fun close() {
        if (windows.isEmpty()) return
        handler.removeCallbacks(saveTask)
        save()
        windows.forEach(TabbedWindow::close)
        windows.clear()
        screen?.close()
        screen = null
        active = -1
        restoredActive = null
        publish()
    }

    override fun newWindow(from: TabbedWindow, url: String?, private: Boolean) {
        val window = addWindow(restored = null, private = private)
        publish()
        placement?.showWindow(window, near = from)
        window.newTab(url)
        scheduleSave()
    }

    /**
     * A normal window for a link from another app: [shown] if it is normal, else the last
     * normal window, or a new one; links from outside never open in a private window.
     */
    fun normalWindowFor(shown: TabbedWindow): TabbedWindow {
        if (!shown.isPrivate) return shown
        return windows.lastOrNull { !it.isPrivate } ?: addWindow(restored = null).also { publish() }
    }

    override fun closeWindow(window: TabbedWindow) {
        val index = windows.indexOf(window)
        if (index < 0) return
        // The last private window goes, so Gecko drops its data; a normal window takes its place.
        if (windows.size == 1 && window.isPrivate) newWindow(window, url = null, private = false)
        if (windows.size == 1) {
            // The browser keeps one window; closing it starts afresh, with its tabs reopenable.
            window.closeAllTabs()
            window.newTab()
            return
        }
        window.close()
        windows.removeAt(index)
        if (index < active) active-- else if (index == active) active = -1
        publish()
        scheduleSave()
    }

    /** Cycles through the windows that are hidden or on [from]'s screen. */
    override fun switchWindow(from: TabbedWindow, offset: Int) {
        val candidates = windows.filter { it === from || placement?.screenOf(it) == null }
        if (candidates.size < 2) return
        val index = candidates.indexOf(from)
        placement?.showWindow(candidates[Math.floorMod(index + offset, candidates.size)], near = from)
    }

    /** Shows window [index]. */
    fun selectWindow(index: Int) {
        windows.getOrNull(index)?.let { placement?.showWindow(it, near = null) }
    }

    /** The window shown changed (null: none is). */
    fun setFocusedWindow(window: TabbedWindow?) {
        val index = window?.let(windows::indexOf) ?: -1
        if (index == active) return
        active = index
        if (window != null) restoredActive = null
        publish()
        scheduleSave()
    }

    override fun onChanged() = scheduleSave()

    /** The virtual screen's size from now on, which pages are also told the screen has. */
    fun setSize(newSize: FrameSize) {
        if (newSize == size) return
        size = newSize
        // Before the resize, so pages reacting to it already read the new screen size.
        if (runtime != null) DesktopProfile.setScreenSize(newSize)
        screen?.resize(newSize)
        windows.forEach { it.onScreenResized(newSize) }
    }

    /** Renders the virtual screen into [target], or nowhere while it is null. */
    fun setSurface(target: Surface?) {
        surface = target
        screen?.attach(target)
    }

    fun debugSummary(): String {
        if (windows.isEmpty()) return "browser: not open"
        return "browser: windows=${windows.size} focused=$active\n" +
            windows.withIndex().joinToString("\n") { (index, window) ->
                "  window $index (${if (placement?.screenOf(window) == null) "hidden" else "shown"}): ${window.debugSummary()}"
            }
    }

    private fun addWindow(restored: SavedWindow?, private: Boolean = false): TabbedWindow =
        TabbedWindow(context, runtime(), nextWindowId++, screen(), this, restored, private).also { windows += it }

    private fun screen(): VirtualScreen = screen ?: VirtualScreen(context, size).also {
        it.attach(surface)
        screen = it
    }

    private fun shownWindow(): TabbedWindow? = windows.getOrNull(active)

    private fun publish() {
        windows.forEachIndexed { index, window ->
            window.setLabel(if (windows.size > 1) "${index + 1}/${windows.size}" else null)
        }
        _windows.value = BrowserWindows(windows.toList(), active)
    }

    // At most one save a second: pages that keep changing their title must not postpone it forever.
    private fun scheduleSave() {
        if (!handler.hasCallbacks(saveTask)) handler.postDelayed(saveTask, SAVE_DELAY_MS)
    }

    private fun save() {
        if (windows.isEmpty()) return
        val focused = if (active >= 0) active else restoredActive?.let(windows::indexOf) ?: 0
        // Private windows are never written down.
        val saving = windows.map { window ->
            window.takeIf { PrivateBrowsing.keeps(PrivateBrowsing.Kept.SESSION, it.isPrivate) }?.toSaved()
        }
        store.save(SavedBrowser.of(saving, focused.coerceAtLeast(0)))
    }

    private fun runtime(): GeckoRuntime = runtime ?: GeckoRuntime.create(
        context,
        DesktopProfile.apply(GeckoRuntimeSettings.Builder(), context.filesDir, size)
            .consoleOutput(false)
            // Each site in its own content process (site isolation), as in desktop Firefox.
            .fissionEnabled(true)
            // Plain HTTP pages are upgraded to HTTPS; an error page offers to continue without.
            .allowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY)
            .contentBlocking(
                ContentBlocking.Settings.Builder()
                    // Firefox's "Standard" protection, plus cryptominers and fingerprinters.
                    .antiTracking(
                        ContentBlocking.AntiTracking.DEFAULT or ContentBlocking.AntiTracking.CRYPTOMINING or
                            ContentBlocking.AntiTracking.FINGERPRINTING,
                    )
                    .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
                    .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
                    .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
                    .build(),
            )
            .build(),
    ).also {
        runtime = it
        ProcessLifecycleOwner.get().lifecycle.addObserver(saveOnPause)
        installExtension(it)
        extensions.start(it)
        FilePicker.clearOldUploads(context)
    }

    // Middle-click and Ctrl+click on links (assets/mobiledesk/extension). Tabs opened before it is
    // ready take its requests once it is.
    private fun installExtension(runtime: GeckoRuntime) {
        runtime.webExtensionController.ensureBuiltIn(EXTENSION_URI, EXTENSION_ID).accept(
            { installed ->
                if (installed == null) return@accept
                extension = installed
                // Its links, zoom, clipboard and pages work in private windows too.
                if (!installed.metaData.allowedInPrivateBrowsing) {
                    runtime.webExtensionController.setAllowedInPrivateBrowsing(installed, true)
                }
                BrowserHome.pagesBase = installed.metaData.baseUrl.trimEnd('/') + "/pages/"
                // Should Gecko deliver the browser pages' requests to the extension rather than their tab.
                installed.setMessageDelegate(
                    object : WebExtension.MessageDelegate {
                        override fun onMessage(nativeApp: String, message: Any, sender: WebExtension.MessageSender): GeckoResult<Any>? {
                            val request = message as? JSONObject ?: return null
                            val own = sender.environmentType == WebExtension.MessageSender.ENV_TYPE_EXTENSION &&
                                BrowserHome.pagesBase?.let { sender.url.startsWith(it) } == true
                            val private = sender.session?.settings?.usePrivateMode == true
                            return if (own && request.optString("type") == "places") placesBridge.handle(request, private) else null
                        }

                        // The background script's port, for what needs Gecko's privileged side.
                        override fun onConnect(port: WebExtension.Port) {
                            if (port.sender.environmentType == WebExtension.MessageSender.ENV_TYPE_EXTENSION &&
                                port.sender.session == null
                            ) {
                                certExceptions.attach(port)
                            }
                        }
                    },
                    "mobiledesk",
                )
                windows.forEach { it.attach(installed) }
            },
            { error -> Log.w(TAG, "Could not install the built-in extension", error) },
        )
    }

    // Android may end the app any time while it is in the background.
    private val saveOnPause = object : DefaultLifecycleObserver {
        override fun onPause(owner: LifecycleOwner) {
            handler.removeCallbacks(saveTask)
            save()
        }
    }

    private companion object {
        const val TAG = "BrowserController"
        const val EXTENSION_URI = "resource://android/assets/mobiledesk/extension/"
        const val EXTENSION_ID = "browser@mobiledesk.rajab.dev"
        const val SAVE_DELAY_MS = 1000L
    }
}

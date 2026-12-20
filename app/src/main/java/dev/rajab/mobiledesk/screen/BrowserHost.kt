package dev.rajab.mobiledesk.screen

import android.view.KeyEvent
import android.view.Surface
import dev.rajab.mobiledesk.browser.BrowserController
import dev.rajab.mobiledesk.browser.TabbedWindow
import dev.rajab.mobiledesk.display.CursorShape
import dev.rajab.mobiledesk.display.FrameSize
import dev.rajab.mobiledesk.display.PageSize
import dev.rajab.mobiledesk.input.MouseButton
import dev.rajab.mobiledesk.input.MouseSample
import dev.rajab.mobiledesk.input.StickyModifiers
import dev.rajab.mobiledesk.settings.DeskSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

/**
 * The phone's browser area: shows one browser window at a time, rendered into the area's
 * surface at the desktop size [PageSize] picks for the area and the settings, and sends the
 * pointer, keyboard and touches to it. Other windows stay hidden and paused until shown, e.g.
 * with Ctrl+Alt+→.
 *
 * Threading: main thread.
 */
class BrowserHost(
    private val browser: BrowserController,
    private val settings: StateFlow<DeskSettings>,
    scope: CoroutineScope,
) : BrowserController.Placement {
    private var area: FrameSize? = null

    /** The browser area's width in phone pixels, once laid out. */
    val areaWidth: Int? get() = area?.width
    private var surface: Surface? = null

    private val _shown = MutableStateFlow<TabbedWindow?>(null)
    private val shown: TabbedWindow? get() = _shown.value

    private val _pageSize = MutableStateFlow<FrameSize?>(null)

    /** The desktop size the browser draws at, in CSS pixels; null until the area is laid out. */
    val pageSize: StateFlow<FrameSize?> = _pageSize.asStateFlow()

    /** Whether the window shown is a private one. */
    val shownPrivate: StateFlow<Boolean> = _shown
        .map { it?.isPrivate == true }
        .stateIn(scope, SharingStarted.Eagerly, false)

    /** Where the pointer is on the shown window, if any. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val pointer: StateFlow<PointerPosition?> = _shown
        .flatMapLatest { window -> window?.input?.position ?: flowOf(null) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    /** The pointer's shape on the shown window. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val cursor: StateFlow<CursorShape> = _shown
        .flatMapLatest { window -> window?.input?.cursor ?: flowOf(CursorShape.ARROW) }
        .stateIn(scope, SharingStarted.Eagerly, CursorShape.ARROW)

    init {
        browser.placement = this
        scope.launch {
            settings.map { it.pageWidth to it.scalePercent }.distinctUntilChanged().collect { applySize() }
        }
        scope.launch {
            // The shown window closed (Ctrl+Shift+W): show another.
            browser.windowsState.collect { state ->
                val current = shown ?: return@collect
                if (current !in state.windows && browser.isRunning) {
                    _shown.value = null
                    showWindow(browser.windowToShow(), near = null)
                }
            }
        }
    }

    /** The browser area is [width] x [height] phone pixels; the browser starts once it is known. */
    fun setArea(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        area = FrameSize(width, height)
        applySize()
        if (shown == null) showWindow(browser.windowToShow(), near = null)
    }

    /** The browser area's surface, or null while it is not on screen. */
    fun setSurface(target: Surface?) {
        surface = target
        browser.setSurface(target)
        shown?.setShown(target != null)
    }

    override fun showWindow(window: TabbedWindow, near: TabbedWindow?) {
        val old = shown
        if (window === old) return
        buttons = 0
        window.setVisible(true)
        if (old != null) {
            old.input.release()
            old.setVisible(false)
            old.setShown(false)
        }
        _shown.value = window
        window.setShown(surface != null)
        browser.setFocusedWindow(window)
        openPendingLinks(window)
    }

    // Links from other apps that came before the browser had a window to show, e.g. on a cold start.
    private val pendingLinks = mutableListOf<String>()

    /**
     * Opens [url] (from another app) in a new, selected tab of the window shown; on a cold start,
     * once the browser has restored its windows and shows one.
     */
    fun openLink(url: String) {
        val window = shown
        if (window == null) {
            pendingLinks += url
            return
        }
        // Links from other apps open in a normal window, never a private one, as in Firefox.
        val target = browser.normalWindowFor(window)
        if (target !== window) showWindow(target, near = window)
        target.newTab(url)
    }

    private fun openPendingLinks(window: TabbedWindow) {
        if (pendingLinks.isEmpty()) return
        val links = pendingLinks.toList()
        pendingLinks.clear()
        links.forEach(window::newTab)
    }

    override fun screenOf(window: TabbedWindow): String? = if (window === shown) SCREEN else null

    /** The on-screen keyboard's sticky modifiers, which also apply to the next click (Ctrl+click). */
    var modifiers: StickyModifiers? = null

    // The mouse buttons held, to tell when a click starts and ends.
    private var buttons = 0

    fun mouse(sample: MouseSample) {
        val input = shown?.input ?: return
        val pressing = buttons == 0 && sample.buttonState != 0
        buttons = sample.buttonState
        if (pressing) input.mouseMetaState = modifiers?.consume() ?: 0
        input.onMouse(sample)
        if (buttons == 0) input.mouseMetaState = 0
    }

    fun key(event: KeyEvent) {
        shown?.input?.onKey(event)
    }

    /** Puts the pointer at ([x], [y]) in CSS pixels. */
    fun moveTo(x: Float, y: Float) {
        shown?.input?.moveTo(x, y)
    }

    fun click(button: MouseButton) {
        val input = shown?.input ?: return
        input.mouseMetaState = modifiers?.consume() ?: 0
        input.click(button)
        input.mouseMetaState = 0
    }

    /** A finger dragging on the page; see [WindowInput.onFinger]. */
    fun finger(action: Int, x: Float, y: Float) {
        shown?.input?.onFinger(action, x, y)
    }

    /** Releases held buttons, e.g. when the app leaves the screen. */
    fun release() {
        buttons = 0
        shown?.input?.release()
    }

    /** The phone's Back: the page's history, if it has any. */
    fun goBack(): Boolean {
        val tab = shown?.selectedTab ?: return false
        if (!tab.page.value.canGoBack) return false
        tab.goBack()
        return true
    }

    private fun applySize() {
        val area = area ?: return
        val current = settings.value
        val size = PageSize.of(area.width, area.height, current.pageWidth, current.scalePercent)
        if (size == _pageSize.value) return
        _pageSize.value = size
        browser.setSize(size)
    }

    private companion object {
        const val SCREEN = "phone"
    }
}

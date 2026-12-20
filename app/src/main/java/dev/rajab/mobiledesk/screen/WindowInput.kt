package dev.rajab.mobiledesk.screen

import android.content.Context
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import dev.rajab.mobiledesk.display.CursorShape
import dev.rajab.mobiledesk.display.FrameSize
import dev.rajab.mobiledesk.input.MouseButton
import dev.rajab.mobiledesk.input.MouseSample
import dev.rajab.mobiledesk.input.PointerAction
import dev.rajab.mobiledesk.input.PointerTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where the pointer is on a window's screen, in CSS pixels, and that screen's size. */
data class PointerPosition(val x: Float, val y: Float, val width: Int, val height: Int)

/**
 * Delivers the pointer pad, the on-screen keyboard and touches on the page to the window shown
 * on [screen], the way Android delivers a real mouse, keyboard and touchscreen: button presses
 * as touch events from a mouse, hover and the wheel as generic motion events, finger drags as
 * touchscreen events, and keys to the focused view. The window decides which of its views gets
 * each event, and which pointer icon shows: the page's (which Gecko sets on its view, e.g. a
 * hand over links) or another view's, as Android would for a real mouse.
 *
 * Threading: main thread.
 */
class WindowInput(screen: VirtualScreen, private val window: () -> View?) {
    private var pointer = PointerTracker(screen.size.width, screen.size.height)

    private val _position = MutableStateFlow(position())

    /** Where the pointer is, for drawing it over the page. */
    val position: StateFlow<PointerPosition> = _position.asStateFlow()

    private val _cursor = MutableStateFlow(CursorShape.ARROW)

    /** The pointer's shape where it is. */
    val cursor: StateFlow<CursorShape> = _cursor.asStateFlow()

    // Android's system pointer icons and their types, to tell which one a view asks for.
    private var systemIcons: List<Pair<PointerIcon, Int>>? = null

    // A finger drag on the page, delivered as touchscreen events: when it started.
    private var touchDownTime = 0L
    private var heldButtons = 0
    private var downTime = 0L

    // The keyboard's modifiers (Ctrl, Shift, Alt) now, which pages read on mouse events too,
    // e.g. for Ctrl+click and Shift+click.
    private var metaState = 0

    /** Sticky modifiers from the on-screen keyboard that apply to the mouse until its buttons are released. */
    var mouseMetaState = 0

    /** Where the pointer is, in screen pixels. */
    val pointerX: Float get() = pointer.x
    val pointerY: Float get() = pointer.y

    /** Key presses delivered, and how many the window handled. */
    var keysDelivered = 0
        private set
    var keysHandled = 0
        private set

    fun resize(size: FrameSize) {
        if (size.width == pointer.width && size.height == pointer.height) return
        release()
        // The pointer stays where it was, inside the new size.
        val (x, y) = pointer.x to pointer.y
        pointer = PointerTracker(size.width, size.height).apply { moveTo(x, y) }
        _position.value = position()
    }

    fun onMouse(sample: MouseSample) {
        for (action in pointer.process(sample)) {
            when (action) {
                is PointerAction.Moved -> {
                    _position.value = position()
                    dispatch(if (heldButtons == 0) MotionEvent.ACTION_HOVER_MOVE else MotionEvent.ACTION_MOVE)
                }
                is PointerAction.Pressed -> {
                    val first = heldButtons == 0
                    heldButtons = heldButtons or action.button.androidMask
                    if (first) {
                        downTime = SystemClock.uptimeMillis()
                        dispatch(MotionEvent.ACTION_DOWN)
                    } else {
                        dispatch(MotionEvent.ACTION_MOVE)
                    }
                }
                is PointerAction.Released -> {
                    heldButtons = heldButtons and action.button.androidMask.inv()
                    dispatch(if (heldButtons == 0) MotionEvent.ACTION_UP else MotionEvent.ACTION_MOVE)
                }
                is PointerAction.Scrolled -> dispatch(MotionEvent.ACTION_SCROLL, action.vertical, action.horizontal)
            }
        }
    }

    fun onKey(original: KeyEvent): Boolean {
        // The on-screen keyboard's sticky modifiers apply to the next key only, not to clicks.
        if (original.flags and KeyEvent.FLAG_SOFT_KEYBOARD == 0) metaState = original.metaState
        val target = window() ?: return false
        // A copy: views such as GeckoView may read it later, while the caller may reuse it.
        val handled = target.dispatchKeyEvent(KeyEvent(original))
        if (original.action == KeyEvent.ACTION_DOWN) {
            keysDelivered++
            if (handled) keysHandled++
        }
        return handled
    }

    /** Puts the pointer at ([x], [y]), e.g. where the page was tapped or a mouse points. */
    fun moveTo(x: Float, y: Float) {
        pointer.moveTo(x, y) ?: return
        _position.value = position()
        dispatch(if (heldButtons == 0) MotionEvent.ACTION_HOVER_MOVE else MotionEvent.ACTION_MOVE)
    }

    /** Clicks [button] where the pointer is, e.g. for a tap on the page. */
    fun click(button: MouseButton) {
        val held = heldButtons
        onMouse(MouseSample(0f, 0f, 0f, 0f, held or button.androidMask, hasAbsolute = false))
        onMouse(MouseSample(0f, 0f, 0f, 0f, held, hasAbsolute = false))
    }

    /**
     * A finger dragging on the page at ([x], [y]): [MotionEvent.ACTION_DOWN], MOVE, UP or CANCEL,
     * sent as a touchscreen's so the page pans (and flings) as under a finger.
     */
    fun onFinger(action: Int, x: Float, y: Float) {
        val target = window() ?: return
        val now = SystemClock.uptimeMillis()
        if (action == MotionEvent.ACTION_DOWN) touchDownTime = now
        val properties = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_FINGER
        }
        val coords = MotionEvent.PointerCoords().apply {
            this.x = x.coerceIn(0f, pointer.width - 1f)
            this.y = y.coerceIn(0f, pointer.height - 1f)
            pressure = 1f
            size = 0.1f
        }
        val event = MotionEvent.obtain(
            touchDownTime, now, action, 1, arrayOf(properties), arrayOf(coords),
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
        target.dispatchTouchEvent(event)
        event.recycle()
    }

    /** Releases held mouse buttons, e.g. when input capture stops mid-drag. */
    fun release() {
        // Modifier releases may not reach here once input stops being captured.
        metaState = 0
        mouseMetaState = 0
        pointer.releaseAll()
        if (heldButtons == 0) return
        heldButtons = 0
        dispatch(MotionEvent.ACTION_UP)
    }

    /** Works out the pointer's shape again, e.g. after the page changed it under a still pointer. */
    fun refreshCursor() {
        val target = window() ?: return
        val event = mouseEvent(MotionEvent.ACTION_HOVER_MOVE, 0f, 0f)
        resolveCursor(target, event)
        event.recycle()
    }

    private fun position() = PointerPosition(pointer.x, pointer.y, pointer.width, pointer.height)

    private fun dispatch(action: Int, verticalScroll: Float = 0f, horizontalScroll: Float = 0f) {
        val target = window() ?: return
        val event = mouseEvent(action, verticalScroll, horizontalScroll)
        // Android's input pipeline routes a mouse's button and drag actions as touch events, and
        // hover and wheel actions as generic motion events.
        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> target.dispatchTouchEvent(event)
            else -> target.dispatchGenericMotionEvent(event)
        }
        resolveCursor(target, event)
        event.recycle()
    }

    /** Asks the window's views, as Android does for a real mouse, which icon shows at the pointer. */
    private fun resolveCursor(target: View, event: MotionEvent) {
        val icon = target.onResolvePointerIcon(event, 0)
        _cursor.value = CursorShape.forAndroidType(icon?.let { typeOf(it, target.context) })
    }

    /** [icon]'s type, if it is a system icon; PointerIcon has no public getter for it. */
    private fun typeOf(icon: PointerIcon, context: Context): Int? {
        val known = systemIcons ?: buildList {
            // Gecko makes its icons with the application's context, Android's views with their own.
            for (source in listOf(context.applicationContext, context)) {
                for (type in CursorShape.ANDROID_TYPES.keys) {
                    runCatching { PointerIcon.getSystemIcon(source, type) }.getOrNull()?.let { add(it to type) }
                }
            }
        }.also { systemIcons = it }
        return known.firstOrNull { it.first == icon }?.second
    }

    private fun mouseEvent(action: Int, verticalScroll: Float, horizontalScroll: Float): MotionEvent {
        val now = SystemClock.uptimeMillis()
        val properties = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        }
        val coords = MotionEvent.PointerCoords().apply {
            x = pointer.x
            y = pointer.y
            pressure = if (heldButtons != 0) 1f else 0f
            setAxisValue(MotionEvent.AXIS_VSCROLL, verticalScroll)
            setAxisValue(MotionEvent.AXIS_HSCROLL, horizontalScroll)
        }
        val gestureStart = if (heldButtons != 0 || action == MotionEvent.ACTION_UP) downTime else now
        return MotionEvent.obtain(
            gestureStart, now, action, 1, arrayOf(properties), arrayOf(coords),
            metaState or mouseMetaState, heldButtons, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0,
        )
    }
}

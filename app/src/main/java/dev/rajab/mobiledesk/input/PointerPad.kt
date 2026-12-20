package dev.rajab.mobiledesk.input

import dev.rajab.mobiledesk.settings.PointerMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The pointer pad: touches on it go to the gestures of the current [mode], and its on-screen
 * Left and Right buttons work in every mode. Everything ends up as [MouseSample]s for [emit].
 * [animating] says when [tick] must be called every frame (a held joystick, a rolling ball).
 *
 * Positions are in dp. Main thread.
 */
class PointerPad(
    naturalScroll: () -> Boolean,
    sensitivity: () -> Float,
    /** Vibrations for clicks, drags and scroll steps made on the pad. */
    feedback: (Haptic) -> Unit = {},
    private val emit: (MouseSample) -> Unit,
) {
    val touchpad = TouchpadGestures(naturalScroll, sensitivity, feedback, emit)
    val joystick = JoystickGestures(sensitivity, touchpad::buttonState, feedback, emit)
    val trackball = TrackballGestures(sensitivity, touchpad::buttonState, naturalScroll, feedback, emit)

    var mode = PointerMode.TOUCHPAD
        private set

    private val _animating = MutableStateFlow(false)
    val animating: StateFlow<Boolean> = _animating.asStateFlow()

    private val _scrollMode = MutableStateFlow(false)

    /**
     * The pad scrolls instead of moving the pointer, in every mode: one finger on the touchpad,
     * the ball, or pushing the joystick. Kept across mode changes.
     */
    val scrollMode: StateFlow<Boolean> = _scrollMode.asStateFlow()

    fun setMode(newMode: PointerMode, timeMs: Long) {
        if (newMode == mode) return
        cancel(timeMs)
        mode = newMode
    }

    fun setScrollMode(enabled: Boolean) {
        _scrollMode.value = enabled
        touchpad.scrollMode = enabled
        joystick.scrollMode = enabled
        trackball.scrollMode = enabled
    }

    fun onDown(id: Long, x: Float, y: Float, timeMs: Long) {
        when (mode) {
            PointerMode.TOUCHPAD -> touchpad.onDown(id, x, y, timeMs)
            PointerMode.JOYSTICK -> joystick.onDown(id, x, y, timeMs)
            PointerMode.TRACKBALL -> trackball.onDown(id, x, y, timeMs)
        }
        updateAnimating()
    }

    fun onMove(id: Long, x: Float, y: Float, timeMs: Long) {
        when (mode) {
            PointerMode.TOUCHPAD -> touchpad.onMove(id, x, y, timeMs)
            PointerMode.JOYSTICK -> joystick.onMove(id, x, y)
            PointerMode.TRACKBALL -> trackball.onMove(id, x, y, timeMs)
        }
    }

    fun onUp(id: Long, timeMs: Long) {
        when (mode) {
            PointerMode.TOUCHPAD -> touchpad.onUp(id, timeMs)
            PointerMode.JOYSTICK -> joystick.onUp(id, timeMs)
            PointerMode.TRACKBALL -> trackball.onUp(id, timeMs)
        }
        updateAnimating()
    }

    /** Touches were taken away, e.g. by a system gesture, or the pad left the screen. */
    fun cancel(timeMs: Long) {
        touchpad.onCancel(timeMs)
        joystick.onCancel(timeMs)
        trackball.onCancel()
        updateAnimating()
    }

    /** An on-screen mouse button, [android.view.MotionEvent.BUTTON_PRIMARY] or BUTTON_SECONDARY. */
    fun setButton(button: Int, pressed: Boolean, timeMs: Long) = touchpad.setButton(button, pressed, timeMs)

    /** One frame of a held joystick or a rolling ball, [elapsedMs] after the previous one. */
    fun tick(elapsedMs: Long, timeMs: Long) {
        when (mode) {
            PointerMode.JOYSTICK -> joystick.tick(elapsedMs, timeMs)
            PointerMode.TRACKBALL -> trackball.tick(elapsedMs, timeMs)
            PointerMode.TOUCHPAD -> Unit
        }
        updateAnimating()
    }

    /** Releases everything, e.g. when the app leaves the screen. */
    fun releaseAll(timeMs: Long) {
        cancel(timeMs)
        touchpad.releaseAll(timeMs)
    }

    private fun updateAnimating() {
        _animating.value = when (mode) {
            PointerMode.JOYSTICK -> joystick.isHeld
            PointerMode.TRACKBALL -> trackball.isRolling
            PointerMode.TOUCHPAD -> false
        }
    }
}

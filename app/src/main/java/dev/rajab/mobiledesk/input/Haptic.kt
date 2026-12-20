package dev.rajab.mobiledesk.input

import android.os.Build
import android.view.HapticFeedbackConstants
import kotlin.math.abs
import kotlin.math.floor

/** What a vibration tells: a key, a button, a click on the page, and so on. */
enum class Haptic {
    /** An on-screen keyboard key, modifiers and Fn included. */
    KEY,

    /** A pad button: Left, Right, the mode, Scroll, ⚙, ▾. */
    BUTTON,

    /** A tap that clicks (touchpad, joystick, trackball). */
    CLICK,

    /** A two-finger tap that right-clicks. */
    RIGHT_CLICK,

    /** Tapping again and holding starts a drag. */
    DRAG_START,

    /** A long press on the page that right-clicks: stronger than the rest. */
    LONG_PRESS,

    /** Each step the joystick scrolls, like a mouse wheel's detents. */
    SCROLL_TICK,
}

/** How strongly to vibrate. */
enum class HapticStrength { LIGHT, NORMAL }

/**
 * Android's haptic feedback for each [Haptic], lighter ones for [HapticStrength.LIGHT]. These go
 * through View.performHapticFeedback, so the phone's own "touch feedback" setting still applies.
 */
object HapticFeedback {
    // HapticFeedbackConstants.SEGMENT_TICK and SEGMENT_FREQUENT_TICK, from Android 14.
    private const val SEGMENT_TICK = 26
    private const val SEGMENT_FREQUENT_TICK = 27

    fun constant(haptic: Haptic, strength: HapticStrength, sdk: Int = Build.VERSION.SDK_INT): Int {
        val light = strength == HapticStrength.LIGHT
        return when (haptic) {
            Haptic.KEY -> if (light) HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.KEYBOARD_TAP
            Haptic.BUTTON, Haptic.CLICK, Haptic.DRAG_START ->
                if (light) HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.VIRTUAL_KEY
            Haptic.RIGHT_CLICK -> if (light) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.CONTEXT_CLICK
            Haptic.LONG_PRESS -> if (light) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.LONG_PRESS
            Haptic.SCROLL_TICK -> when {
                sdk < Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.CLOCK_TICK
                light -> SEGMENT_FREQUENT_TICK
                else -> SEGMENT_TICK
            }
        }
    }
}

/**
 * Scroll detents: a tick for each whole wheel step scrolled, but no closer together than
 * [minIntervalMs], so fast scrolling buzzes evenly rather than constantly.
 */
class ScrollDetents(private val minIntervalMs: Long = MIN_INTERVAL_MS) {
    private var steps = 0f
    private var lastTickMs: Long? = null

    /** Adds [notches] scrolled (either way) at [timeMs]; true if a tick is due. */
    fun add(notches: Float, timeMs: Long): Boolean {
        steps += abs(notches)
        if (steps < 1f) return false
        steps -= floor(steps)
        val last = lastTickMs
        if (last != null && timeMs - last < minIntervalMs) return false
        lastTickMs = timeMs
        return true
    }

    fun reset() {
        steps = 0f
        lastTickMs = null
    }

    companion object {
        const val MIN_INTERVAL_MS = 40L
    }
}

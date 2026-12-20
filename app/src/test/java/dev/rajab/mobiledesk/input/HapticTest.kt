package dev.rajab.mobiledesk.input

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticTest {
    private val felt = mutableListOf<Haptic>()

    @Test
    fun `light strength uses lighter effects, and a long press is stronger than a click`() {
        assertEquals(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedback.constant(Haptic.KEY, HapticStrength.NORMAL))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticFeedback.constant(Haptic.KEY, HapticStrength.LIGHT))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, HapticFeedback.constant(Haptic.LONG_PRESS, HapticStrength.NORMAL))
        for (strength in HapticStrength.entries) {
            assertNotEquals(HapticFeedback.constant(Haptic.CLICK, strength), HapticFeedback.constant(Haptic.LONG_PRESS, strength))
        }
    }

    @Test
    fun `scroll ticks use segment ticks only where Android has them`() {
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticFeedback.constant(Haptic.SCROLL_TICK, HapticStrength.NORMAL, sdk = 33))
        assertEquals(26, HapticFeedback.constant(Haptic.SCROLL_TICK, HapticStrength.NORMAL, sdk = 34))
        assertEquals(27, HapticFeedback.constant(Haptic.SCROLL_TICK, HapticStrength.LIGHT, sdk = 34))
    }

    @Test
    fun `a tick for each wheel step, but not faster than the limit`() {
        val detents = ScrollDetents(minIntervalMs = 40)
        assertFalse(detents.add(0.6f, 0))
        assertTrue(detents.add(0.6f, 10))
        assertFalse(detents.add(-1f, 20))
        assertTrue(detents.add(1f, 60))
        detents.reset()
        assertFalse(detents.add(0.5f, 61))
    }

    @Test
    fun `touchpad taps, right-clicks and drags are felt`() {
        val touchpad = TouchpadGestures(naturalScroll = { true }, feedback = { felt += it }) {}
        touchpad.onDown(1, 100f, 100f, 0)
        touchpad.onUp(1, 80)
        touchpad.onDown(1, 100f, 100f, 150)
        touchpad.onUp(1, 600)
        touchpad.onDown(1, 100f, 100f, 1000)
        touchpad.onDown(2, 140f, 100f, 1000)
        touchpad.onUp(2, 1080)
        touchpad.onUp(1, 1080)
        assertEquals(listOf(Haptic.CLICK, Haptic.DRAG_START, Haptic.RIGHT_CLICK), felt)
    }

    @Test
    fun `joystick and trackball taps are felt, and joystick scrolling ticks`() {
        val joystick = JoystickGestures(sensitivity = { 1f }, buttons = { 0 }, feedback = { felt += it }) {}
        joystick.onDown(1, 100f, 100f, 0)
        joystick.onUp(1, 50)
        joystick.scrollMode = true
        joystick.onDown(1, 100f, 100f, 1000)
        joystick.onMove(1, 100f, 100f - JoystickGestures.FULL_SPEED_DP)
        joystick.tick(elapsedMs = 100, timeMs = 1100)
        assertEquals(listOf(Haptic.CLICK, Haptic.SCROLL_TICK), felt)

        felt.clear()
        val trackball = TrackballGestures(sensitivity = { 1f }, buttons = { 0 }, feedback = { felt += it }) {}
        trackball.onDown(1, 0f, 0f, 0)
        trackball.onUp(1, 50)
        assertEquals(listOf(Haptic.CLICK), felt)
    }
}

package dev.rajab.mobiledesk.input

import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PadModesTest {
    private val samples = mutableListOf<MouseSample>()
    private var held = 0
    private val joystick = JoystickGestures(sensitivity = { 1f }, buttons = { held }) { samples += it }
    private val trackball = TrackballGestures(sensitivity = { 1f }, buttons = { held }) { samples += it }

    private fun moved() = samples.sumOf { it.relativeX.toDouble() }.toFloat() to samples.sumOf { it.relativeY.toDouble() }.toFloat()

    private fun clicks() = samples.count { it.buttonState and MotionEvent.BUTTON_PRIMARY != 0 }

    @Test
    fun `the joystick does nothing inside the dead zone`() {
        assertEquals(0f to 0f, JoystickGestures.velocity(3f, 4f, maxSpeed = 1f))
    }

    @Test
    fun `joystick speed grows with the push past the dead zone, up to full speed`() {
        val dead = JoystickGestures.DEAD_ZONE_DP
        val full = JoystickGestures.FULL_SPEED_DP
        val halfway = JoystickGestures.velocity(dead + (full - dead) / 2, 0f, maxSpeed = 2f)
        val beyond = JoystickGestures.velocity(0f, -full * 3, maxSpeed = 2f)

        assertEquals(1f, halfway.first, 1e-4f)
        assertEquals(0f, halfway.second, 1e-4f)
        assertEquals(0f, beyond.first, 1e-4f)
        assertEquals(-2f, beyond.second, 1e-4f)
    }

    @Test
    fun `a held joystick keeps moving the pointer each frame`() {
        joystick.onDown(1, 100f, 100f, timeMs = 0)
        joystick.onMove(1, 100f + JoystickGestures.FULL_SPEED_DP, 100f)
        joystick.tick(elapsedMs = 10, timeMs = 10)
        joystick.tick(elapsedMs = 10, timeMs = 20)

        assertEquals(2 * 10 * JoystickGestures.MAX_SPEED_PX_PER_MS, moved().first, 1e-3f)
        joystick.onUp(1, timeMs = 500)
        samples.clear()
        joystick.tick(elapsedMs = 10, timeMs = 510)
        assertTrue(samples.isEmpty())
    }

    @Test
    fun `in scroll mode pushing up scrolls up`() {
        joystick.scrollMode = true
        joystick.onDown(1, 100f, 100f, timeMs = 0)
        joystick.onMove(1, 100f, 100f - JoystickGestures.FULL_SPEED_DP)
        joystick.tick(elapsedMs = 100, timeMs = 100)

        assertTrue(samples.single().verticalScroll > 0f)
        assertEquals(0f to 0f, moved())
    }

    @Test
    fun `a joystick tap clicks with the buttons already held`() {
        held = MotionEvent.BUTTON_SECONDARY
        joystick.onDown(1, 100f, 100f, timeMs = 0)
        joystick.onUp(1, timeMs = 50)

        assertEquals(listOf(MotionEvent.BUTTON_SECONDARY or MotionEvent.BUTTON_PRIMARY, MotionEvent.BUTTON_SECONDARY), samples.map { it.buttonState })
    }

    @Test
    fun `the trackball slows down by friction`() {
        assertEquals(1f, TrackballGestures.decay(0), 1e-6f)
        assertTrue(TrackballGestures.decay(100) < 1f)
        assertEquals(TrackballGestures.decay(100) * TrackballGestures.decay(100), TrackballGestures.decay(200), 1e-5f)
    }

    @Test
    fun `a flicked trackball rolls on after the finger lifts, then stops`() {
        trackball.onDown(1, 0f, 0f, timeMs = 0)
        for (step in 1..5) trackball.onMove(1, step * 10f, 0f, timeMs = step * 10L)
        trackball.onUp(1, timeMs = 55)
        assertTrue(trackball.isRolling)

        val before = moved().first
        trackball.tick(elapsedMs = 16, timeMs = 71)
        assertTrue(moved().first > before)
        var time = 71L
        while (trackball.isRolling && time < 60_000) {
            time += 16
            trackball.tick(elapsedMs = 16, timeMs = time)
        }
        assertFalse(trackball.isRolling)
        assertEquals(0, clicks())
    }

    @Test
    fun `a trackball that rested before lifting does not roll`() {
        trackball.onDown(1, 0f, 0f, timeMs = 0)
        for (step in 1..5) trackball.onMove(1, step * 10f, 0f, timeMs = step * 10L)
        trackball.onUp(1, timeMs = 50 + TrackballGestures.REST_MS + 1)

        assertFalse(trackball.isRolling)
    }

    @Test
    fun `touching a rolling trackball stops it without clicking`() {
        trackball.onDown(1, 0f, 0f, timeMs = 0)
        for (step in 1..5) trackball.onMove(1, step * 10f, 0f, timeMs = step * 10L)
        trackball.onUp(1, timeMs = 55)
        trackball.onDown(2, 0f, 0f, timeMs = 100)
        trackball.onUp(2, timeMs = 150)

        assertFalse(trackball.isRolling)
        assertEquals(0, clicks())
        trackball.onDown(3, 0f, 0f, timeMs = 400)
        trackball.onUp(3, timeMs = 450)
        assertEquals(1, clicks())
    }

    @Test
    fun `in scroll mode the trackball scrolls and a flick scrolls on`() {
        trackball.scrollMode = true
        trackball.onDown(1, 0f, 0f, timeMs = 0)
        for (step in 1..5) trackball.onMove(1, 0f, step * 10f, timeMs = step * 10L)
        trackball.onUp(1, timeMs = 55)
        assertTrue(trackball.isRolling)
        val scrolled = samples.sumOf { it.verticalScroll.toDouble() }
        assertTrue(scrolled > 0.0)

        trackball.tick(elapsedMs = 16, timeMs = 71)
        assertTrue(samples.sumOf { it.verticalScroll.toDouble() } > scrolled)
        assertEquals(0f to 0f, moved())
        assertEquals(0, clicks())
    }
}

package dev.rajab.mobiledesk.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeskSettingsTest {
    @Test
    fun `out of range values are brought back into range`() {
        val settings = DeskSettings(pageWidth = 1000, scalePercent = 400, sensitivity = 9f, browserFraction = 0.1f).sanitized()

        assertNull(settings.pageWidth)
        assertEquals(200, settings.scalePercent)
        assertEquals(DeskSettings.MAX_SENSITIVITY, settings.sensitivity)
        assertEquals(DeskSettings.MIN_BROWSER_FRACTION, settings.browserFraction)
    }

    @Test
    fun `the mode button cycles through every mode`() {
        assertEquals(PointerMode.JOYSTICK, PointerMode.TOUCHPAD.next())
        assertEquals(PointerMode.TRACKBALL, PointerMode.JOYSTICK.next())
        assertEquals(PointerMode.TOUCHPAD, PointerMode.TRACKBALL.next())
    }
}

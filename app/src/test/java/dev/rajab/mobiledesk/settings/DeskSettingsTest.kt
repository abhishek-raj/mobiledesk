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

    @Test
    fun `the layout toggle cycles from full to pad only to browser only and back`() {
        assertEquals(DeskLayout.PAD_ONLY, DeskLayout.FULL.next())
        assertEquals(DeskLayout.BROWSER_ONLY, DeskLayout.PAD_ONLY.next())
        assertEquals(DeskLayout.FULL, DeskLayout.BROWSER_ONLY.next())
    }

    @Test
    fun `hiding the keyboard gives its height to the browser, hiding the pad gives it all`() {
        fun height(layout: DeskLayout, keyboard: Float = 240f) =
            layout.browserHeight(total = 800f, fraction = 0.5f, keyboard = keyboard, minPad = 100f)

        assertEquals(400f, height(DeskLayout.FULL))
        assertEquals(640f, height(DeskLayout.PAD_ONLY))
        assertEquals(800f, height(DeskLayout.BROWSER_ONLY))
        // The pad keeps its minimum when the keyboard took nearly all the room below.
        assertEquals(700f, height(DeskLayout.PAD_ONLY, keyboard = 380f))
    }

    @Test
    fun `a hardware keyboard has its own layout, pad only at first`() {
        val settings = DeskSettings()
        assertEquals(DeskLayout.FULL, settings.layoutFor(hardwareKeyboard = false))
        assertEquals(DeskLayout.PAD_ONLY, settings.layoutFor(hardwareKeyboard = true))

        val changed = settings.withLayout(hardwareKeyboard = true, DeskLayout.BROWSER_ONLY)
        assertEquals(DeskLayout.BROWSER_ONLY, changed.layoutFor(hardwareKeyboard = true))
        assertEquals(DeskLayout.FULL, changed.layoutFor(hardwareKeyboard = false))
    }
}

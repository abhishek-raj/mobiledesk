package dev.rajab.mobiledesk.display

import org.junit.Assert.assertEquals
import org.junit.Test

class PageSizeTest {
    @Test
    fun `picks the standard desktop width nearest to the phone's`() {
        assertEquals(1280, PageSize.nearestWidth(720))
        assertEquals(1280, PageSize.nearestWidth(1080))
        assertEquals(1280, PageSize.nearestWidth(1440))
        assertEquals(1920, PageSize.nearestWidth(1700))
        assertEquals(2560, PageSize.nearestWidth(2400))
        assertEquals(3840, PageSize.nearestWidth(4000))
    }

    @Test
    fun `a tie goes to the smaller width`() {
        assertEquals(1280, PageSize.nearestWidth(1600))
    }

    @Test
    fun `the height follows the browser area's aspect ratio`() {
        assertEquals(FrameSize(1280, 1109), PageSize.of(1080, 936, width = null, scalePercent = 100))
        assertEquals(FrameSize(1920, 1664), PageSize.of(1080, 936, width = 1920, scalePercent = 100))
    }

    @Test
    fun `scaling shrinks the desktop so everything looks bigger`() {
        assertEquals(FrameSize(1024, 1024), PageSize.of(1000, 1000, width = 1280, scalePercent = 125))
        assertEquals(FrameSize(640, 320), PageSize.of(1000, 500, width = 1280, scalePercent = 200))
    }
}

package dev.rajab.mobiledesk.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncomingLinkTest {
    private val view = IncomingLink.ACTION_VIEW
    private val send = IncomingLink.ACTION_SEND

    @Test
    fun `web links open as they are`() {
        assertEquals("https://example.com/a?b=1", IncomingLink.target(view, "https://example.com/a?b=1", null))
        assertEquals("http://example.com", IncomingLink.target(view, "http://example.com", null))
    }

    @Test
    fun `other schemes from other apps are refused`() {
        for (uri in listOf("javascript:alert(1)", "data:text/html,<script>x</script>", "file:///sdcard/a.html", "content://x/y", "about:config", "https:", "moz-extension://id/x")) {
            assertNull(uri, IncomingLink.target(view, uri, null))
        }
        assertNull(IncomingLink.target("android.intent.action.MAIN", "https://example.com", null))
    }

    @Test
    fun `shared text opens the first link in it, without trailing punctuation`() {
        assertEquals("https://example.com/page?x=1", IncomingLink.target(send, null, "Look at this (https://example.com/page?x=1)."))
        assertEquals("https://example.com", IncomingLink.target(send, null, "example.com"))
    }

    @Test
    fun `a link keeps its own closing brackets`() {
        val planet = "https://en.wikipedia.org/wiki/Mercury_(planet)"
        assertEquals(planet, IncomingLink.target(send, null, planet))
        assertEquals(planet, IncomingLink.target(send, null, "See ($planet)."))
    }

    @Test
    fun `other text is searched for, never run`() {
        val search = IncomingLink.target(IncomingLink.ACTION_PROCESS_TEXT, null, "hello world")!!
        assertEquals(UrlInput.searchUri("hello world"), search)
        val script = IncomingLink.target(send, null, "javascript:alert(1)")!!
        assertTrue(script, script.startsWith("https://"))
        assertEquals(UrlInput.searchUri("data:text/html,hi"), IncomingLink.target(IncomingLink.ACTION_WEB_SEARCH, null, "data:text/html,hi"))
        assertNull(IncomingLink.target(send, null, "   "))
    }
}

package dev.rajab.mobiledesk.browser

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock

/**
 * The text to paste in the browser. Android lets only the focused app read the clipboard, and
 * the pages live on a private display that never has focus, so MobileDesk keeps the latest text
 * itself: what was copied in its pages, or what was on the phone's clipboard the last time
 * MobileDesk had focus. Writing the clipboard is always allowed, so
 * copies from the browser reach other apps too. Main thread.
 */
class BrowserClipboard(private val context: Context) {
    private val manager = context.getSystemService(ClipboardManager::class.java)

    var text: String? = null
        private set

    // The phone clipboard's own timestamp when last read, to notice new copies there.
    private var phoneClipTime = -1L

    /** Text copied in a page; the page already put it on the phone's clipboard. */
    fun onCopiedInPage(copied: String) {
        text = copied
        // Our own copy, so reading the phone's clipboard later does not count it as new.
        phoneClipTime = manager.primaryClipDescription?.timestamp ?: phoneClipTime
    }

    /** Copies [value] (e.g. a link address) to the phone's clipboard and for pasting here. */
    fun copy(value: String) {
        text = value
        runCatching { manager.setPrimaryClip(ClipData.newPlainText("MobileDesk", value)) }
        phoneClipTime = manager.primaryClipDescription?.timestamp ?: SystemClock.elapsedRealtime()
    }

    /**
     * Takes newer text from the phone's clipboard. Works only while MobileDesk is on the phone's
     * screen (Android returns nothing otherwise), e.g. when one of its screens gains focus.
     */
    fun refreshFromPhone() {
        val description = manager.primaryClipDescription ?: return
        if (description.timestamp == phoneClipTime) return
        val clip = manager.primaryClip ?: return
        val value = clip.getItemAt(0)?.coerceToText(context)?.toString()?.takeIf { it.isNotEmpty() } ?: return
        phoneClipTime = description.timestamp
        text = value
    }
}

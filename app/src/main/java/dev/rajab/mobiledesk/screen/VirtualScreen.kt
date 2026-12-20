package dev.rajab.mobiledesk.screen

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.Display
import android.view.Surface
import dev.rajab.mobiledesk.display.FrameSize
import java.io.Closeable

/**
 * A private Android display of the desktop's size in CSS pixels. Android renders the browser
 * windows shown on it (see [android.app.Presentation]) with the GPU straight into the [Surface]
 * it is attached to, the phone's browser area, which scales it to fit. Private means only this
 * app can show windows on it. Without a surface, Android does not render it at all.
 *
 * One display serves all windows: a Surface can feed only one display at a time, and moving it
 * between displays could reconnect it before the other display let go.
 *
 * Threading: main thread.
 */
class VirtualScreen(context: Context, initialSize: FrameSize) : Closeable {
    var size = initialSize
        private set

    private var surface: Surface? = null

    // No flags (PRIVATE) is valid but not one of the named flags lint expects.
    @SuppressLint("WrongConstant")
    private val virtualDisplay: VirtualDisplay = context.getSystemService(DisplayManager::class.java)
        .createVirtualDisplay(NAME, initialSize.width, initialSize.height, DENSITY_DPI, null, PRIVATE)

    val display: Display get() = virtualDisplay.display

    val isAttached: Boolean get() = surface != null

    fun resize(newSize: FrameSize) {
        if (newSize == size) return
        size = newSize
        virtualDisplay.resize(newSize.width, newSize.height, DENSITY_DPI)
    }

    /** Renders into [target] from now on, or stops rendering if null. */
    fun attach(target: Surface?) {
        if (target === surface) return
        surface = target
        virtualDisplay.surface = target
    }

    override fun close() {
        attach(null)
        virtualDisplay.release()
    }

    private companion object {
        const val NAME = "MobileDesk"

        /** Android's baseline density: one density-independent pixel is one CSS pixel. */
        const val DENSITY_DPI = 160

        /** No flags: a private display that shows only this app's windows. */
        const val PRIVATE = 0
    }
}

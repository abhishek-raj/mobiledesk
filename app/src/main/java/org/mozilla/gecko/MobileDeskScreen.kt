package org.mozilla.gecko

import android.graphics.Rect

/**
 * Changes the screen size pages read (`screen.width`, `availHeight`, ...) while the browser
 * engine runs. GeckoView's public API sets it only when the runtime is created
 * (`GeckoRuntimeSettings.Builder.screenSizeOverride`); this sets the same override and then asks
 * Gecko to re-read the screen, as it does itself when Android reports a display change. It lives
 * in Gecko's package because the class that does the re-reading is package-private.
 *
 * Main thread.
 */
object MobileDeskScreen {
    fun setSize(width: Int, height: Int) {
        GeckoAppShell.setScreenSizeOverride(Rect(0, 0, width, height))
        ScreenManagerHelper.refreshScreenInfo()
    }
}

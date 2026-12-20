package dev.rajab.mobiledesk.ui

import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.rajab.mobiledesk.MobileDeskApplication

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as MobileDeskApplication).container }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light icons: the app is dark whatever the phone's theme.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        // Back goes back in the page's history, else leaves the app with the browser kept as it is.
        onBackPressedDispatcher.addCallback(this) {
            if (!container.host.goBack()) moveTaskToBack(true)
        }
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            MobileDeskTheme {
                DeskScreen(container, version)
            }
        }
    }

    /** A connected keyboard types into the page, like the on-screen one. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.isSystem) return super.dispatchKeyEvent(event)
        container.host.key(event)
        return true
    }

    override fun onStop() {
        container.releaseInput()
        super.onStop()
    }

    // Android lets MobileDesk read the phone's clipboard only while it is on screen.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) container.browser.clipboard.refreshFromPhone()
    }
}

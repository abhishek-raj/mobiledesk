package dev.rajab.mobiledesk.ui

import android.app.SearchManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.rajab.mobiledesk.MobileDeskApplication
import dev.rajab.mobiledesk.browser.IncomingLink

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
        // Not when Android recreates the activity, or reopens it from Recents, with the intent it had.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) openLink(intent)
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            MobileDeskTheme {
                DeskScreen(container, version)
            }
        }
    }

    // Another link while MobileDesk runs (singleTask: this same activity).
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openLink(intent)
    }

    /** A link opened, text shared or searched for, or text selected in another app ("Search with MobileDesk"). */
    private fun openLink(intent: Intent?) {
        intent ?: return
        val text = when (intent.action) {
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            Intent.ACTION_WEB_SEARCH -> intent.getStringExtra(SearchManager.QUERY)
            else -> null
        }?.toString()
        val url = IncomingLink.target(intent.action, intent.dataString, text) ?: return
        container.host.openLink(url)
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

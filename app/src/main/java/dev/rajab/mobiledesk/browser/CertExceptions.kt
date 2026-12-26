package dev.rajab.mobiledesk.browser

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.mozilla.geckoview.WebExtension

/**
 * Clears the certificate exceptions added with "Accept the Risk and Continue" on the error page.
 * GeckoView's StorageController can't: none of its ClearFlags reaches Gecko's certificate
 * overrides except ClearFlags.ALL, which clears everything. So the built-in extension's
 * background script (assets/mobiledesk/extension/background.js) keeps a native port open, and
 * clears them through its privileged experiment API (extension/certs/api.js).
 *
 * Threading: main thread only, as GeckoView's ports are.
 */
class CertExceptions {
    private val handler = Handler(Looper.getMainLooper())
    private var port: WebExtension.Port? = null
    private var nextId = 0
    private val pending = mutableMapOf<Int, (Boolean) -> Unit>()

    /** Takes the background script's [port], called when it connects. */
    fun attach(newPort: WebExtension.Port) {
        port = newPort
        newPort.setDelegate(
            object : WebExtension.PortDelegate {
                override fun onPortMessage(message: Any, port: WebExtension.Port) {
                    val reply = message as? JSONObject ?: return
                    if (reply.optString("type") != "certExceptionsCleared") return
                    pending.remove(reply.optInt("id", -1))?.invoke(reply.optBoolean("ok"))
                }

                override fun onDisconnect(port: WebExtension.Port) {
                    if (this@CertExceptions.port === port) this@CertExceptions.port = null
                    fail()
                }
            },
        )
    }

    /** Forgets every certificate exception; [onDone] gets whether that worked. */
    fun clear(onDone: (Boolean) -> Unit) {
        val target = port ?: return onDone(false)
        val id = nextId++
        pending[id] = onDone
        target.postMessage(JSONObject().put("type", "clearCertExceptions").put("id", id))
        handler.postDelayed({ pending.remove(id)?.invoke(false) }, TIMEOUT_MS)
    }

    private fun fail() {
        val waiting = pending.values.toList()
        pending.clear()
        waiting.forEach { it(false) }
    }

    private companion object {
        const val TIMEOUT_MS = 5000L
    }
}

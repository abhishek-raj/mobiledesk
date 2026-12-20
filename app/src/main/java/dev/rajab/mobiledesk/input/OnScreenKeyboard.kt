package dev.rajab.mobiledesk.input

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.ViewConfiguration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Turns presses on the on-screen keyboard into key events for the page, like a physical
 * keyboard's: held keys repeat, Ctrl, Alt, Shift and Meta from [modifiers] apply to the next
 * key, and Caps Lock stays on until pressed again. Main thread.
 */
class OnScreenKeyboard(private val send: (KeyEvent) -> Unit, val modifiers: StickyModifiers) {
    private val handler = Handler(Looper.getMainLooper())

    private val _capsLock = MutableStateFlow(false)
    val capsLock: StateFlow<Boolean> = _capsLock.asStateFlow()

    // Meta state applied to each held key's press, so its release matches.
    private val heldMeta = mutableMapOf<Int, Int>()

    private val repeater = KeyRepeater<KeyEvent>(
        scheduler = object : KeyRepeater.Scheduler {
            override fun schedule(delayMs: Long, task: Runnable) {
                handler.postDelayed(task, delayMs)
            }

            override fun cancel(task: Runnable) = handler.removeCallbacks(task)
        },
        timeoutMs = { ViewConfiguration.getKeyRepeatTimeout().toLong() },
        delayMs = { ViewConfiguration.getKeyRepeatDelay().toLong() },
    ) { event, repeatCount ->
        val flags = if (repeatCount == 1) event.flags or KeyEvent.FLAG_LONG_PRESS else event.flags
        send(KeyEvent.changeTimeRepeat(event, SystemClock.uptimeMillis(), repeatCount, flags))
    }

    /** A key pressed; it repeats while held, like a physical key. */
    fun pressKey(keyCode: Int, repeatable: Boolean = true) {
        if (keyCode in heldMeta) return
        val meta = modifiers.consume() or (if (_capsLock.value) KeyEvent.META_CAPS_LOCK_ON else 0)
        heldMeta[keyCode] = meta
        val down = keyEvent(KeyEvent.ACTION_DOWN, keyCode, meta)
        send(down)
        repeater.onKeyDown(KeyCharacterMap.VIRTUAL_KEYBOARD, keyCode, down, repeatable)
    }

    fun releaseKey(keyCode: Int) {
        val meta = heldMeta.remove(keyCode) ?: return
        repeater.onKeyUp(KeyCharacterMap.VIRTUAL_KEYBOARD)
        send(keyEvent(KeyEvent.ACTION_UP, keyCode, meta))
    }

    fun toggleCapsLock() {
        _capsLock.value = !_capsLock.value
    }

    /** Releases held keys and sticky modifiers, e.g. when the app leaves the screen. */
    fun releaseAll() {
        repeater.stop()
        heldMeta.keys.toList().forEach(::releaseKey)
        modifiers.clear()
    }

    private fun keyEvent(action: Int, keyCode: Int, metaState: Int): KeyEvent {
        val now = SystemClock.uptimeMillis()
        return KeyEvent(
            now, now, action, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
            KeyEvent.FLAG_SOFT_KEYBOARD, InputDevice.SOURCE_KEYBOARD,
        )
    }
}

package dev.rajab.mobiledesk.input

import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The on-screen keyboard's Ctrl, Alt, Shift and Meta keys, sticky like Termux's: a tap applies
 * the modifier to the next key, a quick second tap locks it until tapped again. Main thread.
 */
class StickyModifiers(private val doubleTapMs: Long = 400) {
    enum class Modifier(val metaState: Int) {
        CTRL(KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON),
        ALT(KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON),
        SHIFT(KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON),
        META(KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON),
    }

    enum class State { OFF, ONCE, LOCKED }

    private val _states = MutableStateFlow(Modifier.entries.associateWith { State.OFF })
    val states: StateFlow<Map<Modifier, State>> = _states.asStateFlow()
    private val lastTapMs = mutableMapOf<Modifier, Long>()

    fun tap(modifier: Modifier, timeMs: Long) {
        val quickSecondTap = lastTapMs[modifier]?.let { timeMs - it <= doubleTapMs } == true
        lastTapMs[modifier] = timeMs
        _states.update { states ->
            val next = when (states.getValue(modifier)) {
                State.OFF -> State.ONCE
                State.ONCE -> if (quickSecondTap) State.LOCKED else State.OFF
                State.LOCKED -> State.OFF
            }
            states + (modifier to next)
        }
    }

    /** The meta state the next key gets, without using up one-shot modifiers. */
    fun peek(): Int = metaOf(_states.value)

    /** The meta state for the next key; one-shot modifiers are used up. */
    fun consume(): Int {
        val current = _states.value
        _states.value = current.mapValues { (_, state) -> if (state == State.ONCE) State.OFF else state }
        return metaOf(current)
    }

    /** Turns every modifier off, locked ones too. */
    fun clear() {
        _states.value = Modifier.entries.associateWith { State.OFF }
    }

    private fun metaOf(states: Map<Modifier, State>): Int =
        states.filterValues { it != State.OFF }.keys.fold(0) { meta, modifier -> meta or modifier.metaState }
}

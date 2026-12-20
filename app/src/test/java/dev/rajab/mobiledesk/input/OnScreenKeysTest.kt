package dev.rajab.mobiledesk.input

import dev.rajab.mobiledesk.input.StickyModifiers.Modifier
import dev.rajab.mobiledesk.input.StickyModifiers.State
import org.junit.Assert.assertEquals
import org.junit.Test

class OnScreenKeysTest {
    private val modifiers = StickyModifiers(doubleTapMs = 400)

    @Test
    fun `a tapped modifier applies to the next key only`() {
        modifiers.tap(Modifier.CTRL, timeMs = 0)

        assertEquals(Modifier.CTRL.metaState, modifiers.consume())
        assertEquals(0, modifiers.consume())
    }

    @Test
    fun `a quick second tap locks the modifier until tapped again`() {
        modifiers.tap(Modifier.ALT, timeMs = 0)
        modifiers.tap(Modifier.ALT, timeMs = 300)

        assertEquals(Modifier.ALT.metaState, modifiers.consume())
        assertEquals(Modifier.ALT.metaState, modifiers.consume())
        modifiers.tap(Modifier.ALT, timeMs = 5000)
        assertEquals(State.OFF, modifiers.states.value[Modifier.ALT])
    }

    @Test
    fun `a slow second tap turns a one-shot modifier off`() {
        modifiers.tap(Modifier.CTRL, timeMs = 0)
        modifiers.tap(Modifier.CTRL, timeMs = 1000)

        assertEquals(0, modifiers.consume())
    }

    @Test
    fun `several modifiers combine for one key`() {
        modifiers.tap(Modifier.CTRL, timeMs = 0)
        modifiers.tap(Modifier.SHIFT, timeMs = 10)

        assertEquals(Modifier.CTRL.metaState or Modifier.SHIFT.metaState, modifiers.consume())
        assertEquals(0, modifiers.consume())
    }

    @Test
    fun `clearing turns off locked modifiers too`() {
        modifiers.tap(Modifier.META, timeMs = 0)
        modifiers.tap(Modifier.META, timeMs = 100)

        modifiers.clear()

        assertEquals(0, modifiers.consume())
    }
}

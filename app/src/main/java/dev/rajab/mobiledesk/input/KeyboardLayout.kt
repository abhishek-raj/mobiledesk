package dev.rajab.mobiledesk.input

import android.view.KeyEvent
import dev.rajab.mobiledesk.input.StickyModifiers.Modifier

/** A key on the on-screen desktop keyboard; [weight] is its width in key widths. */
sealed interface DeskKey {
    val weight: Float

    /** Types a character: [label] plain, [shifted] with Shift (or Caps Lock, for letters). */
    data class Char(val label: String, val shifted: String, val keyCode: Int, override val weight: Float = 1f) : DeskKey {
        val isLetter: Boolean get() = label.length == 1 && label[0].isLetter()
    }

    /** A key that types nothing, such as Esc, Tab, an arrow or F5. */
    data class Action(val label: String, val keyCode: Int, override val weight: Float = 1f) : DeskKey

    /** Ctrl, Alt, Shift or Meta: sticky, see [StickyModifiers]. */
    data class Sticky(val label: String, val modifier: Modifier, override val weight: Float = 1f) : DeskKey

    data class CapsLock(override val weight: Float) : DeskKey

    /** Shows or hides the F1-F12 row. */
    data class Fn(override val weight: Float = 1f) : DeskKey

    /** The context-menu key: right-clicks where the pointer is. */
    data class Menu(override val weight: Float = 1f) : DeskKey

    /** Hides the keyboard, see [dev.rajab.mobiledesk.settings.DeskLayout]. */
    data class Hide(override val weight: Float = 1f) : DeskKey
}

/**
 * A US desktop keyboard, rows of equal total weight so columns line up (the arrows under ↑).
 * Navigation keys get a row of their own above the number row.
 */
object KeyboardLayout {
    private fun chars(plain: String, shifted: String, firstKeyCodes: List<Int>): List<DeskKey> =
        plain.indices.map { DeskKey.Char(plain[it].toString(), shifted[it].toString(), firstKeyCodes[it]) }

    private fun letters(row: String): List<DeskKey> =
        row.map { DeskKey.Char(it.toString(), it.uppercase(), KeyEvent.KEYCODE_A + (it - 'a')) }

    val FUNCTION_ROW: List<DeskKey> =
        (1..12).map { DeskKey.Action("F$it", KeyEvent.KEYCODE_F1 + it - 1, weight = 15f / 12) }

    val NAVIGATION_ROW: List<DeskKey> = listOf(
        DeskKey.Action("Esc", KeyEvent.KEYCODE_ESCAPE, 15f / 9),
        DeskKey.Fn(15f / 9),
        DeskKey.Hide(15f / 9),
        DeskKey.Action("Ins", KeyEvent.KEYCODE_INSERT, 15f / 9),
        DeskKey.Action("Home", KeyEvent.KEYCODE_MOVE_HOME, 15f / 9),
        DeskKey.Action("End", KeyEvent.KEYCODE_MOVE_END, 15f / 9),
        DeskKey.Action("PgUp", KeyEvent.KEYCODE_PAGE_UP, 15f / 9),
        DeskKey.Action("PgDn", KeyEvent.KEYCODE_PAGE_DOWN, 15f / 9),
        DeskKey.Action("Del", KeyEvent.KEYCODE_FORWARD_DEL, 15f / 9),
    )

    val MAIN_ROWS: List<List<DeskKey>> = listOf(
        chars(
            "`1234567890-=",
            "~!@#$%^&*()_+",
            listOf(KeyEvent.KEYCODE_GRAVE) + (1..9).map { KeyEvent.KEYCODE_0 + it } +
                listOf(KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_MINUS, KeyEvent.KEYCODE_EQUALS),
        ) + DeskKey.Action("⌫", KeyEvent.KEYCODE_DEL, 2f),
        listOf<DeskKey>(DeskKey.Action("Tab", KeyEvent.KEYCODE_TAB, 1.5f)) + letters("qwertyuiop") +
            chars("[]", "{}", listOf(KeyEvent.KEYCODE_LEFT_BRACKET, KeyEvent.KEYCODE_RIGHT_BRACKET)) +
            DeskKey.Char("\\", "|", KeyEvent.KEYCODE_BACKSLASH, 1.5f),
        listOf<DeskKey>(DeskKey.CapsLock(1.75f)) + letters("asdfghjkl") +
            chars(";'", ":\"", listOf(KeyEvent.KEYCODE_SEMICOLON, KeyEvent.KEYCODE_APOSTROPHE)) +
            DeskKey.Action("Enter", KeyEvent.KEYCODE_ENTER, 2.25f),
        listOf<DeskKey>(DeskKey.Sticky("Shift", Modifier.SHIFT, 2f)) + letters("zxcvbnm") +
            chars(",./", "<>?", listOf(KeyEvent.KEYCODE_COMMA, KeyEvent.KEYCODE_PERIOD, KeyEvent.KEYCODE_SLASH)) +
            listOf(
                DeskKey.Sticky("⇧", Modifier.SHIFT),
                DeskKey.Action("↑", KeyEvent.KEYCODE_DPAD_UP),
                DeskKey.Menu(),
            ),
        listOf(
            DeskKey.Sticky("Ctrl", Modifier.CTRL, 1.5f),
            DeskKey.Sticky("Meta", Modifier.META, 1.25f),
            DeskKey.Sticky("Alt", Modifier.ALT, 1.25f),
            DeskKey.Char(" ", " ", KeyEvent.KEYCODE_SPACE, 6f),
            DeskKey.Sticky("Alt", Modifier.ALT),
            DeskKey.Sticky("Ctrl", Modifier.CTRL),
            DeskKey.Action("←", KeyEvent.KEYCODE_DPAD_LEFT),
            DeskKey.Action("↓", KeyEvent.KEYCODE_DPAD_DOWN),
            DeskKey.Action("→", KeyEvent.KEYCODE_DPAD_RIGHT),
        ),
    )

    /** What [key] shows with Shift ([shift]) and Caps Lock ([caps]) as they are. */
    fun label(key: DeskKey.Char, shift: Boolean, caps: Boolean): String {
        val upper = if (key.isLetter) shift != caps else shift
        return if (upper) key.shifted else key.label
    }
}

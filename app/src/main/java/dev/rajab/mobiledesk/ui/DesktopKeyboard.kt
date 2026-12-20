package dev.rajab.mobiledesk.ui

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rajab.mobiledesk.input.DeskKey
import dev.rajab.mobiledesk.input.KeyboardLayout
import dev.rajab.mobiledesk.input.OnScreenKeyboard
import dev.rajab.mobiledesk.input.StickyModifiers

/**
 * A full desktop keyboard, always shown: the F1-F12 row if [functionKeys], a row of navigation
 * keys, then a US layout with sticky Ctrl, Meta, Alt and Shift, Caps Lock and the arrows.
 */
@Composable
fun DesktopKeyboard(
    keyboard: OnScreenKeyboard,
    functionKeys: Boolean,
    onToggleFunctionKeys: () -> Unit,
    onMenuKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modifierStates by keyboard.modifiers.states.collectAsStateWithLifecycle()
    val capsLock by keyboard.capsLock.collectAsStateWithLifecycle()
    val shift = modifierStates[StickyModifiers.Modifier.SHIFT] != StickyModifiers.State.OFF
    Column(modifier.padding(horizontal = 2.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (functionKeys) KeyRow(KeyboardLayout.FUNCTION_ROW, SMALL_ROW_HEIGHT, keyboard, modifierStates, shift, capsLock, functionKeys, onToggleFunctionKeys, onMenuKey)
        KeyRow(KeyboardLayout.NAVIGATION_ROW, SMALL_ROW_HEIGHT, keyboard, modifierStates, shift, capsLock, functionKeys, onToggleFunctionKeys, onMenuKey)
        for (row in KeyboardLayout.MAIN_ROWS) {
            KeyRow(row, ROW_HEIGHT, keyboard, modifierStates, shift, capsLock, functionKeys, onToggleFunctionKeys, onMenuKey)
        }
    }
}

private val ROW_HEIGHT = 37.dp
private val SMALL_ROW_HEIGHT = 30.dp

@Composable
private fun KeyRow(
    keys: List<DeskKey>,
    height: Dp,
    keyboard: OnScreenKeyboard,
    modifierStates: Map<StickyModifiers.Modifier, StickyModifiers.State>,
    shift: Boolean,
    capsLock: Boolean,
    functionKeys: Boolean,
    onToggleFunctionKeys: () -> Unit,
    onMenuKey: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (key in keys) {
            val cell = Modifier.weight(key.weight)
            when (key) {
                is DeskKey.Char -> KeyCell(KeyboardLayout.label(key, shift, capsLock), Highlight.NONE, cell, large = true) { down ->
                    if (down) keyboard.pressKey(key.keyCode) else keyboard.releaseKey(key.keyCode)
                }
                is DeskKey.Action -> KeyCell(key.label, Highlight.NONE, cell) { down ->
                    if (down) keyboard.pressKey(key.keyCode) else keyboard.releaseKey(key.keyCode)
                }
                is DeskKey.Sticky -> {
                    val highlight = when (modifierStates[key.modifier]) {
                        StickyModifiers.State.ONCE -> Highlight.ACTIVE
                        StickyModifiers.State.LOCKED -> Highlight.LOCKED
                        else -> Highlight.NONE
                    }
                    KeyCell(key.label, highlight, cell) { down ->
                        if (down) keyboard.modifiers.tap(key.modifier, SystemClock.uptimeMillis())
                    }
                }
                is DeskKey.CapsLock -> KeyCell("Caps", if (capsLock) Highlight.LOCKED else Highlight.NONE, cell) { down ->
                    if (down) keyboard.toggleCapsLock()
                }
                is DeskKey.Fn -> KeyCell("Fn", if (functionKeys) Highlight.ACTIVE else Highlight.NONE, cell) { down ->
                    if (down) onToggleFunctionKeys()
                }
                is DeskKey.Menu -> KeyCell("☰", Highlight.NONE, cell) { down ->
                    if (down) onMenuKey()
                }
            }
        }
    }
}

private enum class Highlight { NONE, ACTIVE, LOCKED }

/** A key that reports presses and releases. */
@Composable
private fun KeyCell(label: String, highlight: Highlight, modifier: Modifier, large: Boolean = false, onPress: (down: Boolean) -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val currentOnPress by rememberUpdatedState(onPress)
    val background = when {
        highlight == Highlight.LOCKED -> colors.primary
        pressed || highlight == Highlight.ACTIVE -> colors.primaryContainer
        else -> colors.surfaceContainerHighest
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val press = currentOnPress
                    pressed = true
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    press(true)
                    // Also when the key leaves the screen mid-press, so no key stays held.
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        press(false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = if (large) 17.sp else 11.sp,
            fontWeight = if (large) FontWeight.Normal else FontWeight.Medium,
            color = when (highlight) {
                Highlight.LOCKED -> colors.onPrimary
                Highlight.ACTIVE -> colors.onPrimaryContainer
                Highlight.NONE -> colors.onSurface
            },
            maxLines = 1,
            softWrap = false,
        )
    }
}

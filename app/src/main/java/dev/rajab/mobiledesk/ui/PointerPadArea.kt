package dev.rajab.mobiledesk.ui

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rajab.mobiledesk.R
import dev.rajab.mobiledesk.input.PointerPad
import dev.rajab.mobiledesk.settings.PointerMode

/**
 * The pointer pad in its [mode], with a row of buttons that is the same in every mode and
 * layout, so they stay under the thumb: Left, the mode switch, the Scroll toggle, Right, ▾
 * (shows less below the browser, [onNextLayout]) and settings.
 */
@Composable
fun PointerPadArea(
    pad: PointerPad,
    mode: PointerMode,
    onModeChange: (PointerMode) -> Unit,
    onOpenSettings: () -> Unit,
    onNextLayout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollMode by pad.scrollMode.collectAsStateWithLifecycle()
    Column(modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PadSurface(pad, mode, Modifier.weight(1f).fillMaxWidth())
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MouseButton(stringResource(R.string.mouse_left), MotionEvent.BUTTON_PRIMARY, pad, Modifier.weight(1.2f))
            PadButton(stringResource(modeLabel(mode)), highlighted = false, Modifier.weight(1.4f)) { onModeChange(mode.next()) }
            PadButton(stringResource(R.string.pad_scroll), highlighted = scrollMode, Modifier.weight(1f)) {
                pad.setScrollMode(!scrollMode)
            }
            MouseButton(stringResource(R.string.mouse_right), MotionEvent.BUTTON_SECONDARY, pad, Modifier.weight(1.2f))
            PadButton("▾", highlighted = false, Modifier.width(40.dp)) { onNextLayout() }
            PadButton("⚙", highlighted = false, Modifier.width(44.dp)) { onOpenSettings() }
        }
    }
}

fun modeLabel(mode: PointerMode): Int = when (mode) {
    PointerMode.TOUCHPAD -> R.string.mode_touchpad
    PointerMode.JOYSTICK -> R.string.mode_joystick
    PointerMode.TRACKBALL -> R.string.mode_trackball
}

@Composable
private fun PadSurface(pad: PointerPad, mode: PointerMode, modifier: Modifier) {
    val animating by pad.animating.collectAsStateWithLifecycle()
    // The joystick's centre and the finger, in pixels, to draw the stick.
    var stick by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    val colors = MaterialTheme.colorScheme

    DisposableEffect(pad) { onDispose { pad.cancel(SystemClock.uptimeMillis()) } }
    LaunchedEffect(mode) { stick = null }
    LaunchedEffect(animating) {
        if (!animating) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (pad.animating.value) {
            withFrameMillis { now ->
                pad.tick(now - last, SystemClock.uptimeMillis())
                last = now
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh)
            .pointerInput(pad, mode) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isCancel() }) {
                            pad.cancel(event.changes.first().uptimeMillis)
                            if (!pad.joystick.isHeld) stick = null
                            event.changes.forEach { it.consume() }
                            continue
                        }
                        for (change in event.changes) {
                            val x = change.position.x / density
                            val y = change.position.y / density
                            val id = change.id.value
                            val time = change.uptimeMillis
                            when {
                                change.changedToDownIgnoreConsumed() -> {
                                    pad.onDown(id, x, y, time)
                                    if (mode == PointerMode.JOYSTICK && pad.joystick.isHeld && stick == null) {
                                        stick = change.position to change.position
                                    }
                                }
                                change.changedToUpIgnoreConsumed() -> {
                                    pad.onUp(id, time)
                                    if (!pad.joystick.isHeld) stick = null
                                }
                                change.pressed && change.position != change.previousPosition -> {
                                    pad.onMove(id, x, y, time)
                                    stick?.let { (centre, _) ->
                                        stick = centre to centre + Offset(pad.joystick.offsetX, pad.joystick.offsetY) * density
                                    }
                                }
                            }
                            change.consume()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(
                when (mode) {
                    PointerMode.TOUCHPAD -> R.string.hint_touchpad
                    PointerMode.JOYSTICK -> R.string.hint_joystick
                    PointerMode.TRACKBALL -> R.string.hint_trackball
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(16.dp),
        )
        stick?.let { (centre, finger) ->
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(colors.outline, radius = 64.dp.toPx(), center = centre, style = Stroke(2.dp.toPx()))
                drawLine(colors.primary, centre, finger, strokeWidth = 6.dp.toPx())
                drawCircle(colors.primary, radius = 18.dp.toPx(), center = finger)
            }
        }
    }
}

@Composable
private fun MouseButton(label: String, button: Int, pad: PointerPad, modifier: Modifier) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) colors.primaryContainer else colors.surfaceContainerHighest)
            .pointerInput(pad) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    pad.setButton(button, pressed = true, timeMs = down.uptimeMillis)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        pad.setButton(button, pressed = false, timeMs = SystemClock.uptimeMillis())
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onSurface) }
}

@Composable
private fun PadButton(label: String, highlighted: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val currentOnClick by rememberUpdatedState(onClick)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) colors.primary else colors.surfaceContainerHighest)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (waitForUpOrCancellation() != null) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (highlighted) colors.onPrimary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

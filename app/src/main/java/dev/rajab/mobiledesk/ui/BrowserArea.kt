package dev.rajab.mobiledesk.ui

import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rajab.mobiledesk.display.FrameSize
import dev.rajab.mobiledesk.display.PointerCursor
import dev.rajab.mobiledesk.input.Haptic
import dev.rajab.mobiledesk.input.MouseButton
import dev.rajab.mobiledesk.input.MouseSample
import dev.rajab.mobiledesk.screen.BrowserHost

/**
 * The browser: Android renders the shown window's virtual screen into this area's surface at
 * the desktop size, scaled to fit, with the pointer drawn on top in the shape the page asks for. A tap moves the pointer there
 * and clicks, a long press right-clicks, and a drag scrolls the page like a finger on a
 * touchscreen. A connected mouse points, clicks and scrolls directly.
 */
@Composable
fun BrowserArea(host: BrowserHost, pointerSize: Dp, modifier: Modifier = Modifier) {
    val pageSize by host.pageSize.collectAsStateWithLifecycle()
    val pointer by host.pointer.collectAsStateWithLifecycle()
    val haptic = LocalHaptics.current
    val cursorShape by host.cursor.collectAsStateWithLifecycle()
    var areaSize by remember { mutableStateOf(IntSize.Zero) }
    val page by rememberUpdatedState(pageSize)
    val cursorHeight = with(LocalDensity.current) { pointerSize.toPx() }
    // Made again when the size changes, so a new size shows at once.
    val cursor = remember(cursorHeight) { PointerCursor(cursorHeight) }

    LaunchedEffect(areaSize) {
        if (areaSize != IntSize.Zero) host.setArea(areaSize.width, areaSize.height)
    }

    Box(
        modifier
            .clipToBounds()
            .onSizeChanged { areaSize = it }
            .pointerInput(host) { awaitEachGesture { touchGesture(host, haptic) { page } } }
            .pointerInput(host) { awaitPointerEventScope { mouseEvents(host) { page } } },
    ) {
        AndroidView(
            factory = { context ->
                SurfaceView(context).apply {
                    holder.addCallback(
                        object : SurfaceHolder.Callback {
                            override fun surfaceCreated(holder: SurfaceHolder) = host.setSurface(holder.surface)

                            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

                            override fun surfaceDestroyed(holder: SurfaceHolder) = host.setSurface(null)
                        },
                    )
                }
            },
            // The surface keeps the desktop's size; Android scales it to the area.
            update = { view -> pageSize?.let { view.holder.setFixedSize(it.width, it.height) } },
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(Modifier.fillMaxSize()) {
            val at = pointer ?: return@Canvas
            val x = at.x * size.width / at.width
            val y = at.y * size.height / at.height
            drawIntoCanvas { cursor.draw(it.nativeCanvas, x, y, cursorShape) }
        }
    }
}

private enum class TouchOutcome { TAP, DRAG, CANCEL }

/** Phone pixels in the area to CSS pixels on the page. */
private fun AwaitPointerEventScope.toPage(position: Offset, page: FrameSize) =
    Offset(position.x * page.width / size.width.coerceAtLeast(1), position.y * page.height / size.height.coerceAtLeast(1))

private suspend fun AwaitPointerEventScope.touchGesture(host: BrowserHost, haptic: (Haptic) -> Unit, page: () -> FrameSize?) {
    val down = awaitFirstDown(requireUnconsumed = false)
    if (down.type == PointerType.Mouse) return
    val start = toPage(down.position, page() ?: return)
    val outcome = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                ?: return@withTimeoutOrNull TouchOutcome.CANCEL
            if (!change.pressed) return@withTimeoutOrNull if (change.isCancel()) TouchOutcome.CANCEL else TouchOutcome.TAP
            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                return@withTimeoutOrNull TouchOutcome.DRAG
            }
        }
        @Suppress("UNREACHABLE_CODE")
        TouchOutcome.CANCEL
    }
    when (outcome) {
        TouchOutcome.TAP -> {
            host.moveTo(start.x, start.y)
            host.click(MouseButton.PRIMARY)
        }
        // Held still: a right-click, as a long press is on touchscreen laptops.
        null -> {
            haptic(Haptic.LONG_PRESS)
            host.moveTo(start.x, start.y)
            host.click(MouseButton.SECONDARY)
            waitForUp(down.id)
        }
        TouchOutcome.DRAG -> {
            host.finger(MotionEvent.ACTION_DOWN, start.x, start.y)
            while (true) {
                val current = page() ?: break
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change == null) {
                    host.finger(MotionEvent.ACTION_CANCEL, start.x, start.y)
                    break
                }
                val at = toPage(change.position, current)
                if (change.isCancel()) {
                    host.finger(MotionEvent.ACTION_CANCEL, at.x, at.y)
                    break
                }
                change.consume()
                if (change.pressed) {
                    host.finger(MotionEvent.ACTION_MOVE, at.x, at.y)
                } else {
                    host.finger(MotionEvent.ACTION_UP, at.x, at.y)
                    break
                }
            }
        }
        TouchOutcome.CANCEL -> Unit
    }
}

/**
 * Whether this lift is really a cancel, e.g. a system back gesture taking the touch: Compose
 * reports a cancel as a lift that arrives already consumed.
 */
internal fun PointerInputChange.isCancel() = !pressed && previousPressed && isConsumed

private suspend fun AwaitPointerEventScope.waitForUp(id: PointerId) {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return
        change.consume()
        if (!change.pressed) return
    }
}

private suspend fun AwaitPointerEventScope.mouseEvents(host: BrowserHost, page: () -> FrameSize?) {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull() ?: continue
        if (change.type != PointerType.Mouse) continue
        val current = page() ?: continue
        val buttons = (if (event.buttons.isPrimaryPressed) MotionEvent.BUTTON_PRIMARY else 0) or
            (if (event.buttons.isSecondaryPressed) MotionEvent.BUTTON_SECONDARY else 0) or
            (if (event.buttons.isTertiaryPressed) MotionEvent.BUTTON_TERTIARY else 0)
        if (event.type == PointerEventType.Scroll) {
            host.mouse(sample(buttons, vertical = -change.scrollDelta.y, horizontal = change.scrollDelta.x))
        } else {
            val at = toPage(change.position, current)
            host.moveTo(at.x, at.y)
            host.mouse(sample(buttons))
        }
        change.consume()
    }
}

private fun sample(buttons: Int, vertical: Float = 0f, horizontal: Float = 0f) = MouseSample(
    relativeX = 0f,
    relativeY = 0f,
    absoluteX = 0f,
    absoluteY = 0f,
    buttonState = buttons,
    verticalScroll = vertical,
    horizontalScroll = horizontal,
    hasAbsolute = false,
)

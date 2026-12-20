package dev.rajab.mobiledesk.display

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/**
 * The mouse pointer drawn over the page, in each [CursorShape]: the virtual screen has no
 * pointer of its own. Shapes are white with a black outline, as desktop pointers are, and drawn
 * in units of about a twentieth of the arrow's height, with the hotspot (the point that clicks)
 * at the origin, so every shape, outline included, scales with [heightPx]. Each is drawn at its
 * hotspot, and cut off at the browser area's edges as desktop pointers are at the screen's.
 */
class PointerCursor(heightPx: Float) {
    private val scale = heightPx / ARROW_HEIGHT

    private sealed interface Part

    /** A white area with a black outline. */
    private class Fill(val path: Path) : Part

    /** A black line with a white edge, so it shows on any background. */
    private class Line(val path: Path, val width: Float = 1.4f) : Part

    /** A thin black line without an edge, inside a [Fill]. */
    private class Ink(val path: Path) : Part

    private class Glyph(val text: String, val x: Float, val y: Float, val size: Float) : Part

    private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val outline = stroke(Color.BLACK, 1f)
    private val edge = stroke(Color.WHITE, 1f)
    private val ink = stroke(Color.BLACK, 1f)
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    private val drawings: Map<CursorShape, List<Part>> = CursorShape.entries.associateWith(::drawing)

    /** Draws the pointer in [shape] with its hotspot at ([x], [y]). */
    fun draw(canvas: Canvas, x: Float, y: Float, shape: CursorShape = CursorShape.ARROW) {
        val parts = drawings.getValue(shape)
        if (parts.isEmpty()) return
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scale, scale)
        parts.forEach { draw(canvas, it) }
        canvas.restore()
    }

    private fun draw(canvas: Canvas, part: Part) {
        when (part) {
            is Fill -> {
                canvas.drawPath(part.path, white)
                canvas.drawPath(part.path, outline)
            }
            is Line -> {
                edge.strokeWidth = part.width + 2f
                canvas.drawPath(part.path, edge)
                ink.strokeWidth = part.width
                canvas.drawPath(part.path, ink)
            }
            is Ink -> {
                ink.strokeWidth = 0.8f
                canvas.drawPath(part.path, ink)
            }
            is Glyph -> {
                glyph.textSize = part.size
                glyph.style = Paint.Style.STROKE
                glyph.strokeWidth = 2f
                glyph.color = Color.WHITE
                canvas.drawText(part.text, part.x, part.y, glyph)
                glyph.style = Paint.Style.FILL
                glyph.color = Color.BLACK
                canvas.drawText(part.text, part.x, part.y, glyph)
            }
        }
    }

    private fun drawing(shape: CursorShape): List<Part> = when (shape) {
        CursorShape.HIDDEN -> emptyList()
        CursorShape.ARROW -> listOf(Fill(arrow()))
        CursorShape.HAND -> hand()
        CursorShape.TEXT -> listOf(Line(iBeam()))
        CursorShape.VERTICAL_TEXT -> listOf(Line(iBeam().rotated(90f)))
        CursorShape.PROGRESS -> listOf(
            Fill(arrow()),
            Fill(Path().apply { addCircle(14f, 15f, 4.2f, Path.Direction.CW) }),
            Line(Path().apply { addArc(RectF(12f, 13f, 16f, 17f), -90f, 270f) }, width = 1.2f),
        )
        CursorShape.CROSSHAIR -> listOf(
            Line(
                Path().apply {
                    segment(-9f, 0f, -2.5f, 0f)
                    segment(2.5f, 0f, 9f, 0f)
                    segment(0f, -9f, 0f, -2.5f)
                    segment(0f, 2.5f, 0f, 9f)
                },
                width = 1.2f,
            ),
        )
        CursorShape.HELP -> listOf(Fill(arrow()), Glyph("?", 15f, 19.5f, 11f))
        CursorShape.CONTEXT_MENU -> listOf(
            Fill(arrow()),
            Fill(rect(11f, 10f, 19f, 19f)),
            Ink(Path().apply { for (y in listOf(12.5f, 14.5f, 16.5f)) segment(12.5f, y, 17.5f, y) }),
        )
        CursorShape.COPY -> listOf(
            Fill(arrow()),
            Fill(rect(11.5f, 11.5f, 19f, 19f)),
            Ink(Path().apply { segment(15.25f, 13f, 15.25f, 17.5f); segment(13f, 15.25f, 17.5f, 15.25f) }),
        )
        CursorShape.ALIAS -> listOf(
            Fill(arrow()),
            Fill(rect(11.5f, 11.5f, 19f, 19f)),
            Ink(Path().apply { segment(13f, 17.5f, 17.5f, 13f); segment(14.5f, 13f, 17.5f, 13f); segment(17.5f, 13f, 17.5f, 16f) }),
        )
        CursorShape.NOT_ALLOWED -> listOf(Fill(notAllowed()))
        CursorShape.CELL -> listOf(Fill(union(rect(-7f, -2.2f, 7f, 2.2f), rect(-2.2f, -7f, 2.2f, 7f))))
        CursorShape.MOVE -> listOf(Fill(union(doubleArrow(), doubleArrow().rotated(90f))))
        CursorShape.RESIZE_HORIZONTAL -> listOf(Fill(doubleArrow()))
        CursorShape.RESIZE_VERTICAL -> listOf(Fill(doubleArrow().rotated(90f)))
        CursorShape.RESIZE_DIAGONAL_DOWN -> listOf(Fill(doubleArrow().rotated(45f)))
        CursorShape.RESIZE_DIAGONAL_UP -> listOf(Fill(doubleArrow().rotated(-45f)))
        CursorShape.GRAB -> openHand()
        CursorShape.GRABBING -> closedHand()
        CursorShape.ZOOM_IN -> magnifier(plus = true)
        CursorShape.ZOOM_OUT -> magnifier(plus = false)
    }

    /** The arrow, its tip the hotspot. */
    private fun arrow() = Path().apply {
        moveTo(0f, 0f)
        lineTo(0f, 16f)
        lineTo(4f, 12f)
        lineTo(7f, 19f)
        lineTo(9.5f, 18f)
        lineTo(6.5f, 11f)
        lineTo(11.5f, 11f)
        close()
    }

    /** A pointing hand, the tip of its finger the hotspot. */
    private fun hand(): List<Part> = listOf(
        Fill(
            union(
                roundRect(-1.75f, 0f, 1.75f, 11f, 1.75f),
                roundRect(1.75f, 5.5f, 4.75f, 12f, 1.5f),
                roundRect(4.75f, 6.5f, 7.75f, 12f, 1.5f),
                roundRect(7.75f, 8f, 10.5f, 12.5f, 1.375f),
                roundRect(-1.75f, 9f, 10.5f, 19.5f, 3f),
                roundRect(-7f, -1.6f, 0f, 1.6f, 1.6f).rotated(40f).moved(0.5f, 15f),
            ),
        ),
        Ink(Path().apply { segment(1.75f, 8.5f, 1.75f, 11.5f); segment(4.75f, 9f, 4.75f, 11.5f); segment(7.75f, 10f, 7.75f, 12f) }),
    )

    /** An open hand, centred on the palm. */
    private fun openHand(): List<Part> = listOf(
        Fill(
            union(
                roundRect(-6f, -8f, -3.4f, 0f, 1.3f),
                roundRect(-3.2f, -10f, -0.6f, 0f, 1.3f),
                roundRect(-0.4f, -9.5f, 2.2f, 0f, 1.3f),
                roundRect(2.4f, -7.5f, 5f, 0f, 1.3f),
                roundRect(-6f, -3f, 6.5f, 8f, 3f),
                roundRect(-6f, -1.4f, 0f, 1.4f, 1.4f).rotated(30f).moved(-4.5f, 3f),
            ),
        ),
        Ink(Path().apply { for (x in listOf(-3.3f, -0.5f, 2.3f)) segment(x, -3f, x, 0f) }),
    )

    /** A hand holding on, centred on the palm. */
    private fun closedHand(): List<Part> = listOf(
        Fill(
            union(
                roundRect(-6f, -4.5f, -3.4f, 1f, 1.3f),
                roundRect(-3.2f, -5f, -0.6f, 1f, 1.3f),
                roundRect(-0.4f, -5f, 2.2f, 1f, 1.3f),
                roundRect(2.4f, -4.5f, 5f, 1f, 1.3f),
                roundRect(-6f, -2f, 6f, 7.5f, 3f),
                roundRect(-4f, -1.4f, 0f, 1.4f, 1.4f).rotated(10f).moved(-4.5f, 2f),
            ),
        ),
        Ink(Path().apply { for (x in listOf(-3.3f, -0.5f, 2.3f)) segment(x, -3.5f, x, -1f) }),
    )

    /** A magnifying glass, centred on the lens. */
    private fun magnifier(plus: Boolean): List<Part> = listOf(
        Line(Path().apply { segment(4.2f, 4.2f, 9.5f, 9.5f) }, width = 2.4f),
        Fill(Path().apply { addCircle(0f, 0f, 6f, Path.Direction.CW) }),
        Line(
            Path().apply {
                segment(-2.8f, 0f, 2.8f, 0f)
                if (plus) segment(0f, -2.8f, 0f, 2.8f)
            },
            width = 1.2f,
        ),
    )

    /** A text beam, centred. */
    private fun iBeam() = Path().apply {
        segment(-3f, -9f, 3f, -9f)
        segment(0f, -9f, 0f, 9f)
        segment(-3f, 9f, 3f, 9f)
    }

    /** A left-right arrow, centred. */
    private fun doubleArrow() = Path().apply {
        moveTo(-10f, 0f)
        lineTo(-5.5f, -4.5f)
        lineTo(-5.5f, -1.5f)
        lineTo(5.5f, -1.5f)
        lineTo(5.5f, -4.5f)
        lineTo(10f, 0f)
        lineTo(5.5f, 4.5f)
        lineTo(5.5f, 1.5f)
        lineTo(-5.5f, 1.5f)
        lineTo(-5.5f, 4.5f)
        close()
    }

    /** A ring with a bar across, centred. */
    private fun notAllowed(): Path {
        val ring = Path().apply { addCircle(0f, 0f, 8f, Path.Direction.CW) }
        ring.op(Path().apply { addCircle(0f, 0f, 5.3f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        return union(ring, rect(-6.5f, -1.4f, 6.5f, 1.4f).rotated(45f))
    }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private fun Path.segment(x1: Float, y1: Float, x2: Float, y2: Float) {
        moveTo(x1, y1)
        lineTo(x2, y2)
    }

    private fun rect(left: Float, top: Float, right: Float, bottom: Float) =
        Path().apply { addRect(left, top, right, bottom, Path.Direction.CW) }

    private fun roundRect(left: Float, top: Float, right: Float, bottom: Float, radius: Float) =
        Path().apply { addRoundRect(RectF(left, top, right, bottom), radius, radius, Path.Direction.CW) }

    /** This path turned [degrees] clockwise about the origin. */
    private fun Path.rotated(degrees: Float) = apply { transform(Matrix().apply { setRotate(degrees) }) }

    private fun Path.moved(dx: Float, dy: Float) = apply { offset(dx, dy) }

    private fun union(vararg paths: Path) = Path().apply { paths.forEach { op(it, Path.Op.UNION) } }

    private companion object {
        const val ARROW_HEIGHT = 19f
    }
}

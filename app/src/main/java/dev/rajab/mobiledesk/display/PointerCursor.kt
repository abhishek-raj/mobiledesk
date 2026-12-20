package dev.rajab.mobiledesk.display

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

/** The mouse pointer drawn over the page: the virtual screen has no pointer of its own. */
class PointerCursor(heightPx: Float) {
    private val scale = heightPx / ARROW_HEIGHT
    private val arrow = Path().apply {
        moveTo(0f, 0f)
        lineTo(0f, 16f)
        lineTo(4f, 12f)
        lineTo(7f, 19f)
        lineTo(9.5f, 18f)
        lineTo(6.5f, 11f)
        lineTo(11.5f, 11f)
        close()
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 1f
        strokeJoin = Paint.Join.ROUND
    }

    /** Draws the pointer with its tip at ([x], [y]). */
    fun draw(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scale, scale)
        canvas.drawPath(arrow, fill)
        canvas.drawPath(arrow, outline)
        canvas.restore()
    }

    private companion object {
        const val ARROW_HEIGHT = 19f
    }
}

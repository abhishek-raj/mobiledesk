package dev.rajab.mobiledesk.display

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The size of the desktop the browser draws, in CSS pixels: a standard desktop width, and the
 * height that keeps the browser area's aspect ratio. The desktop is then scaled to fit the area.
 */
object PageSize {
    /** 720p, 1080p, 1440p and 4K desktops. */
    val WIDTHS = listOf(1280, 1920, 2560, 3840)

    const val MIN_SCALE_PERCENT = 50
    const val MAX_SCALE_PERCENT = 300

    /** The standard width nearest to [physicalWidthPx]; the smaller one when two are as near. */
    fun nearestWidth(physicalWidthPx: Int): Int = WIDTHS.minBy { abs(it - physicalWidthPx) }

    /**
     * The desktop for a browser area of [areaWidthPx] x [areaHeightPx] physical pixels: [width]
     * (null: [nearestWidth]) divided by [scalePercent], as a desktop's display scaling does,
     * and as tall as the area's aspect ratio allows.
     */
    fun of(areaWidthPx: Int, areaHeightPx: Int, width: Int?, scalePercent: Int): FrameSize {
        require(areaWidthPx > 0 && areaHeightPx > 0) { "Area must not be empty: ${areaWidthPx}x$areaHeightPx" }
        val desktop = width ?: nearestWidth(areaWidthPx)
        val scale = scalePercent.coerceIn(MIN_SCALE_PERCENT, MAX_SCALE_PERCENT) / 100f
        val pageWidth = (desktop / scale).roundToInt().coerceAtLeast(1)
        val pageHeight = (pageWidth.toLong() * areaHeightPx / areaWidthPx.toFloat()).roundToInt().coerceAtLeast(1)
        return FrameSize(pageWidth, pageHeight)
    }
}

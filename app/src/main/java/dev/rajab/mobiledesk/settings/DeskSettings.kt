package dev.rajab.mobiledesk.settings

import dev.rajab.mobiledesk.display.PageSize

/** How the pointer pad moves the pointer. */
enum class PointerMode {
    /** Like a laptop touchpad: the pointer follows the finger, faster the quicker it moves. */
    TOUCHPAD,

    /** Hold and push: the pointer keeps moving, as fast as the finger is far from where it went down. */
    JOYSTICK,

    /** Flick to roll: the pointer keeps going after the finger lifts, slowing down. */
    TRACKBALL,
    ;

    fun next(): PointerMode = entries[(ordinal + 1) % entries.size]
}

/** MobileDesk's settings, all applied at once and kept across restarts. */
data class DeskSettings(
    /** The desktop width pages see, before scaling; null picks the one nearest to the phone's. */
    val pageWidth: Int? = null,
    /** Display scaling, as on a desktop: 125 makes everything a quarter bigger. */
    val scalePercent: Int = 100,
    val pointerMode: PointerMode = PointerMode.TOUCHPAD,
    /** Pointer speed, multiplied into every pad mode. */
    val sensitivity: Float = 1f,
    /** Content follows the fingers when scrolling, as on phones. */
    val naturalScroll: Boolean = true,
    /** The share of the screen's height the browser takes; the pad and keyboard get the rest. */
    val browserFraction: Float = 0.5f,
    /** The F1-F12 row above the keyboard. */
    val functionKeys: Boolean = false,
) {
    /** Keeps every value in its allowed range, e.g. after reading old or edited preferences. */
    fun sanitized(): DeskSettings = copy(
        pageWidth = pageWidth?.takeIf { it in PageSize.WIDTHS },
        scalePercent = scalePercent.coerceIn(SCALES.first(), SCALES.last()),
        sensitivity = sensitivity.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY),
        browserFraction = browserFraction.coerceIn(MIN_BROWSER_FRACTION, MAX_BROWSER_FRACTION),
    )

    companion object {
        val SCALES = listOf(100, 125, 150, 175, 200)
        const val MIN_SENSITIVITY = 0.25f
        const val MAX_SENSITIVITY = 3f
        const val MIN_BROWSER_FRACTION = 0.3f
        const val MAX_BROWSER_FRACTION = 0.75f
    }
}

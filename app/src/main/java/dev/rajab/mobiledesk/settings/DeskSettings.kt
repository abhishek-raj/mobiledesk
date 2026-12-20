package dev.rajab.mobiledesk.settings

import dev.rajab.mobiledesk.display.PageSize
import dev.rajab.mobiledesk.input.HapticStrength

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

/** How tall the drawn pointer is, in dp; every pointer shape scales with it. */
enum class PointerSize(val dp: Int) {
    SMALL(16),
    NORMAL(20),
    LARGE(28),
    EXTRA_LARGE(36),
}

/** What the screen shows below the browser; the toggle goes through them in order. */
enum class DeskLayout {
    /** The pointer pad and the keyboard. */
    FULL,

    /** The pointer pad only; the browser takes the keyboard's place. */
    PAD_ONLY,

    /** Only the browser, with a handle to bring the rest back. */
    BROWSER_ONLY,
    ;

    fun next(): DeskLayout = entries[(ordinal + 1) % entries.size]

    /**
     * The browser's height in this layout, for a screen [total] high: [fraction] of it with the
     * pad and keyboard, as tall again as the [keyboard] without it (keeping at least [minPad]
     * for the pad), and all of it alone. Any unit, as long as all are the same.
     */
    fun browserHeight(total: Float, fraction: Float, keyboard: Float, minPad: Float): Float {
        val withKeyboard = total * fraction
        return when (this) {
            FULL -> withKeyboard
            PAD_ONLY -> {
                val pad = (total - withKeyboard - keyboard).coerceAtLeast(minPad).coerceAtMost(total - withKeyboard)
                total - pad
            }
            BROWSER_ONLY -> total
        }
    }
}

/** MobileDesk's settings, all applied at once and kept across restarts. */
data class DeskSettings(
    /** The desktop width pages see, before scaling; null picks the one nearest to the phone's. */
    val pageWidth: Int? = null,
    /** Display scaling, as on a desktop: 125 makes everything a quarter bigger. */
    val scalePercent: Int = 100,
    val pointerMode: PointerMode = PointerMode.TOUCHPAD,
    val pointerSize: PointerSize = PointerSize.NORMAL,
    /** Pointer speed, multiplied into every pad mode. */
    val sensitivity: Float = 1f,
    /** Content follows the fingers when scrolling, as on phones. */
    val naturalScroll: Boolean = true,
    /** The share of the screen's height the browser takes; the pad and keyboard get the rest. */
    val browserFraction: Float = 0.5f,
    /** The F1-F12 row above the keyboard. */
    val functionKeys: Boolean = false,
    /** The phone's screen stays on while MobileDesk is shown. */
    val keepScreenOn: Boolean = true,
    /** The address of the link under the pointer shows at the bottom of the page, against fake links. */
    val showLinkAddresses: Boolean = true,
    /** No screenshots or screen recordings (nor the Recents preview) while a private window is shown. */
    val blockPrivateScreenshots: Boolean = false,
    /** Keys, buttons and clicks vibrate (if the phone's touch feedback is on too). */
    val vibrate: Boolean = true,
    val vibrateStrength: HapticStrength = HapticStrength.NORMAL,
    /** The layout chosen without a hardware keyboard. */
    val layout: DeskLayout = DeskLayout.FULL,
    /** The layout chosen while a hardware keyboard is connected: the on-screen one is not needed. */
    val layoutWithKeyboard: DeskLayout = DeskLayout.PAD_ONLY,
) {
    /** The layout to show, with or without a [hardwareKeyboard]. */
    fun layoutFor(hardwareKeyboard: Boolean): DeskLayout = if (hardwareKeyboard) layoutWithKeyboard else layout

    /** Chooses [layout] for when there is a [hardwareKeyboard], or when there is not. */
    fun withLayout(hardwareKeyboard: Boolean, layout: DeskLayout): DeskSettings =
        if (hardwareKeyboard) copy(layoutWithKeyboard = layout) else copy(layout = layout)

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

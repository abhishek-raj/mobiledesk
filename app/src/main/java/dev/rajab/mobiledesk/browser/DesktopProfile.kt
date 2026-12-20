package dev.rajab.mobiledesk.browser

import dev.rajab.mobiledesk.display.FrameSize
import org.mozilla.gecko.MobileDeskScreen
import org.mozilla.geckoview.GeckoRuntimeSettings
import java.io.File

/**
 * Makes pages treat the browser area as a desktop computer's screen driven by a mouse, instead
 * of a phone's. Android builds of Gecko otherwise report a touchscreen without hover, a
 * phone-sized screen and dense pixels, so sites switch to touch layouts, hide hover menus or zoom in.
 *
 * Applied when the browser engine starts; [setScreenSize] changes the screen size later.
 */
internal object DesktopProfile {
    private const val POINTER_FINE = 1 shl 1
    private const val POINTER_HOVER = 1 shl 2

    /** One CSS pixel per pixel of the virtual screen, as on a desktop at 100% scaling. */
    private const val DENSITY = 1.0f

    /**
     * Gecko preferences, which GeckoView only accepts through a config file. Videos in several
     * tabs may play at once, as on a desktop, rather than starting one pausing the others.
     */
    fun prefs(): Map<String, Any> = linkedMapOf<String, Any>(
        // CSS `(pointer: fine)` and `(hover: hover)`: a mouse rather than a finger.
        "ui.primaryPointerCapabilities" to (POINTER_FINE or POINTER_HOVER),
        "ui.allPointerCapabilities" to (POINTER_FINE or POINTER_HOVER),
        // No touch events or touch points, which sites use to pick touch layouts.
        "dom.w3c_touch_events.enabled" to 0,
        "dom.maxtouchpoints.testing.value" to 0,
        // Pages lay out as wide as the window, as on a desktop, whatever their meta viewport
        // says; otherwise windows narrower than 980 CSS pixels get a 980-pixel-wide layout.
        "dom.meta-viewport.enabled" to false,
        // Scrollbars that stay visible instead of mobile overlay scrollbars.
        "ui.useOverlayScrollbars" to 0,
        "media.audioFocus.management" to false,
    )

    fun configYaml(): String = buildString {
        appendLine("prefs:")
        prefs().forEach { (name, value) -> appendLine("  $name: $value") }
    }

    /** [screen] is reported to pages as the screen size until [setScreenSize] changes it. */
    fun apply(builder: GeckoRuntimeSettings.Builder, configDir: File, screen: FrameSize): GeckoRuntimeSettings.Builder {
        val config = File(configDir, "geckoview-config.yaml").apply { writeText(configYaml()) }
        return builder
            .configFilePath(config.absolutePath)
            .displayDensityOverride(DENSITY)
            .screenSizeOverride(screen.width, screen.height)
            // Phone conveniences that feel like unwanted zooming on a desktop.
            .inputAutoZoomEnabled(false)
            .doubleTapZoomingEnabled(false)
            .fontInflation(false)
    }

    /** Reports [screen] to pages as the screen size from now on, in the running engine. */
    fun setScreenSize(screen: FrameSize) = MobileDeskScreen.setSize(screen.width, screen.height)
}

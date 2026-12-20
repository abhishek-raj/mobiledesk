package dev.rajab.mobiledesk.ui

import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import dev.rajab.mobiledesk.input.Haptic
import dev.rajab.mobiledesk.input.HapticFeedback
import dev.rajab.mobiledesk.settings.DeskSettings

/**
 * Every vibration MobileDesk makes, as [settings] say: off, light or normal. It goes through
 * [View.performHapticFeedback] on the shown activity's [view], so the phone's own touch feedback
 * setting applies too, and no vibrate permission is needed. Main thread.
 */
class Haptics(private val settings: () -> DeskSettings) {
    /** The view vibrations go through, while MobileDesk is shown. */
    var view: View? = null

    fun perform(haptic: Haptic) {
        val current = settings()
        if (!current.vibrate) return
        view?.performHapticFeedback(HapticFeedback.constant(haptic, current.vibrateStrength))
    }
}

/** [Haptics.perform] for the Compose screens. */
val LocalHaptics = staticCompositionLocalOf<(Haptic) -> Unit> { {} }

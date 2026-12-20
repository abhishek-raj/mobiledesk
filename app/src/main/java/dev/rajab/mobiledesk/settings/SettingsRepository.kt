package dev.rajab.mobiledesk.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import dev.rajab.mobiledesk.input.HapticStrength
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keeps [DeskSettings] in shared preferences. Main thread. */
class SettingsRepository(private val preferences: SharedPreferences) {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<DeskSettings> = _settings.asStateFlow()

    fun update(change: (DeskSettings) -> DeskSettings) {
        val settings = change(_settings.value).sanitized()
        if (settings == _settings.value) return
        preferences.edit {
            if (settings.pageWidth == null) remove(KEY_PAGE_WIDTH) else putInt(KEY_PAGE_WIDTH, settings.pageWidth)
            putInt(KEY_SCALE, settings.scalePercent)
            putString(KEY_POINTER_MODE, settings.pointerMode.name)
            putString(KEY_POINTER_SIZE, settings.pointerSize.name)
            putFloat(KEY_SENSITIVITY, settings.sensitivity)
            putBoolean(KEY_NATURAL_SCROLL, settings.naturalScroll)
            putFloat(KEY_BROWSER_FRACTION, settings.browserFraction)
            putBoolean(KEY_FUNCTION_KEYS, settings.functionKeys)
            putBoolean(KEY_KEEP_SCREEN_ON, settings.keepScreenOn)
            putBoolean(KEY_VIBRATE, settings.vibrate)
            putBoolean(KEY_SHOW_LINK_ADDRESSES, settings.showLinkAddresses)
            putBoolean(KEY_BLOCK_PRIVATE_SCREENSHOTS, settings.blockPrivateScreenshots)
            putString(KEY_VIBRATE_STRENGTH, settings.vibrateStrength.name)
            putString(KEY_LAYOUT, settings.layout.name)
            putString(KEY_LAYOUT_WITH_KEYBOARD, settings.layoutWithKeyboard.name)
            // From before extensions could be switched off in their own list.
            remove(KEY_AD_BLOCKER)
        }
        _settings.value = settings
    }

    private fun load(): DeskSettings {
        val defaults = DeskSettings()
        return DeskSettings(
            pageWidth = if (preferences.contains(KEY_PAGE_WIDTH)) preferences.getInt(KEY_PAGE_WIDTH, 0) else null,
            scalePercent = preferences.getInt(KEY_SCALE, defaults.scalePercent),
            pointerMode = preferences.getString(KEY_POINTER_MODE, null)
                ?.let { name -> PointerMode.entries.firstOrNull { it.name == name } }
                ?: defaults.pointerMode,
            pointerSize = preferences.getString(KEY_POINTER_SIZE, null)
                ?.let { name -> PointerSize.entries.firstOrNull { it.name == name } }
                ?: defaults.pointerSize,
            sensitivity = preferences.getFloat(KEY_SENSITIVITY, defaults.sensitivity),
            naturalScroll = preferences.getBoolean(KEY_NATURAL_SCROLL, defaults.naturalScroll),
            browserFraction = preferences.getFloat(KEY_BROWSER_FRACTION, defaults.browserFraction),
            functionKeys = preferences.getBoolean(KEY_FUNCTION_KEYS, defaults.functionKeys),
            keepScreenOn = preferences.getBoolean(KEY_KEEP_SCREEN_ON, defaults.keepScreenOn),
            vibrate = preferences.getBoolean(KEY_VIBRATE, defaults.vibrate),
            showLinkAddresses = preferences.getBoolean(KEY_SHOW_LINK_ADDRESSES, defaults.showLinkAddresses),
            blockPrivateScreenshots = preferences.getBoolean(KEY_BLOCK_PRIVATE_SCREENSHOTS, defaults.blockPrivateScreenshots),
            vibrateStrength = preferences.getString(KEY_VIBRATE_STRENGTH, null)
                ?.let { name -> HapticStrength.entries.firstOrNull { it.name == name } }
                ?: defaults.vibrateStrength,
            layout = layout(KEY_LAYOUT) ?: defaults.layout,
            layoutWithKeyboard = layout(KEY_LAYOUT_WITH_KEYBOARD) ?: defaults.layoutWithKeyboard,
        ).sanitized()
    }

    private fun layout(key: String): DeskLayout? =
        preferences.getString(key, null)?.let { name -> DeskLayout.entries.firstOrNull { it.name == name } }

    private companion object {
        const val KEY_PAGE_WIDTH = "page_width"
        const val KEY_SCALE = "scale_percent"
        const val KEY_POINTER_MODE = "pointer_mode"
        const val KEY_POINTER_SIZE = "pointer_size"
        const val KEY_SENSITIVITY = "sensitivity"
        const val KEY_NATURAL_SCROLL = "natural_scroll"
        const val KEY_BROWSER_FRACTION = "browser_fraction"
        const val KEY_FUNCTION_KEYS = "function_keys"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_VIBRATE = "vibrate"
        const val KEY_SHOW_LINK_ADDRESSES = "show_link_addresses"
        const val KEY_BLOCK_PRIVATE_SCREENSHOTS = "block_private_screenshots"
        const val KEY_VIBRATE_STRENGTH = "vibrate_strength"
        const val KEY_LAYOUT = "layout"
        const val KEY_LAYOUT_WITH_KEYBOARD = "layout_with_keyboard"
        const val KEY_AD_BLOCKER = "ad_blocker"
    }
}

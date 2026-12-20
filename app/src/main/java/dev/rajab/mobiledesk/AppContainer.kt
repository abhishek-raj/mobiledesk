package dev.rajab.mobiledesk

import android.content.Context
import android.os.SystemClock
import dev.rajab.mobiledesk.browser.BrowserController
import dev.rajab.mobiledesk.input.OnScreenKeyboard
import dev.rajab.mobiledesk.input.PointerPad
import dev.rajab.mobiledesk.input.StickyModifiers
import dev.rajab.mobiledesk.screen.BrowserHost
import dev.rajab.mobiledesk.settings.SettingsRepository
import dev.rajab.mobiledesk.ui.Haptics
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Application-wide objects, created once: the browser stays as it is while the activity comes and goes. */
class AppContainer(context: Context) {
    private val scope = MainScope()

    val settingsRepository = SettingsRepository(context.getSharedPreferences("settings", Context.MODE_PRIVATE))

    val browser = BrowserController(context)

    val host = BrowserHost(browser, settingsRepository.settings, scope)

    val keyboard = OnScreenKeyboard(host::key, StickyModifiers()).also { host.modifiers = it.modifiers }

    val haptics = Haptics { settingsRepository.settings.value }

    val pad = PointerPad(
        naturalScroll = { settingsRepository.settings.value.naturalScroll },
        sensitivity = { settingsRepository.settings.value.sensitivity },
        feedback = haptics::perform,
        emit = host::mouse,
    )

    init {
        scope.launch {
            settingsRepository.settings.map { it.showLinkAddresses }.distinctUntilChanged().collect(browser::setShowLinkAddresses)
        }
        scope.launch {
            settingsRepository.settings.map { it.pointerMode }.distinctUntilChanged().collect {
                pad.setMode(it, SystemClock.uptimeMillis())
            }
        }
    }

    /** Lets go of everything held, e.g. when the app leaves the screen mid-drag. */
    fun releaseInput() {
        val now = SystemClock.uptimeMillis()
        pad.releaseAll(now)
        keyboard.releaseAll()
        host.release()
    }
}

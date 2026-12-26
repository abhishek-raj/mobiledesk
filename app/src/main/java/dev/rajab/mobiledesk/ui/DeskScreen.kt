package dev.rajab.mobiledesk.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rajab.mobiledesk.AppContainer
import dev.rajab.mobiledesk.display.PageSize
import dev.rajab.mobiledesk.input.Haptic
import dev.rajab.mobiledesk.input.MouseButton
import dev.rajab.mobiledesk.settings.DeskLayout

/**
 * The browser on top; below it the pointer pad and the keyboard, the pad alone, or nothing, as
 * the [DeskLayout] chosen says. A connected hardware keyboard has its own choice, the pad alone
 * at first.
 */
@Composable
fun DeskScreen(container: AppContainer, version: String) {
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
    val pageSize by container.host.pageSize.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val hardwareKeyboard = configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
        configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    val layout = settings.layoutFor(hardwareKeyboard)
    val nextLayout = { container.settingsRepository.update { it.withLayout(hardwareKeyboard, layout.next()) } }

    // Only while MobileDesk's window is on screen, as Android applies it to visible windows only.
    val rootView = LocalView.current
    DisposableEffect(rootView, settings.keepScreenOn) {
        rootView.keepScreenOn = settings.keepScreenOn
        onDispose { rootView.keepScreenOn = false }
    }
    // While a private window is shown, if asked: no screenshots, recordings or Recents preview.
    val shownPrivate by container.host.shownPrivate.collectAsStateWithLifecycle()
    val secure = settings.blockPrivateScreenshots && shownPrivate
    DisposableEffect(rootView, secure) {
        val window = rootView.context.activity()?.window
        if (secure) window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    DisposableEffect(rootView) {
        container.haptics.view = rootView
        onDispose { if (container.haptics.view === rootView) container.haptics.view = null }
    }

    CompositionLocalProvider(LocalHaptics provides remember(container) { container.haptics::perform }) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
            val browserHeight = layout.browserHeight(
                total = maxHeight.value,
                fraction = settings.browserFraction,
                keyboard = keyboardHeight(settings.functionKeys).value,
                minPad = MIN_PAD_HEIGHT.value,
            ).dp
            Column(Modifier.fillMaxSize()) {
                // The area's new size reaches the browser, which tells pages the new screen size.
                val browserOnly = layout == DeskLayout.BROWSER_ONLY
                Box(Modifier.fillMaxWidth().height(if (browserOnly) browserHeight - RESTORE_STRIP_HEIGHT else browserHeight)) {
                    BrowserArea(container.host, settings.pointerSize.dp.dp, Modifier.fillMaxSize())
                }
                if (browserOnly) RestoreStrip(Modifier.fillMaxWidth().height(RESTORE_STRIP_HEIGHT), onClick = nextLayout)
                if (layout != DeskLayout.BROWSER_ONLY) {
                    Column(Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.surfaceContainer)) {
                        PointerPadArea(
                            pad = container.pad,
                            mode = settings.pointerMode,
                            onModeChange = { mode -> container.settingsRepository.update { it.copy(pointerMode = mode) } },
                            onOpenSettings = { showSettings = true },
                            onNextLayout = nextLayout,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                        if (layout == DeskLayout.FULL) {
                            DesktopKeyboard(
                                keyboard = container.keyboard,
                                functionKeys = settings.functionKeys,
                                onToggleFunctionKeys = { container.settingsRepository.update { it.copy(functionKeys = !it.functionKeys) } },
                                onMenuKey = { container.host.click(MouseButton.SECONDARY) },
                                onHide = nextLayout,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            pageSize = pageSize,
            automaticWidth = container.host.areaWidth?.let(PageSize::nearestWidth),
            version = version,
            extensionsSection = { ExtensionsSection(container.browser.extensions, onTabOpened = { showSettings = false }) },
            onClearCertificateExceptions = container.browser::clearCertificateExceptions,
            onChange = container.settingsRepository::update,
            onDismiss = { showSettings = false },
        )
    }
}

/** The pad keeps at least this much room when the keyboard is hidden. */
private val MIN_PAD_HEIGHT = 160.dp

/** Below the page when it has the rest of the screen, so it covers nothing; brings the pad and keyboard back. */
private val RESTORE_STRIP_HEIGHT = 28.dp

@Composable
private fun RestoreStrip(modifier: Modifier, onClick: () -> Unit) {
    val haptic = LocalHaptics.current
    Box(
        modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable {
                haptic(Haptic.BUTTON)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("▴", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

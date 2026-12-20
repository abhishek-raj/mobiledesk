package dev.rajab.mobiledesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rajab.mobiledesk.AppContainer
import dev.rajab.mobiledesk.display.PageSize
import dev.rajab.mobiledesk.input.MouseButton

/** The browser on top; the pointer pad and the keyboard below it, always shown. */
@Composable
fun DeskScreen(container: AppContainer, version: String) {
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
    val pageSize by container.host.pageSize.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        BrowserArea(container.host, Modifier.fillMaxWidth().weight(settings.browserFraction))
        Column(Modifier.fillMaxWidth().weight(1f - settings.browserFraction).background(MaterialTheme.colorScheme.surfaceContainer)) {
            PointerPadArea(
                pad = container.pad,
                mode = settings.pointerMode,
                onModeChange = { mode -> container.settingsRepository.update { it.copy(pointerMode = mode) } },
                onOpenSettings = { showSettings = true },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            DesktopKeyboard(
                keyboard = container.keyboard,
                functionKeys = settings.functionKeys,
                onToggleFunctionKeys = { container.settingsRepository.update { it.copy(functionKeys = !it.functionKeys) } },
                onMenuKey = { container.host.click(MouseButton.SECONDARY) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            pageSize = pageSize,
            automaticWidth = container.host.areaWidth?.let(PageSize::nearestWidth),
            version = version,
            onChange = container.settingsRepository::update,
            onDismiss = { showSettings = false },
        )
    }
}

package dev.rajab.mobiledesk.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.rajab.mobiledesk.R
import dev.rajab.mobiledesk.browser.AdBlocker
import dev.rajab.mobiledesk.display.FrameSize
import dev.rajab.mobiledesk.display.PageSize
import dev.rajab.mobiledesk.settings.DeskSettings
import dev.rajab.mobiledesk.settings.PointerMode
import kotlin.math.roundToInt

/** Every setting, applied as it changes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: DeskSettings,
    pageSize: FrameSize?,
    automaticWidth: Int?,
    version: String,
    adBlocker: AdBlocker.State,
    onOpenAdBlockerDashboard: () -> Unit,
    onChange: ((DeskSettings) -> DeskSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)

                Section(stringResource(R.string.settings_width))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.pageWidth == null,
                        onClick = { onChange { it.copy(pageWidth = null) } },
                        label = {
                            Text(
                                automaticWidth?.let { stringResource(R.string.settings_width_auto_value, it) }
                                    ?: stringResource(R.string.settings_width_auto),
                            )
                        },
                    )
                    for (width in PageSize.WIDTHS) {
                        FilterChip(
                            selected = settings.pageWidth == width,
                            onClick = { onChange { it.copy(pageWidth = width) } },
                            label = { Text(width.toString()) },
                        )
                    }
                }

                Section(stringResource(R.string.settings_scale))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (scale in DeskSettings.SCALES) {
                        FilterChip(
                            selected = settings.scalePercent == scale,
                            onClick = { onChange { it.copy(scalePercent = scale) } },
                            label = { Text("$scale%") },
                        )
                    }
                }
                if (pageSize != null) {
                    Hint(stringResource(R.string.settings_page_size, pageSize.width, pageSize.height))
                }
                Hint(stringResource(R.string.settings_zoom_hint))

                HorizontalDivider()
                Section(stringResource(R.string.settings_pointer_mode))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (mode in PointerMode.entries) {
                        FilterChip(
                            selected = settings.pointerMode == mode,
                            onClick = { onChange { it.copy(pointerMode = mode) } },
                            label = { Text(stringResource(modeLabel(mode))) },
                        )
                    }
                }
                Section(stringResource(R.string.settings_sensitivity, "%.2f".format(settings.sensitivity)))
                Slider(
                    value = settings.sensitivity,
                    onValueChange = { value -> onChange { it.copy(sensitivity = (value * 20).roundToInt() / 20f) } },
                    valueRange = DeskSettings.MIN_SENSITIVITY..DeskSettings.MAX_SENSITIVITY,
                )
                SwitchRow(stringResource(R.string.settings_natural_scroll), settings.naturalScroll) { checked ->
                    onChange { it.copy(naturalScroll = checked) }
                }

                HorizontalDivider()
                Section(stringResource(R.string.settings_browser_height, (settings.browserFraction * 100).roundToInt()))
                Slider(
                    value = settings.browserFraction,
                    onValueChange = { value -> onChange { it.copy(browserFraction = (value * 20).roundToInt() / 20f) } },
                    valueRange = DeskSettings.MIN_BROWSER_FRACTION..DeskSettings.MAX_BROWSER_FRACTION,
                )
                SwitchRow(stringResource(R.string.settings_function_keys), settings.functionKeys) { checked ->
                    onChange { it.copy(functionKeys = checked) }
                }

                HorizontalDivider()
                SwitchRow(stringResource(R.string.settings_ad_blocker), settings.adBlocker) { checked ->
                    onChange { it.copy(adBlocker = checked) }
                }
                val blockerVersion = adBlocker.version.orEmpty()
                Hint(
                    when (adBlocker.status) {
                        AdBlocker.Status.NOT_STARTED -> stringResource(R.string.settings_ad_blocker_waiting)
                        AdBlocker.Status.INSTALLING -> stringResource(R.string.settings_ad_blocker_installing)
                        AdBlocker.Status.FAILED -> stringResource(R.string.settings_ad_blocker_failed)
                        AdBlocker.Status.READY -> if (adBlocker.enabled) {
                            stringResource(R.string.settings_ad_blocker_ready, blockerVersion)
                        } else {
                            stringResource(R.string.settings_ad_blocker_disabled, blockerVersion)
                        }
                    },
                )
                TextButton(
                    onClick = onOpenAdBlockerDashboard,
                    enabled = adBlocker.status == AdBlocker.Status.READY && adBlocker.enabled,
                ) { Text(stringResource(R.string.settings_ad_blocker_dashboard)) }

                HorizontalDivider()
                Hint(stringResource(R.string.settings_about, version))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
                }
            }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

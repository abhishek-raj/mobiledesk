package dev.rajab.mobiledesk.ui

import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import dev.rajab.mobiledesk.browser.Extensions
import dev.rajab.mobiledesk.display.FrameSize
import dev.rajab.mobiledesk.display.PageSize
import dev.rajab.mobiledesk.input.HapticStrength
import dev.rajab.mobiledesk.settings.DeskSettings
import dev.rajab.mobiledesk.settings.PointerMode
import dev.rajab.mobiledesk.settings.PointerSize
import kotlin.math.roundToInt

/** Every setting, applied as it changes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: DeskSettings,
    pageSize: FrameSize?,
    automaticWidth: Int?,
    version: String,
    /** The installed extensions, see [ExtensionsSection]. */
    extensionsSection: @Composable () -> Unit,
    /** Forgets every certificate exception, then calls back with whether that worked. */
    onClearCertificateExceptions: ((Boolean) -> Unit) -> Unit,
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
                Section(stringResource(R.string.settings_pointer_size))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (size in PointerSize.entries) {
                        FilterChip(
                            selected = settings.pointerSize == size,
                            onClick = { onChange { it.copy(pointerSize = size) } },
                            label = {
                                Text(
                                    stringResource(
                                        when (size) {
                                            PointerSize.SMALL -> R.string.settings_pointer_small
                                            PointerSize.NORMAL -> R.string.settings_pointer_normal
                                            PointerSize.LARGE -> R.string.settings_pointer_large
                                            PointerSize.EXTRA_LARGE -> R.string.settings_pointer_extra_large
                                        },
                                    ),
                                )
                            },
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
                SwitchRow(stringResource(R.string.settings_keep_screen_on), settings.keepScreenOn) { checked ->
                    onChange { it.copy(keepScreenOn = checked) }
                }
                SwitchRow(stringResource(R.string.settings_show_link_addresses), settings.showLinkAddresses) { checked ->
                    onChange { it.copy(showLinkAddresses = checked) }
                }
                SwitchRow(stringResource(R.string.settings_block_private_screenshots), settings.blockPrivateScreenshots) { checked ->
                    onChange { it.copy(blockPrivateScreenshots = checked) }
                }
                SwitchRow(stringResource(R.string.settings_vibrate), settings.vibrate) { checked ->
                    onChange { it.copy(vibrate = checked) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (strength in HapticStrength.entries) {
                        FilterChip(
                            selected = settings.vibrateStrength == strength,
                            enabled = settings.vibrate,
                            onClick = { onChange { it.copy(vibrateStrength = strength) } },
                            label = {
                                Text(
                                    stringResource(
                                        when (strength) {
                                            HapticStrength.LIGHT -> R.string.settings_vibrate_light
                                            HapticStrength.NORMAL -> R.string.settings_vibrate_normal
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
                Hint(stringResource(R.string.settings_vibrate_hint))

                HorizontalDivider()
                CertificateExceptions(onClearCertificateExceptions)

                HorizontalDivider()
                extensionsSection()

                HorizontalDivider()
                DefaultBrowser()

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

/**
 * The installed extensions: each with its icon, name and version, a switch, Options and Remove
 * (after asking); then getting more from addons.mozilla.org and checking for updates.
 * [onTabOpened] closes the settings when a tab opens behind them.
 */
@Composable
fun ExtensionsSection(extensions: Extensions, onTabOpened: () -> Unit) {
    val state by extensions.state.collectAsStateWithLifecycle()
    var removing by remember { mutableStateOf<Extensions.Installed?>(null) }

    Section(stringResource(R.string.settings_extensions))
    when (state.bundled) {
        Extensions.BundledStatus.NOT_STARTED -> Hint(stringResource(R.string.settings_extensions_not_started))
        Extensions.BundledStatus.INSTALLING -> Hint(stringResource(R.string.settings_extensions_bundled_installing))
        Extensions.BundledStatus.FAILED -> Hint(stringResource(R.string.settings_extensions_bundled_failed))
        Extensions.BundledStatus.DONE -> if (state.installed.isEmpty()) Hint(stringResource(R.string.settings_extensions_none))
    }
    for (extension in state.installed) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val icon = extension.icon
                if (icon != null) {
                    Image(icon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(28.dp))
                } else {
                    Spacer(Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(extension.name, style = MaterialTheme.typography.bodyLarge)
                    val version = stringResource(R.string.settings_extension_version, extension.version, if (extension.enabled) "" else stringResource(R.string.settings_extension_off))
                    Hint(version.trim())
                }
                Switch(checked = extension.enabled, onCheckedChange = { extensions.setEnabled(extension.id, it) })
            }
            SwitchRow(stringResource(R.string.settings_extension_private), extension.allowedInPrivate) {
                extensions.setAllowedInPrivate(extension.id, it)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (extension.optionsUrl != null) {
                    TextButton(onClick = { if (extensions.openOptions(extension.id)) onTabOpened() }, enabled = extension.enabled) {
                        Text(stringResource(R.string.settings_extension_options))
                    }
                }
                TextButton(onClick = { removing = extension }) { Text(stringResource(R.string.settings_extension_remove)) }
            }
        }
    }
    FlowRowButtons(
        listOf(
            stringResource(R.string.settings_extensions_get) to { if (extensions.openAddonsSite()) onTabOpened() },
            stringResource(R.string.settings_extensions_check) to { extensions.checkForUpdates() },
        ),
        enabled = state.bundled != Extensions.BundledStatus.NOT_STARTED,
    )
    when (val update = state.update) {
        Extensions.UpdateStatus.Checking -> Hint(stringResource(R.string.settings_extensions_checking))
        is Extensions.UpdateStatus.Done -> Hint(
            when {
                update.failed > 0 -> stringResource(R.string.settings_extensions_update_failed)
                update.updated > 0 -> stringResource(R.string.settings_extensions_updated, update.updated)
                else -> stringResource(R.string.settings_extensions_up_to_date)
            },
        )
        null -> Unit
    }
    Hint(stringResource(R.string.settings_extensions_note))

    removing?.let { extension ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.settings_extension_remove_title, extension.name)) },
            text = { Text(stringResource(R.string.settings_extension_remove_message)) },
            confirmButton = {
                TextButton(onClick = {
                    extensions.remove(extension.id)
                    removing = null
                }) { Text(stringResource(R.string.settings_extension_remove)) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.dialog_cancel)) } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowButtons(buttons: List<Pair<String, () -> Unit>>, enabled: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((label, onClick) in buttons) {
            OutlinedButton(onClick = onClick, enabled = enabled) { Text(label) }
        }
    }
}

/** Clears the sites accepted with "Accept the Risk and Continue", and says how that went. */
@Composable
private fun CertificateExceptions(onClear: ((Boolean) -> Unit) -> Unit) {
    var result by remember { mutableStateOf<Boolean?>(null) }
    var clearing by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = {
            clearing = true
            result = null
            onClear { ok ->
                clearing = false
                result = ok
            }
        },
        enabled = !clearing,
    ) { Text(stringResource(R.string.settings_clear_cert_exceptions)) }
    Hint(
        stringResource(
            when (result) {
                true -> R.string.settings_clear_cert_exceptions_done
                false -> R.string.settings_clear_cert_exceptions_failed
                null -> R.string.settings_clear_cert_exceptions_hint
            },
        ),
    )
}

/** Offers to make MobileDesk the default browser, through Android's role request, until it is. */
@Composable
private fun DefaultBrowser() {
    val context = LocalContext.current
    val roles = remember { context.getSystemService(RoleManager::class.java) }
    fun isDefault() = roles?.isRoleHeld(RoleManager.ROLE_BROWSER) == true
    var isDefault by remember { mutableStateOf(isDefault()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = isDefault() }
    if (isDefault) {
        Hint(stringResource(R.string.settings_default_browser_done))
        return
    }
    OutlinedButton(
        onClick = {
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                request.launch(roles.createRequestRoleIntent(RoleManager.ROLE_BROWSER))
            } else {
                runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
            }
        },
    ) { Text(stringResource(R.string.settings_default_browser)) }
    Hint(stringResource(R.string.settings_default_browser_hint))
}

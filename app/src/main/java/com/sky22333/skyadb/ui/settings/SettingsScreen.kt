package com.sky22333.skyadb.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.data.ThemeMode
import com.sky22333.skyadb.discovery.ScanRangeParser
import com.sky22333.skyadb.i18n.AppLanguage
import com.sky22333.skyadb.scrcpy.MirrorQualityPreset
import com.sky22333.skyadb.ui.components.AppGroup
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.components.GlassInputField
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import com.sky22333.skyadb.validation.NetworkInputValidator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
    bottomPadding: Dp = 0.dp,
    onDiagnosticsClick: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onDefaultPortChanged = viewModel::onDefaultPortChanged,
        onConnectionTimeoutChanged = viewModel::onConnectionTimeoutChanged,
        onCommandTimeoutChanged = viewModel::onCommandTimeoutChanged,
        onScanRangesChanged = viewModel::onScanRangesChanged,
        onThemeModeSelected = viewModel::onThemeModeSelected,
        onMirrorQualityPresetSelected = viewModel::onMirrorQualityPresetSelected,
        onLanguageSelected = viewModel::onLanguageSelected,
        onClearRecentDevicesClicked = viewModel::onClearRecentDevicesClicked,
        onDiagnosticsClick = onDiagnosticsClick,
    )
}

@Composable
private fun SettingsContent(
    bottomPadding: Dp = 0.dp,
    uiState: SettingsUiState,
    onDefaultPortChanged: (String) -> Unit,
    onConnectionTimeoutChanged: (String) -> Unit,
    onCommandTimeoutChanged: (String) -> Unit,
    onScanRangesChanged: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onMirrorQualityPresetSelected: (MirrorQualityPreset) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onClearRecentDevicesClicked: () -> Unit,
    onDiagnosticsClick: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val configuration = LocalConfiguration.current
    val backdrop = LocalPageBackdrop.current
    var language by remember(configuration) { mutableStateOf(AppLanguage.current()) }
    var editing by rememberSaveable { mutableStateOf<SettingField?>(null) }

    AppListPage(
        title = stringResource(R.string.settings_title),
        bottomPadding = bottomPadding,
    ) {
        item(key = "connection") {
            AppGroup(title = stringResource(R.string.settings_group_connection)) {
                ConnectionFields.forEach { field ->
                    ArrowPreference(
                        title = stringResource(field.titleRes),
                        startAction = { PreferenceIcon(field.icon) },
                        endActions = {
                            Text(
                                text = field.displayValue(uiState),
                                modifier = Modifier.widthIn(max = 140.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        onClick = { editing = field },
                    )
                }
            }
        }
        item(key = "appearance") {
            AppGroup(title = stringResource(R.string.settings_group_appearance)) {
                GlassDropdownPreference(
                    title = stringResource(R.string.settings_theme_mode_title),
                    items = ThemeMode.entries.map { stringResource(it.labelRes) },
                    selectedIndex = ThemeMode.entries.indexOf(uiState.themeMode),
                    onSelectedIndexChange = { onThemeModeSelected(ThemeMode.entries[it]) },
                    startAction = { PreferenceIcon(AppSymbols.Theme) },
                    backdrop = backdrop,
                )
                GlassDropdownPreference(
                    title = stringResource(R.string.settings_mirror_quality_title),
                    items = MirrorQualityPreset.entries.map { stringResource(it.labelRes) },
                    selectedIndex = MirrorQualityPreset.entries.indexOf(uiState.mirrorQualityPreset),
                    onSelectedIndexChange = { onMirrorQualityPresetSelected(MirrorQualityPreset.entries[it]) },
                    startAction = { PreferenceIcon(AppSymbols.Tune) },
                    backdrop = backdrop,
                )
                GlassDropdownPreference(
                    title = stringResource(R.string.settings_language),
                    items = AppLanguage.entries.map { stringResource(it.labelRes) },
                    selectedIndex = AppLanguage.entries.indexOf(language),
                    onSelectedIndexChange = {
                        language = AppLanguage.entries[it]
                        onLanguageSelected(language)
                    },
                    startAction = { PreferenceIcon(AppSymbols.Translate) },
                    backdrop = backdrop,
                )
            }
        }
        item(key = "more") {
            AppGroup(title = stringResource(R.string.settings_group_more)) {
                ArrowPreference(
                    title = stringResource(R.string.settings_diagnostics_title),
                    startAction = { PreferenceIcon(AppSymbols.Report) },
                    onClick = onDiagnosticsClick,
                )
                ArrowPreference(
                    title = stringResource(R.string.settings_clear_recent_devices_title),
                    startAction = { PreferenceIcon(AppSymbols.Clear) },
                    onClick = onClearRecentDevicesClicked,
                )
                ArrowPreference(
                    title = stringResource(R.string.settings_project_url_title),
                    startAction = { PreferenceIcon(AppSymbols.Forward) },
                    onClick = { uriHandler.openUri(ProjectUrl) },
                )
            }
        }
    }
    val editorDialog = rememberDialogMounted(editing)
    if (editorDialog.mounted) {
        val field = editing ?: editorDialog.last
        if (field != null) {
            SettingEditor(
                show = editing != null,
                field = field,
                initialValue = field.value(uiState),
                onDismiss = { editing = null },
                onDismissFinished = editorDialog::finish,
                onSave = { value ->
                    when (field) {
                        SettingField.Port -> onDefaultPortChanged(value)
                        SettingField.ConnectionTimeout -> onConnectionTimeoutChanged(value)
                        SettingField.CommandTimeout -> onCommandTimeoutChanged(value)
                        SettingField.ScanRanges -> onScanRangesChanged(value)
                    }
                    editing = null
                },
            )
        }
    }
}

/** Connection group rows, listed explicitly so reordering the enum cannot drop fields. */
private val ConnectionFields = listOf(
    SettingField.Port,
    SettingField.ConnectionTimeout,
    SettingField.CommandTimeout,
    SettingField.ScanRanges,
)

private enum class SettingField(val titleRes: Int, val icon: ImageVector) {
    Port(R.string.settings_default_port_title, AppSymbols.Link),
    ConnectionTimeout(R.string.settings_connection_timeout_title, AppSymbols.Timer),
    CommandTimeout(R.string.settings_command_timeout_title, AppSymbols.Timer),
    ScanRanges(R.string.settings_scan_ranges_title, AppSymbols.Search);

    fun value(state: SettingsUiState): String = when (this) {
        Port -> state.defaultPort
        ConnectionTimeout -> state.connectionTimeoutSeconds
        CommandTimeout -> state.commandTimeoutSeconds
        ScanRanges -> state.scanRanges
    }

    @Composable
    fun displayValue(state: SettingsUiState): String = when (this) {
        ConnectionTimeout, CommandTimeout -> "${value(state)} ${stringResource(R.string.unit_seconds)}"
        else -> value(state).replace('\n', ' ')
    }
}

@Composable
private fun SettingEditor(
    show: Boolean,
    field: SettingField,
    initialValue: String,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: (String) -> Unit,
) {
    val context = LocalContext.current
    var draft by rememberSaveable(field) { mutableStateOf(initialValue) }
    val error = when (field) {
        SettingField.Port -> NetworkInputValidator.portError(draft)?.resolve(context)
        SettingField.ConnectionTimeout, SettingField.CommandTimeout -> when {
            draft.isBlank() -> stringResource(R.string.settings_timeout_required)
            draft.toIntOrNull() !in 1..300 -> stringResource(R.string.settings_timeout_range)
            else -> null
        }
        SettingField.ScanRanges -> ScanRangeParser.validationError(draft)?.resolve(context)
    }
    GlassDialog(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(field.titleRes),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassInputField(
                modifier = Modifier.fillMaxWidth(),
                value = draft,
                onValueChange = { value ->
                    draft = when (field) {
                        SettingField.Port -> value.filter(Char::isDigit).take(5)
                        SettingField.ConnectionTimeout, SettingField.CommandTimeout -> value.filter(Char::isDigit).take(3)
                        SettingField.ScanRanges -> value.lineSequence().joinToString("\n") { it.trim().take(32) }
                    }
                },
                label = if (field == SettingField.ScanRanges) {
                    stringResource(R.string.settings_scan_ranges_placeholder)
                } else {
                    stringResource(field.titleRes)
                },
                singleLine = field != SettingField.ScanRanges,
                minLines = 1,
                maxLines = if (field == SettingField.ScanRanges) 4 else 1,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (field == SettingField.ScanRanges) KeyboardType.Text else KeyboardType.Number,
                ),
            )
            if (error != null) {
                Text(error, color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_cancel), style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = { onSave(draft) },
                    enabled = error == null,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm),
                        style = MiuixTheme.textStyles.button,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferenceIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

private const val ProjectUrl = "https://github.com/sky22333/skyadb"

@Preview(name = "设置页", showBackground = true, widthDp = 390)
@Composable
private fun SettingsContentPreview() {
    AdbManagerTheme {
        SettingsContent(
            uiState = SettingsUiState(),
            onDefaultPortChanged = {},
            onConnectionTimeoutChanged = {},
            onCommandTimeoutChanged = {},
            onScanRangesChanged = {},
            onThemeModeSelected = {},
            onMirrorQualityPresetSelected = {},
            onLanguageSelected = {},
            onClearRecentDevicesClicked = {},
            onDiagnosticsClick = {},
        )
    }
}

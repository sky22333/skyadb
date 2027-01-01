package com.sky22333.skyadb.ui.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.adb.AdbSessionKind
import com.sky22333.skyadb.model.ConnectionState
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.model.RebootMode
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppIcons
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppStatusBadge
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.QuickAction
import com.sky22333.skyadb.ui.components.QuickActionSection
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DeviceScreen(
    bottomPadding: Dp = 0.dp,
    onAppsClick: () -> Unit = {},
    onLocalAppsClick: () -> Unit = {},
    onInstallClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    onFilesClick: () -> Unit = {},
    onScreenshotClick: () -> Unit = {},
    onShellClick: () -> Unit = {},
    onRemoteClick: () -> Unit = {},
    onMirrorClick: () -> Unit = {},
    onLogsClick: () -> Unit = {},
    viewModel: DeviceViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var fastbootPanel by rememberSaveable { mutableStateOf<FastbootPanel?>(null) }

    DeviceContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onAppsClick = onAppsClick,
        onLocalAppsClick = onLocalAppsClick,
        onInstallClick = onInstallClick,
        onDownloadClick = onDownloadClick,
        onFilesClick = onFilesClick,
        onScreenshotClick = onScreenshotClick,
        onShellClick = onShellClick,
        onRemoteClick = onRemoteClick,
        onMirrorClick = onMirrorClick,
        onLogsClick = onLogsClick,
        onRefreshClick = viewModel::refreshDeviceInfo,
        onReboot = viewModel::reboot,
        onFastbootAction = { fastbootPanel = it },
    )
    FastbootActions(
        panel = fastbootPanel,
        currentSlot = uiState.fastbootSummary?.values?.get("current-slot"),
        onClosed = { fastbootPanel = null },
        onRefresh = viewModel::refreshDeviceInfo,
    )
}

@Composable
internal fun DeviceContent(
    bottomPadding: Dp = 0.dp,
    uiState: DeviceUiState,
    onAppsClick: () -> Unit,
    onLocalAppsClick: () -> Unit,
    onInstallClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onFilesClick: () -> Unit,
    onScreenshotClick: () -> Unit,
    onShellClick: () -> Unit,
    onRemoteClick: () -> Unit,
    onMirrorClick: () -> Unit,
    onLogsClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onReboot: (RebootMode) -> Unit,
    onFastbootAction: (FastbootPanel) -> Unit = {},
) {
    var showInfo by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.connectionState) {
        if (uiState.connectionState != ConnectionState.Connected) showInfo = false
    }
    val infoLabel = stringResource(R.string.section_system_info)
    val rebootLabel = stringResource(R.string.fastboot_reboot_to)
    val connected = uiState.connectionState == ConnectionState.Connected
    // Menus render in place and need a full-page BoxScope host shared with their anchor button.
    val rebootAnchor = rememberGlassPopupAnchor()
    var rebootExpanded by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
    AppListPage(
        title = stringResource(R.string.device_details_title),
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(
                icon = AppSymbols.Refresh,
                contentDescription = stringResource(R.string.device_refresh_info_desc),
                onClick = onRefreshClick,
                enabled = connected && !uiState.refreshing,
                loading = uiState.refreshing && connected,
            )
        },
    ) {
        item(key = "header") {
            DeviceHeroCard(
                uiState = uiState,
                connected = connected,
                infoLabel = infoLabel,
                rebootLabel = rebootLabel,
                rebootAnchor = rebootAnchor,
                onRebootMenuClick = { rebootExpanded = true },
                onOpenInfo = {
                    showInfo = true
                    onRefreshClick()
                },
                onReboot = onReboot,
            )
        }

        if (uiState.sessionKind == AdbSessionKind.UsbFastboot) {
            item(key = "fb-images") {
                QuickActionSection(
                    title = stringResource(R.string.fb_images),
                    actions = listOf(
                        QuickAction(
                            icon = AppSymbols.Install,
                            title = stringResource(R.string.fb_flash),
                            summary = stringResource(R.string.fb_flash_summary),
                            onClick = { onFastbootAction(FastbootPanel.Flash) },
                        ),
                        QuickAction(
                            icon = AppSymbols.Power,
                            title = stringResource(R.string.fb_boot),
                            summary = stringResource(R.string.fb_boot_summary),
                            onClick = { onFastbootAction(FastbootPanel.Boot) },
                        ),
                        QuickAction(
                            icon = AppSymbols.Folder,
                            title = stringResource(R.string.fb_archive),
                            summary = stringResource(R.string.fb_archive_summary),
                            onClick = { onFastbootAction(FastbootPanel.Archive) },
                        ),
                    ),
                )
            }
            item(key = "fb-device") {
                QuickActionSection(
                    title = stringResource(R.string.fb_device),
                    actions = listOf(
                        QuickAction(
                            icon = AppSymbols.GridView,
                            title = stringResource(R.string.fb_slot),
                            summary = stringResource(R.string.fb_slot_summary),
                            onClick = {
                                onFastbootAction(FastbootPanel.Slot)
                                onRefreshClick()
                            },
                        ),
                        QuickAction(
                            icon = AppIcons.Terminal,
                            title = stringResource(R.string.fastboot_console_title),
                            summary = stringResource(R.string.fb_console_summary),
                            onClick = onShellClick,
                        ),
                    ),
                )
            }
        } else {
            item(key = "quick-apps") {
                QuickActionSection(
                    title = stringResource(R.string.section_group_apps),
                    actions = listOf(
                        QuickAction(
                            icon = AppSymbols.GridView,
                            title = stringResource(R.string.action_apps),
                            summary = stringResource(R.string.device_tile_apps_summary),
                            onClick = onAppsClick,
                        ),
                        QuickAction(
                            icon = AppIcons.DeviceApps,
                            title = stringResource(R.string.nav_local_apps),
                            summary = stringResource(R.string.device_tile_local_apps_summary),
                            onClick = onLocalAppsClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.Install,
                            title = stringResource(R.string.action_install_apk),
                            summary = stringResource(R.string.device_tile_install_summary),
                            onClick = onInstallClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.Download,
                            title = stringResource(R.string.action_download_online),
                            summary = stringResource(R.string.device_tile_download_summary),
                            onClick = onDownloadClick,
                        ),
                    ),
                )
            }
            item(key = "quick-files") {
                QuickActionSection(
                    title = stringResource(R.string.section_group_files_screen),
                    actions = listOf(
                        QuickAction(
                            icon = AppSymbols.Folder,
                            title = stringResource(R.string.action_file_manage),
                            summary = stringResource(R.string.device_tile_files_summary),
                            onClick = onFilesClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.ScreenCapture,
                            title = stringResource(R.string.nav_screenshot),
                            summary = stringResource(R.string.device_tile_screenshot_summary),
                            onClick = onScreenshotClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.ScreenMirroring,
                            title = stringResource(R.string.action_mirror),
                            summary = stringResource(R.string.device_tile_mirror_summary),
                            onClick = onMirrorClick,
                        ),
                        QuickAction(
                            icon = AppIcons.Remote,
                            title = stringResource(R.string.action_remote),
                            summary = stringResource(R.string.device_tile_remote_summary),
                            onClick = onRemoteClick,
                        ),
                    ),
                )
            }
            item(key = "quick-debug") {
                QuickActionSection(
                    title = stringResource(R.string.section_group_debug),
                    actions = listOf(
                        QuickAction(
                            icon = AppIcons.Terminal,
                            title = stringResource(R.string.nav_shell),
                            summary = stringResource(R.string.device_tile_shell_summary),
                            onClick = onShellClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.Notes,
                            title = stringResource(R.string.action_system_log),
                            summary = stringResource(R.string.device_tile_logs_summary),
                            onClick = onLogsClick,
                        ),
                    ),
                )
            }
        }

        if (!showInfo && uiState.refreshStatus is OperationStatus.Failed) {
            item(key = "refresh-error") {
                AppCard(insideMargin = PaddingValues(16.dp)) {
                    OperationStatusView(status = uiState.refreshStatus)
                }
            }
        }
    }
    val rebootEntries = DropdownEntry(
        RebootMode.entries.map { mode ->
            DropdownItem(text = stringResource(mode.label), onClick = { onReboot(mode) })
        },
    )
    GlassIconDropdownMenu(
        show = rebootExpanded,
        onDismissRequest = { rebootExpanded = false },
        anchor = rebootAnchor,
        anchorContent = {
            Icon(
                imageVector = AppSymbols.Power,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        },
        entry = rebootEntries,
        backdrop = LocalPageBackdrop.current,
    )
    }
    DeviceInfoDialog(
        visible = showInfo && connected,
        uiState = uiState,
        onDismiss = { showInfo = false },
    )
}

@Composable
private fun DeviceHeroCard(
    uiState: DeviceUiState,
    connected: Boolean,
    infoLabel: String,
    rebootLabel: String,
    rebootAnchor: GlassPopupAnchor,
    onRebootMenuClick: () -> Unit,
    onOpenInfo: () -> Unit,
    onReboot: (RebootMode) -> Unit,
) {
    val statusTint = if (connected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    AppCard(onClick = if (connected) onOpenInfo else null) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .squircleBackground(
                            color = if (connected) {
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                            } else {
                                MiuixTheme.colorScheme.surfaceContainerHigh
                            },
                            cornerRadius = 14.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppSymbols.Device,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = statusTint,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = uiState.deviceName,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            if (connected) R.string.device_connect_hint else R.string.device_disconnected_hint,
                        ),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
                if (connected) {
                    if (!uiState.rebooting) {
                        GlassIconButton(
                            onClick = onRebootMenuClick,
                            size = 40.dp,
                            backdrop = LocalPageBackdrop.current,
                            modifier = Modifier
                                .glassPopupAnchor(rebootAnchor, cornerRadius = 20.dp)
                                .semantics { contentDescription = rebootLabel },
                        ) {
                            Icon(
                                imageVector = AppSymbols.Power,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    AppStatusBadge(state = uiState.connectionState)
                }
            }
            if (uiState.rebootStatus != OperationStatus.Idle) {
                OperationStatusView(
                    status = uiState.rebootStatus,
                    showProgress = false,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun DeviceInfoDialog(visible: Boolean, uiState: DeviceUiState, onDismiss: () -> Unit) {
    val host = rememberDialogMounted(visible.takeIf { it })
    if (!host.mounted) return
    GlassDialog(
        show = visible,
        onDismissRequest = onDismiss,
        onDismissFinished = host::finish,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.section_system_info),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppDimens.DialogGap),
        ) {
            OperationStatusView(status = uiState.refreshStatus, showProgress = false)
            if (uiState.sessionKind == AdbSessionKind.UsbFastboot) {
                val labels = listOf(
                    R.string.fastboot_product,
                    R.string.fastboot_serial,
                    R.string.fastboot_bootloader_version,
                    R.string.fastboot_slot,
                    R.string.fastboot_mode,
                )
                val unavailable = stringResource(R.string.fastboot_not_provided)
                com.sky22333.skyadb.model.FastbootDeviceSummary.Variables.zip(labels).forEach { (key, label) ->
                    val raw = uiState.fastbootSummary?.values?.get(key)
                    val value = if (key == "is-userspace") {
                        when (raw) {
                            "yes" -> "fastbootd"
                            "no" -> "Bootloader"
                            else -> unavailable
                        }
                    } else {
                        raw ?: unavailable
                    }
                    InfoRow(stringResource(label), value)
                }
            } else {
                val rows = listOf(
                    stringResource(R.string.device_info_brand) to uiState.info.brand,
                    stringResource(R.string.device_info_manufacturer) to uiState.info.manufacturer,
                    stringResource(R.string.device_info_model) to uiState.info.model,
                    stringResource(R.string.device_info_device) to uiState.info.device,
                    stringResource(R.string.device_info_android_version) to uiState.info.androidVersion,
                    "SDK" to uiState.info.sdk,
                    "ABI" to uiState.info.abi,
                    stringResource(R.string.device_info_build) to uiState.info.buildId,
                    stringResource(R.string.device_info_security_patch) to uiState.info.securityPatch,
                    stringResource(R.string.device_info_resolution) to uiState.info.resolution,
                    stringResource(R.string.device_info_battery) to uiState.info.battery,
                )
                rows.forEach { (label, value) -> InfoRow(label, value) }
            }
        }
        Spacer(modifier = Modifier.padding(top = 12.dp))
        GlassDialogButton(
            onClick = onDismiss,
            role = GlassDialogButtonRole.Primary,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_confirm),
                style = MiuixTheme.textStyles.button,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            style = MiuixTheme.textStyles.body2,
        )
    }
}

@Preview(name = "设备详情 - 未连接", showBackground = true, widthDp = 390)
@Composable
private fun DeviceContentDisconnectedPreview() {
    AdbManagerTheme {
        DeviceContent(
            uiState = DeviceUiState(),
            onAppsClick = {},
            onLocalAppsClick = {},
            onInstallClick = {},
            onDownloadClick = {},
            onFilesClick = {},
            onScreenshotClick = {},
            onShellClick = {},
            onRemoteClick = {},
            onMirrorClick = {},
            onLogsClick = {},
            onRefreshClick = {},
            onReboot = {},
        )
    }
}

package com.sky22333.skyadb.ui.apps

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.AppInfo
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppDialog
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppRootOverlay
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.CardSegment
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.EmptyState
import com.sky22333.skyadb.ui.components.FlatTabRow
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TextField
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppsScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: AppsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
        onResult = viewModel::exportPendingApp,
    )

    LaunchedEffect(Unit) {
        withFrameNanos { }
        viewModel.loadApps()
    }

    LaunchedEffect(uiState.pendingExportPackage) {
        uiState.pendingExportPackage?.let { packageName ->
            exportLauncher.launch("$packageName.apk")
        }
    }

    AppsContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onQueryChanged = viewModel::onQueryChanged,
        onFilterChanged = viewModel::onFilterChanged,
        onRefreshClick = { viewModel.loadApps(force = true) },
        loadIcon = viewModel::loadIcon,
        onLaunchClick = viewModel::launchApp,
        onStopClick = viewModel::forceStopApp,
        onSetEnabledClick = viewModel::setAppEnabled,
        onExportClick = viewModel::requestExport,
        onUninstallClick = viewModel::uninstallApp,
        onCancelPendingAction = viewModel::cancelPendingAction,
        onConfirmPendingAction = viewModel::confirmPendingAction,
    )
}

@Composable
internal fun AppsContent(
    bottomPadding: Dp = 0.dp,
    uiState: AppsUiState,
    onBackClick: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onFilterChanged: (AppFilter) -> Unit,
    onRefreshClick: () -> Unit,
    loadIcon: suspend (String) -> Bitmap?,
    onLaunchClick: (String) -> Unit,
    onStopClick: (String) -> Unit,
    onSetEnabledClick: (AppInfo, Boolean) -> Unit,
    onExportClick: (String) -> Unit,
    onUninstallClick: (String) -> Unit,
    onCancelPendingAction: () -> Unit,
    onConfirmPendingAction: () -> Unit,
) {
    val filteredApps = remember(uiState.apps, uiState.filter, uiState.query) { uiState.filteredApps }
    // Filters only make sense once there is a list to search or a read is in flight; a failed
    // or empty read shows a single bare empty state instead of an empty search bar, a zero-count
    // header and a status card stacked on top of each other.
    val showFilters = uiState.loading || uiState.apps.isNotEmpty()
    val showEmpty = !uiState.loading && filteredApps.isEmpty()
    // Keep the last anchor and app mounted so the root-hosted glass menu can animate out after
    // closing; the root host draws it outside the page recording so its glass samples the page.
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var menuAnchor by remember { mutableStateOf<GlassPopupAnchor?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    AppListPage(
        title = stringResource(R.string.apps_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(icon = AppSymbols.Refresh, contentDescription = stringResource(R.string.apps_refresh_list_desc), onClick = onRefreshClick)
        },
    ) {
        if (showFilters) {
            item(key = "filters") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextField(
                        value = uiState.query,
                        onValueChange = onQueryChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.apps_search_label),
                        singleLine = true,
                    )
                    AppFilterRow(
                        selected = uiState.filter,
                        apps = uiState.apps,
                        onFilterChanged = onFilterChanged,
                    )
                    // Page-level status shares the card notice pattern used by Home/Device/Download
                    // instead of floating as bare red text between the filters and the list header.
                    if (uiState.operationStatus != OperationStatus.Idle) {
                        AppCard(insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                            OperationStatusView(status = uiState.operationStatus)
                        }
                    }
                }
            }
        }
        if (filteredApps.isNotEmpty()) {
            item(key = "header") {
                SectionHeader(
                    title = stringResource(R.string.apps_list_title),
                    description = stringResource(R.string.apps_list_desc_format, filteredApps.size),
                )
            }
            filteredApps.forEachIndexed { index, app ->
                item(key = app.packageName, contentType = "app") {
                    CardSegment(
                        isFirst = index == 0,
                        isLast = index == filteredApps.lastIndex,
                    ) {
                        AppItemRow(
                            app = app,
                            iconRevision = uiState.iconRevision,
                            loadIcon = loadIcon,
                            onLaunchClick = onLaunchClick,
                            onStopClick = onStopClick,
                            onSetEnabledClick = onSetEnabledClick,
                            onExportClick = onExportClick,
                            onUninstallClick = onUninstallClick,
                            onMenuClick = { app, anchor ->
                                menuApp = app
                                menuAnchor = anchor
                                menuExpanded = true
                            },
                        )
                    }
                }
            }
        } else if (showEmpty) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.apps_empty_title),
                    message = stringResource(R.string.apps_empty_message),
                )
            }
        }
    }
    AppRootOverlay("apps-action-menu") {
        val activeAnchor = menuAnchor
        val activeApp = menuApp
        if (activeAnchor != null && activeApp != null) {
            GlassIconDropdownMenu(
                show = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                anchor = activeAnchor,
                anchorContent = {
                    Icon(
                        imageVector = AppSymbols.More,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                },
                entry = appActionEntry(
                    app = activeApp,
                    onLaunchClick = onLaunchClick,
                    onStopClick = onStopClick,
                    onSetEnabledClick = onSetEnabledClick,
                    onExportClick = onExportClick,
                    onUninstallClick = onUninstallClick,
                ),
                backdrop = LocalPageBackdrop.current,
            )
        }
    }

    PendingActionDialog(
        pendingAction = uiState.pendingAction,
        onDismiss = onCancelPendingAction,
        onConfirm = onConfirmPendingAction,
    )
}

@Composable
internal fun AppFilterRow(
    selected: AppFilter,
    apps: List<AppInfo>,
    onFilterChanged: (AppFilter) -> Unit,
) {
    val counts = remember(apps) {
        mapOf(
            AppFilter.All to apps.size,
            AppFilter.User to apps.count { !it.isSystem },
            AppFilter.System to apps.count { it.isSystem },
        )
    }

    FlatTabRow(
        tabs = AppFilter.entries.map { "${stringResource(it.labelRes)} ${counts[it] ?: 0}" },
        selectedTabIndex = AppFilter.entries.indexOf(selected),
        onTabSelected = { onFilterChanged(AppFilter.entries[it]) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PendingActionDialog(
    pendingAction: AppPendingAction?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val host = rememberDialogMounted(pendingAction)
    if (!host.mounted) return
    val action = pendingAction ?: host.last ?: return

    val title = stringResource(
        when (action) {
            is AppPendingAction.Uninstall -> R.string.apps_confirm_uninstall_title
            is AppPendingAction.SetEnabled -> {
                if (action.enabled) R.string.apps_confirm_enable_title else R.string.apps_confirm_freeze_title
            }
        },
    )
    val message = when (action) {
        is AppPendingAction.Uninstall ->
            stringResource(R.string.apps_uninstall_message_format, action.packageName)
        is AppPendingAction.SetEnabled -> when {
            action.enabled ->
                stringResource(R.string.apps_enable_message_format, action.packageName)
            action.isSystem -> stringResource(R.string.apps_freeze_system_warning)
            else -> stringResource(R.string.apps_freeze_message_format, action.packageName)
        }
    }
    val confirmLabel = stringResource(
        when (action) {
            is AppPendingAction.Uninstall -> R.string.action_uninstall
            is AppPendingAction.SetEnabled -> if (action.enabled) R.string.action_enable else R.string.action_freeze
        },
    )

    AppDialog(
        show = pendingAction != null,
        title = title,
        summary = message,
        confirmText = confirmLabel,
        onDismissRequest = onDismiss,
        onDismissFinished = host::finish,
        onConfirm = onConfirm,
    )
}

@Composable
private fun AppItemRow(
    app: AppInfo,
    iconRevision: Long,
    loadIcon: suspend (String) -> Bitmap?,
    onLaunchClick: (String) -> Unit,
    onStopClick: (String) -> Unit,
    onSetEnabledClick: (AppInfo, Boolean) -> Unit,
    onExportClick: (String) -> Unit,
    onUninstallClick: (String) -> Unit,
    onMenuClick: (AppInfo, GlassPopupAnchor) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon by produceState<Bitmap?>(null, app.packageName, loadIcon, iconRevision) {
            value = loadIcon(app.packageName)
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .squircleClip(AppDimens.ControlRadius)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = icon
            if (bitmap != null) {
                Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(40.dp))
            } else {
                Icon(
                    imageVector = AppSymbols.GridView,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = app.label,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(app.statusLabelRes),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        AppActionMenu(onMenuClick = { anchor -> onMenuClick(app, anchor) })
    }
}

@Composable
internal fun AppActionMenu(
    onMenuClick: (GlassPopupAnchor) -> Unit,
) {
    val anchor = rememberGlassPopupAnchor()
    // In-flow content button: no backdrop sampling and no floating shadow, only the official
    // opaque fallback fill and bloom rim (the shadow reads as a grey halo on light cards).
    GlassIconButton(
        onClick = { onMenuClick(anchor) },
        size = 40.dp,
        shadow = null,
        modifier = Modifier.glassPopupAnchor(anchor, cornerRadius = 20.dp),
    ) {
        Icon(
            imageVector = AppSymbols.More,
            contentDescription = stringResource(R.string.apps_action_menu_desc),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun appActionEntry(
    app: AppInfo,
    onLaunchClick: (String) -> Unit,
    onStopClick: (String) -> Unit,
    onSetEnabledClick: (AppInfo, Boolean) -> Unit,
    onExportClick: (String) -> Unit,
    onUninstallClick: (String) -> Unit,
): DropdownEntry = DropdownEntry(
    listOf(
        DropdownItem(text = stringResource(R.string.action_launch), enabled = app.enabled, onClick = { onLaunchClick(app.packageName) }),
        DropdownItem(text = stringResource(R.string.action_stop), enabled = app.enabled, onClick = { onStopClick(app.packageName) }),
        DropdownItem(text = stringResource(if (app.enabled) R.string.action_freeze else R.string.action_enable), onClick = { onSetEnabledClick(app, !app.enabled) }),
        DropdownItem(text = stringResource(R.string.action_export), onClick = { onExportClick(app.packageName) }),
        DropdownItem(text = stringResource(R.string.action_uninstall), onClick = { onUninstallClick(app.packageName) }),
    ),
)

private val AppInfo.statusLabelRes: Int
    get() = when {
        !enabled && isSystem -> R.string.app_status_system_frozen
        !enabled -> R.string.app_status_frozen
        isSystem -> R.string.app_status_system
        else -> R.string.app_status_user
    }

@Preview(name = "应用管理 - 列表", showBackground = true, widthDp = 390)
@Composable
private fun AppsContentPreview() {
    AdbManagerTheme {
        AppsContent(
            uiState = AppsUiState(
                apps = listOf(
                    AppInfo("com.android.tv.settings", "settings", true),
                    AppInfo("com.example.player", "player", false),
                ),
                operationStatus = OperationStatus.Success("已读取 2 个应用"),
            ),
            onBackClick = {},
            onQueryChanged = {},
            onFilterChanged = {},
            onRefreshClick = {},
            loadIcon = { null },
            onLaunchClick = {},
            onStopClick = {},
            onSetEnabledClick = { _, _ -> },
            onExportClick = {},
            onUninstallClick = {},
            onCancelPendingAction = {},
            onConfirmPendingAction = {},
        )
    }
}

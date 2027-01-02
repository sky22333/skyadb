package com.sky22333.skyadb.ui.localapps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.localapps.LocalInstalledApp
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.CardSegment
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.EmptyState
import com.sky22333.skyadb.ui.components.InlineTextAction
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.PackageAppIcon
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TextField
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LocalAppsScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: LocalAppsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadApps() }

    LocalAppsContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onQueryChanged = viewModel::onQueryChanged,
        onRefreshClick = { viewModel.loadApps(force = true) },
        onInstallClick = viewModel::installToDevice,
    )
}

@Composable
private fun LocalAppsContent(
    bottomPadding: Dp = 0.dp,
    uiState: LocalAppsUiState,
    onBackClick: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onRefreshClick: () -> Unit,
    onInstallClick: (LocalInstalledApp) -> Unit,
) {
    val filteredApps = remember(uiState.apps, uiState.query) { uiState.filteredApps }
    // Same rule as the device apps list: only show the search/status area when there is a list
    // to filter or a read in flight, and otherwise show one bare empty state.
    val showFilters = uiState.loading || uiState.apps.isNotEmpty()
    val showEmpty = !uiState.loading && filteredApps.isEmpty()
    AppListPage(
        title = stringResource(R.string.local_apps_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(icon = AppSymbols.Refresh, contentDescription = stringResource(R.string.local_apps_refresh_desc), onClick = onRefreshClick, enabled = !uiState.loading)
        },
    ) {
        if (showFilters) {
            item(key = "search") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextField(
                        value = uiState.query,
                        onValueChange = onQueryChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.local_apps_search_label),
                        singleLine = true,
                    )
                    // Match Home/Apps/Shell: page-level status lives in a card notice inset to the
                    // same 16dp rhythm as the list header instead of bare text at the page edge.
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
                    title = stringResource(R.string.local_apps_user_apps_title),
                    description = stringResource(R.string.local_apps_list_desc_format, filteredApps.size),
                )
            }
            filteredApps.forEachIndexed { index, app ->
                item(key = app.packageName, contentType = "local-app") {
                    CardSegment(
                        isFirst = index == 0,
                        isLast = index == filteredApps.lastIndex,
                    ) {
                        LocalAppRow(
                            app = app,
                            installing = uiState.operationStatus is OperationStatus.Running,
                            onInstallClick = onInstallClick,
                        )
                    }
                }
            }
        } else if (showEmpty) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.local_apps_empty_title),
                    message = stringResource(R.string.local_apps_empty_message),
                )
            }
        }
    }
}

@Composable
internal fun LocalAppRow(
    app: LocalInstalledApp,
    installing: Boolean,
    onInstallClick: (LocalInstalledApp) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PackageAppIcon(packageName = app.packageName, modifier = Modifier.size(40.dp))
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
            Text(
                text = if (app.versionName.isBlank()) {
                    formatSize(app.apkSizeBytes)
                } else {
                    "${app.versionName} · ${formatSize(app.apkSizeBytes)}"
                },
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (app.installable) {
            InlineTextAction(
                text = stringResource(R.string.nav_install),
                onClick = { onInstallClick(app) },
                enabled = !installing,
            )
        } else {
            Text(
                text = stringResource(R.string.local_apps_install_unsupported),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return appString(R.string.local_apps_unknown_size)
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        "${bytes / 1024} KB"
    }
}

@Preview(name = "本机应用", showBackground = true, widthDp = 390)
@Composable
private fun LocalAppsContentPreview() {
    AdbManagerTheme {
        LocalAppsContent(
            uiState = LocalAppsUiState(
                apps = listOf(
                    LocalInstalledApp(
                        packageName = "com.example.player",
                        label = "视频播放器",
                        sourcePath = "/data/app/player/base.apk",
                        versionName = "1.2.0",
                        isSingleApk = true,
                        apkSizeBytes = 18_500_000,
                    ),
                ),
            ),
            onBackClick = {},
            onQueryChanged = {},
            onRefreshClick = {},
            onInstallClick = {},
        )
    }
}

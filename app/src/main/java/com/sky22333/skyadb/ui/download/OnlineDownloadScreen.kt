package com.sky22333.skyadb.ui.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.download.DownloadState
import com.sky22333.skyadb.download.DownloadTask
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.GlassActionButtonDefaults
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.FlatTabRow
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TextField
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun OnlineDownloadScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: OnlineDownloadViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    OnlineDownloadContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onModeChanged = viewModel::onModeChanged,
        onUrlChanged = viewModel::onUrlChanged,
        onTargetPathChanged = viewModel::onTargetPathChanged,
        onStartClick = viewModel::onStartClick,
        onCancelClick = viewModel::onCancelClick,
    )
}

@Composable
internal fun OnlineDownloadContent(
    bottomPadding: Dp = 0.dp,
    uiState: OnlineDownloadUiState,
    onBackClick: () -> Unit,
    onModeChanged: (OnlineDownloadMode) -> Unit,
    onUrlChanged: (String) -> Unit,
    onTargetPathChanged: (String) -> Unit,
    onStartClick: () -> Unit,
    onCancelClick: () -> Unit,
) {
    AppListPage(
        title = stringResource(R.string.online_download_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
    ) {
        item(key = "form") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = stringResource(R.string.online_download_source_title))
                    AppCard(insideMargin = PaddingValues(AppDimens.CardInsidePadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.FieldGap)) {
                            FlatTabRow(
                                tabs = OnlineDownloadMode.entries.map { stringResource(it.labelRes) },
                                selectedTabIndex = OnlineDownloadMode.entries.indexOf(uiState.mode),
                                onTabSelected = { onModeChanged(OnlineDownloadMode.entries[it]) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextField(
                                value = uiState.url,
                                onValueChange = onUrlChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = stringResource(R.string.online_download_url_label),
                                singleLine = true,
                            )
                            uiState.urlError?.let {
                                Text(it, color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1)
                            }
                            if (uiState.mode == OnlineDownloadMode.PushFile) {
                                TextField(
                                    value = uiState.targetPath,
                                    onValueChange = onTargetPathChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = stringResource(R.string.online_download_target_path_label),
                                    singleLine = true,
                                )
                                if (uiState.targetPath.isBlank() && uiState.targetPathError == null) {
                                    Text(
                                        text = "/sdcard/Download/",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                uiState.targetPathError?.let {
                                    Text(it, color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1)
                                }
                            }
                            OperationStatusView(status = uiState.operationStatus)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.FieldGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassActionButton(
                        onClick = onStartClick,
                        enabled = uiState.actionEnabled,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = AppSymbols.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_start), maxLines = 1)
                    }
                    GlassActionButton(
                        onClick = onCancelClick,
                        enabled = uiState.operationStatus is OperationStatus.Running,
                        colors = GlassActionButtonDefaults.tonalColors(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = AppSymbols.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_cancel), maxLines = 1)
                    }
                }
            }
        }
        item(key = "task") {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = stringResource(R.string.online_download_task_status_title))
                AppCard(insideMargin = PaddingValues(16.dp)) { DownloadTaskContent(task = uiState.task) }
            }
        }
    }
}

@Composable
private fun DownloadTaskContent(task: DownloadTask?) {
    if (task == null) {
        Text(
            text = stringResource(R.string.online_download_no_task),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = task.fileName,
            style = MiuixTheme.textStyles.headline1,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            maxLines = 2,
        )
        Text(
            text = task.message,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
        LinearProgressIndicator(
            progress = task.progress.coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(
                R.string.online_download_status_format,
                stringResource(task.state.labelRes),
            ),
            color = if (task.state == DownloadState.Failed) {
                MiuixTheme.colorScheme.error
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
            style = MiuixTheme.textStyles.footnote1,
        )
        if (task.targetPath.isNotBlank()) {
            Text(
                text = stringResource(R.string.online_download_target_format, task.targetPath),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}

@Preview(name = "在线下载", showBackground = true, widthDp = 390)
@Composable
private fun OnlineDownloadPushPreview() {
    AdbManagerTheme {
        OnlineDownloadContent(
            uiState = OnlineDownloadUiState(
                mode = OnlineDownloadMode.PushFile,
                url = "https://example.com/config.json",
                targetPath = "/sdcard/Download/",
                actionEnabled = true,
                task = DownloadTask(
                    url = "https://example.com/config.json",
                    fileName = "config.json",
                    targetPath = "/sdcard/Download/config.json",
                    progress = 0.56f,
                    state = DownloadState.Downloading,
                    message = "已下载 56%",
                ),
            ),
            onBackClick = {},
            onModeChanged = {},
            onUrlChanged = {},
            onTargetPathChanged = {},
            onStartClick = {},
            onCancelClick = {},
        )
    }
}

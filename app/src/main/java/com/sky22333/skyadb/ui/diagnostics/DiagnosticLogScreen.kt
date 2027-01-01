package com.sky22333.skyadb.ui.diagnostics

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.diagnostics.DiagnosticFormatter
import com.sky22333.skyadb.diagnostics.DiagnosticLog
import com.sky22333.skyadb.diagnostics.DiagnosticModule
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.CardSegment
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.EmptyState
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DiagnosticLogScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: DiagnosticLogViewModel = viewModel(),
) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipLabel = stringResource(R.string.diagnostics_clip_label)
    val copiedToast = stringResource(R.string.diagnostics_copied_toast)

    DiagnosticLogContent(
        bottomPadding = bottomPadding,
        logs = logs,
        onBackClick = onBackClick,
        onClearClick = viewModel::clear,
        onCopyClick = {
            coroutineScope.launch {
                val text = withContext(Dispatchers.Default) { viewModel.copyText(logs) }
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, text)))
                Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun DiagnosticLogContent(
    bottomPadding: Dp = 0.dp,
    logs: List<DiagnosticLog>,
    onBackClick: () -> Unit,
    onClearClick: () -> Unit,
    onCopyClick: () -> Unit,
) {
    AppListPage(
        title = stringResource(R.string.settings_diagnostics_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(
                icon = AppSymbols.Copy,
                contentDescription = stringResource(R.string.syslog_copy_desc),
                onClick = onCopyClick,
                enabled = logs.isNotEmpty(),
            )
            TopBarAction(
                icon = AppSymbols.Clear,
                contentDescription = stringResource(R.string.syslog_clear_desc),
                onClick = onClearClick,
                enabled = logs.isNotEmpty(),
            )
        },
    ) {
        item(key = "header") {
            SectionHeader(
                title = stringResource(R.string.diagnostics_recent_errors_title),
                description = stringResource(R.string.diagnostics_count_format, logs.size),
            )
        }
        if (logs.isEmpty()) {
            item(key = "empty") {
                AppCard {
                    EmptyState(
                        title = stringResource(R.string.diagnostics_empty_title),
                        message = stringResource(R.string.diagnostics_empty_message),
                    )
                }
            }
        } else {
            logs.forEachIndexed { index, log ->
                item(key = log.id, contentType = "diagnostic-log") {
                    CardSegment(
                        isFirst = index == 0,
                        isLast = index == logs.lastIndex,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        DiagnosticLogRow(log)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticLogRow(log: DiagnosticLog) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "${stringResource(log.module.labelRes)} · ${log.operation}",
            style = MiuixTheme.textStyles.headline1,
            fontWeight = FontWeight.Medium,
        )
        log.target?.let {
            Text(
                text = it,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
            )
        }
        Text(
            text = log.message,
            color = MiuixTheme.colorScheme.error,
            style = MiuixTheme.textStyles.body2,
        )
        Text(
            text = log.suggestion,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
        )
        log.errorMessage?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
            )
        }
        Text(
            text = DiagnosticFormatter.formatTime(log.timeMillis),
            color = MiuixTheme.colorScheme.outline,
            style = MiuixTheme.textStyles.footnote2,
        )
    }
}

@Preview(name = "诊断日志", showBackground = true, widthDp = 390)
@Composable
private fun DiagnosticLogContentPreview() {
    AdbManagerTheme {
        DiagnosticLogContent(
            logs = listOf(
                DiagnosticLog(
                    id = 1,
                    timeMillis = System.currentTimeMillis(),
                    module = DiagnosticModule.WifiAdb,
                    operation = "连接设备",
                    target = "192.168.1.20:5555",
                    message = "无法连接到设备",
                    suggestion = "请确认设备与本机处于同一网络，并在目标设备上允许调试授权。",
                ),
            ),
            onBackClick = {},
            onClearClick = {},
            onCopyClick = {},
        )
    }
}

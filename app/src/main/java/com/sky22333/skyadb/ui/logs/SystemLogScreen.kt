package com.sky22333.skyadb.ui.logs

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.CardSegment
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.EmptyState
import com.sky22333.skyadb.ui.components.FlatTabRow
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TextField
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SystemLogScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: SystemLogViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipLabel = stringResource(R.string.syslog_clip_label)
    val copiedToast = stringResource(R.string.syslog_copied_toast)

    SystemLogContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onRefreshClick = viewModel::loadLogs,
        onClearClick = viewModel::clearLogs,
        onCopyClick = {
            coroutineScope.launch {
                val text = withContext(Dispatchers.Default) { buildLogCopyText(uiState) }
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, text)))
                Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
            }
        },
        onQueryChanged = viewModel::onQueryChanged,
        onLevelSelected = viewModel::onLevelSelected,
        onLineLimitSelected = viewModel::onLineLimitSelected,
    )
}

@Composable
internal fun SystemLogContent(
    bottomPadding: Dp = 0.dp,
    uiState: SystemLogUiState,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onClearClick: () -> Unit,
    onCopyClick: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onLevelSelected: (String) -> Unit,
    onLineLimitSelected: (Int) -> Unit,
) {
    val filteredLogs = remember(uiState.logs, uiState.level, uiState.query) { uiState.filteredLogs }
    val visibleLogs = remember(filteredLogs) { filteredLogs.takeLast(MaxDisplayLogs) }
    // Keys follow line content (hash + occurrence) instead of list index: appending new log lines
    // shifts indexes and previously made every visible row a new key, losing expansion state and
    // forcing LazyColumn to rebuild all rows.
    val visibleKeys = remember(visibleLogs) {
        val seen = HashMap<Int, Int>()
        visibleLogs.map { line ->
            val hash = line.hashCode()
            "${hash}-${seen.merge(hash, 1, Int::plus) ?: 1}"
        }
    }
    AppListPage(
        title = stringResource(R.string.syslog_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(
                icon = AppSymbols.Copy,
                contentDescription = stringResource(R.string.syslog_copy_desc),
                onClick = onCopyClick,
                enabled = filteredLogs.isNotEmpty(),
            )
            TopBarAction(
                icon = AppSymbols.Clear,
                contentDescription = stringResource(R.string.syslog_clear_desc),
                onClick = onClearClick,
                enabled = uiState.logs.isNotEmpty(),
            )
            TopBarAction(icon = AppSymbols.Refresh, contentDescription = stringResource(R.string.syslog_refresh_desc), onClick = onRefreshClick, enabled = !uiState.loading)
        },
    ) {
        item(key = "filters") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextField(
                    value = uiState.query,
                    onValueChange = onQueryChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.syslog_keyword_label),
                    singleLine = true,
                )
                FlatTabRow(
                    tabs = LogLineLimits.map(Int::toString),
                    selectedTabIndex = LogLineLimits.indexOf(uiState.lineLimit),
                    onTabSelected = { onLineLimitSelected(LogLineLimits[it]) },
                    modifier = Modifier.fillMaxWidth(),
                )
                FlatTabRow(
                    tabs = LogLevels.map { if (it == LogLevelAll) stringResource(R.string.logs_level_all) else it },
                    selectedTabIndex = LogLevels.indexOf(uiState.level),
                    onTabSelected = { onLevelSelected(LogLevels[it]) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OperationStatusView(status = uiState.status, showProgress = uiState.loading)
            }
        }
        if (filteredLogs.isNotEmpty()) {
            item(key = "content-header") {
                SectionHeader(
                    title = stringResource(R.string.syslog_content_title),
                    trailing = {
                        Text(
                            text = stringResource(R.string.syslog_content_desc_format, filteredLogs.size, uiState.logs.size),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.footnote2,
                        )
                    },
                )
            }
            visibleLogs.forEachIndexed { index, line ->
                item(key = visibleKeys[index], contentType = "log-line") {
                    CardSegment(
                        isFirst = index == 0,
                        isLast = index == visibleLogs.lastIndex,
                    ) {
                        LogLine(line = line)
                    }
                }
            }
        } else {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.syslog_empty_title),
                    message = stringResource(
                        if (uiState.logs.isEmpty()) R.string.syslog_empty_message else R.string.syslog_no_match,
                    ),
                )
            }
        }
    }
}

@Composable
private fun LogLine(line: String) {
    var expanded by remember(line) { mutableStateOf(false) }
    var canExpand by remember(line) { mutableStateOf(false) }
    val context = LocalContext.current
    val copyLabel = stringResource(R.string.syslog_copy_desc)
    val copied = stringResource(R.string.syslog_copied_toast)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClickLabel = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                onLongClickLabel = copyLabel,
                onClick = { expanded = !expanded },
                onLongClick = {
                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText(copyLabel, line))
                    Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = line,
            modifier = Modifier.weight(1f),
            color = MiuixTheme.colorScheme.onSurface,
            style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) canExpand = it.hasVisualOverflow },
        )
        if (canExpand || expanded) {
            Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppSymbols.ChevronBackward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp).rotate(if (expanded) 90f else 270f),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

private fun buildLogCopyText(uiState: SystemLogUiState): String {
    return uiState.filteredLogs
        .takeLast(MaxDisplayLogs)
        .joinToString(separator = "\n")
}

private const val MaxDisplayLogs = 1000

@Preview(name = "系统日志", showBackground = true, widthDp = 390)
@Composable
private fun SystemLogContentPreview() {
    AdbManagerTheme {
        SystemLogContent(
            uiState = SystemLogUiState(
                logs = listOf(
                    "05-29 17:32:08.000 1234 1234 I ActivityTaskManager: Displayed com.example/.MainActivity",
                    "05-29 17:32:09.000 1234 1234 W PackageManager: Slow operation",
                ),
            ),
            onBackClick = {},
            onRefreshClick = {},
            onClearClick = {},
            onCopyClick = {},
            onQueryChanged = {},
            onLevelSelected = {},
            onLineLimitSelected = {},
        )
    }
}

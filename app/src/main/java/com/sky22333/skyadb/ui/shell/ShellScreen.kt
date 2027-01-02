package com.sky22333.skyadb.ui.shell

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.TextField
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun ShellScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: ShellViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipLabel = stringResource(R.string.shell_output_title)
    val copied = stringResource(R.string.command_result_copied)
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    ShellContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onCommandChanged = viewModel::onCommandChanged,
        onExecuteClick = {
            focus.clearFocus()
            keyboard?.hide()
            viewModel.onExecuteClick()
        },
        onHistoryCommandClick = viewModel::onHistoryCommandClick,
        onRefreshSummary = viewModel::refreshSummary,
        onReboot = {
            focus.clearFocus()
            keyboard?.hide()
            viewModel.onQuickCommand(it)
        },
        onCopy = { text ->
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, text)))
                Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun ShellContent(
    bottomPadding: Dp = 0.dp,
    uiState: ShellUiState,
    onBackClick: () -> Unit,
    onCommandChanged: (String) -> Unit,
    onExecuteClick: () -> Unit,
    onHistoryCommandClick: (String) -> Unit,
    onRefreshSummary: () -> Unit = {},
    onReboot: (String) -> Unit = {},
    onCopy: (String) -> Unit = {},
) {
    AppListPage(
        title = stringResource(if (uiState.fastboot) R.string.fastboot_console_title else R.string.shell_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
    ) {
        if (uiState.fastboot) {
            item(key = "fastboot-controls") {
                FastbootControls(uiState, onRefreshSummary, onReboot, onCopy)
            }
        }
        item(key = "command") {
            ShellCommandSection(
                uiState = uiState,
                onCommandChanged = onCommandChanged,
                onExecuteClick = onExecuteClick,
            )
        }
        item(key = "output") {
            ShellOutputSection(output = uiState.output, onCopy = { onCopy(uiState.output) })
        }
        item(key = "history") {
            ShellHistorySection(history = uiState.history, onHistoryCommandClick = onHistoryCommandClick)
        }
    }
}

@Composable
private fun ShellCommandSection(
    uiState: ShellUiState,
    onCommandChanged: (String) -> Unit,
    onExecuteClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(R.string.shell_command_input_title))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextField(
                value = uiState.command,
                enabled = uiState.operationStatus !is OperationStatus.Running && !uiState.summaryLoading,
                onValueChange = onCommandChanged,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(
                    if (uiState.fastboot) R.string.fastboot_console_title else R.string.shell_command_label,
                ),
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            )
            val hint = if (uiState.command.isBlank()) {
                stringResource(
                    if (uiState.fastboot) R.string.fastboot_command_placeholder else R.string.shell_command_placeholder,
                )
            } else {
                stringResource(
                    if (uiState.fastboot) R.string.fastboot_command_input_hint else R.string.adb_command_input_hint,
                )
            }
            Text(
                text = hint,
                // Align the hint with the text inside the glass field (12dp page padding + 16dp
                // card inset) instead of the page edge.
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            if (uiState.operationStatus != OperationStatus.Idle) {
                AppCard(insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    OperationStatusView(status = uiState.operationStatus)
                }
            }
            GlassActionButton(
                onClick = onExecuteClick,
                enabled = uiState.executeEnabled && !uiState.summaryLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(imageVector = AppSymbols.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_execute))
            }
        }
    }
}

@Composable
private fun ShellOutputSection(output: String, onCopy: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = stringResource(R.string.shell_output_title),
            trailing = {
                TopBarAction(
                    icon = AppSymbols.Copy,
                    contentDescription = stringResource(R.string.command_copy_result),
                    onClick = onCopy,
                    enabled = output.isNotBlank(),
                )
            },
        )
        AppCard(insideMargin = PaddingValues(16.dp)) {
            if (output.isBlank()) {
                Text(
                    text = stringResource(R.string.shell_no_output),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 320.dp)
                        .verticalScroll(rememberScrollState(), overscrollEffect = null)
                        .horizontalScroll(rememberScrollState(), overscrollEffect = null),
                ) {
                    Text(
                        text = output,
                        fontFamily = FontFamily.Monospace,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShellHistorySection(
    history: List<String>,
    onHistoryCommandClick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(R.string.shell_history_title))
        AppCard(insideMargin = PaddingValues(16.dp)) {
            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.shell_no_history),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    overscrollEffect = null,
                ) {
                    items(history, key = { it }) { command ->
                        Card(
                            onClick = { onHistoryCommandClick(command) },
                            cornerRadius = AppDimens.ControlRadius,
                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
                            showIndication = true,
                            pressFeedbackType = PressFeedbackType.Sink,
                        ) {
                            Text(
                                text = command,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MiuixTheme.textStyles.footnote1,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Shell - 输出态", showBackground = true, widthDp = 390)
@Composable
private fun ShellContentOutputPreview() {
    AdbManagerTheme {
        ShellContent(
            uiState = ShellUiState(
                command = "getprop ro.product.model",
                output = "Android TV",
                history = listOf("getprop ro.product.model", "wm size"),
                operationStatus = OperationStatus.Success("命令执行完成，退出码 0"),
                executeEnabled = true,
            ),
            onBackClick = {},
            onCommandChanged = {},
            onExecuteClick = {},
            onHistoryCommandClick = {},
        )
    }
}

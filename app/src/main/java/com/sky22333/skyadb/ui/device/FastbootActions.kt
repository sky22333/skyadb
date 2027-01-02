package com.sky22333.skyadb.ui.device

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.ui.components.GlassOverlayDialog
import com.sky22333.skyadb.R
import com.sky22333.skyadb.ui.components.AppDialog
import com.sky22333.skyadb.ui.components.OperationProgressIndicator
import com.sky22333.skyadb.ui.components.GlassInputField
import com.sky22333.skyadb.ui.components.InlineTextAction
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FastbootActions(
    panel: FastbootPanel?,
    currentSlot: String?,
    onClosed: () -> Unit,
    onRefresh: () -> Unit,
    model: FastbootActionsViewModel = viewModel(),
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { model.select(it) }
    var exportEntry by remember { mutableStateOf<ArchiveEntry?>(null) }
    var actionEntry by remember { mutableStateOf<ArchiveEntry?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        exportEntry?.let { model.exportEntry(it, uri) }
        exportEntry = null
    }
    LaunchedEffect(panel) { if (panel != null && state.panel == null) model.open(panel) }
    LaunchedEffect(state.completed, state.panel) {
        if (state.completed && state.panel == FastbootPanel.Slot) onRefresh()
    }
    val active = state.panel ?: return
    val context = LocalContext.current
    val title = stringResource(
        when (active) {
            FastbootPanel.Flash -> R.string.fb_flash
            FastbootPanel.Boot -> R.string.fb_boot
            FastbootPanel.Archive -> R.string.fb_archive
            FastbootPanel.Slot -> R.string.fb_slot
        },
    )
    fun close() {
        if (!state.busy) {
            model.close()
            onClosed()
        }
    }
    val target = fastbootPartitionTarget(state.partition, state.slot)
    val invalidPartition = target == null
    val contentMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).coerceIn(160f, 540f).dp
    GlassOverlayDialog(show = true, onDismissRequest = ::close, title = title) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = contentMaxHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (active) {
                FastbootPanel.Flash, FastbootPanel.Boot -> {
                    Text(
                        text = state.name.ifEmpty { stringResource(R.string.fb_file_empty) },
                        style = MiuixTheme.textStyles.body2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.size >= 0) {
                        Text(
                            text = Formatter.formatFileSize(context, state.size),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    GlassDialogButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.fb_choose_image), style = MiuixTheme.textStyles.button)
                    }
                    if (active == FastbootPanel.Flash) {
                        GlassInputField(
                            value = state.partition,
                            onValueChange = model::partition,
                            label = stringResource(R.string.fb_partition),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.busy,
                        )
                        val options = listOf(stringResource(R.string.fb_slot_default), "A", "B")
                        GlassDropdownPreference(
                            items = options,
                            selectedIndex = listOf("", "a", "b").indexOf(state.slot).coerceAtLeast(0),
                            title = stringResource(R.string.fb_select_slot),
                            enabled = !state.busy,
                            backdrop = LocalPageBackdrop.current,
                            onSelectedIndexChange = { model.slot(listOf("", "a", "b")[it]) },
                        )
                        if (state.partition.isNotEmpty() && invalidPartition) {
                            Text(
                                text = stringResource(R.string.fb_invalid_partition),
                                color = MiuixTheme.colorScheme.error,
                                style = MiuixTheme.textStyles.footnote1,
                            )
                        }
                    }
                }
                FastbootPanel.Archive -> {
                    Text(
                        text = state.name.ifEmpty { stringResource(R.string.fb_file_empty) },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    GlassDialogButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.fb_choose_zip), style = MiuixTheme.textStyles.button)
                    }
                    if (state.name.isNotEmpty() && state.entries.isEmpty() && !state.busy && !state.failed) {
                        Text(stringResource(R.string.fb_archive_empty), style = MiuixTheme.textStyles.footnote1)
                    }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                        items(state.entries) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, style = MiuixTheme.textStyles.body2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (entry.size >= 0) {
                                        Text(
                                            text = Formatter.formatFileSize(context, entry.size),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                                val choices = DropdownEntry(
                                    listOf(
                                        DropdownItem(text = stringResource(R.string.fb_flash), onClick = { model.selectEntry(entry, FastbootPanel.Flash) }),
                                        DropdownItem(text = stringResource(R.string.fb_boot), onClick = { model.selectEntry(entry, FastbootPanel.Boot) }),
                                        DropdownItem(
                                            text = stringResource(R.string.fb_export),
                                            onClick = {
                                                exportEntry = entry
                                                exporter.launch(
                                                    com.sky22333.skyadb.validation.FileNamePolicy.sanitize(entry.name.substringAfterLast('/')),
                                                )
                                            },
                                        ),
                                    ),
                                )
                                InlineTextAction(
                                    text = stringResource(R.string.fb_open),
                                    onClick = { actionEntry = entry },
                                    enabled = !state.busy,
                                )
                            }
                        }
                    }
                }
                FastbootPanel.Slot -> {
                    Text(stringResource(R.string.fb_current_slot, currentSlot?.uppercase() ?: "—"))
                    GlassDropdownPreference(
                        items = listOf("A", "B"),
                        selectedIndex = when (state.slot) {
                            "a" -> 0
                            "b" -> 1
                            else -> -1
                        },
                        title = stringResource(R.string.fb_select_slot),
                        showValue = state.slot.isNotEmpty(),
                        enabled = !state.busy,
                        backdrop = LocalPageBackdrop.current,
                        onSelectedIndexChange = { model.slot(listOf("a", "b")[it]) },
                    )
                }
            }
            if (state.busy) {
                OperationProgressIndicator(state.progress)
                val progress = state.progress
                val detail = if (progress == null) {
                    stringResource(R.string.fb_preparing)
                } else {
                    stringResource(
                        R.string.fb_progress,
                        (progress * 100).toInt(),
                        Formatter.formatFileSize(context, state.bytesPerSecond),
                    )
                }
                Text(detail, style = MiuixTheme.textStyles.footnote1)
            }
            if (state.status.isNotBlank()) {
                Text(
                    text = state.status,
                    modifier = Modifier.heightIn(max = 120.dp).verticalScroll(rememberScrollState()),
                    color = if (state.failed) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassDialogButton(
                    onClick = { if (state.busy) model.cancel() else close() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(if (state.busy) R.string.action_cancel else R.string.fb_done),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                if (active != FastbootPanel.Archive) {
                    GlassDialogButton(
                        onClick = { confirm = true },
                        role = GlassDialogButtonRole.Primary,
                        enabled = !state.busy && !state.completed && when (active) {
                            FastbootPanel.Flash -> state.image != null && !invalidPartition
                            FastbootPanel.Boot -> state.image != null
                            FastbootPanel.Slot -> state.slot.isNotEmpty() && state.slot != currentSlot?.lowercase()
                            FastbootPanel.Archive -> false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(R.string.fb_start),
                            style = MiuixTheme.textStyles.button,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
    val entryDialog = rememberDialogMounted(actionEntry)
    if (entryDialog.mounted) {
        val entry = actionEntry ?: entryDialog.last
        if (entry != null) {
            GlassOverlayDialog(
                show = actionEntry != null,
                onDismissRequest = { actionEntry = null },
                onDismissFinished = entryDialog::finish,
                title = entry.name,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppDimens.DialogGap)) {
                    GlassDialogButton(
                        onClick = {
                            actionEntry = null
                            model.selectEntry(entry, FastbootPanel.Flash)
                        },
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(R.string.fb_flash),
                            style = MiuixTheme.textStyles.button,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    GlassDialogButton(
                        onClick = {
                            actionEntry = null
                            model.selectEntry(entry, FastbootPanel.Boot)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.fb_boot), style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            actionEntry = null
                            exportEntry = entry
                            exporter.launch(
                                com.sky22333.skyadb.validation.FileNamePolicy.sanitize(entry.name.substringAfterLast('/')),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.fb_export), style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
    val confirmDialog = rememberDialogMounted(active.takeIf { confirm })
    if (confirmDialog.mounted) {
        val panel = confirmDialog.last ?: active
        AppDialog(
            show = confirm,
            title = stringResource(
                when (panel) {
                    FastbootPanel.Flash -> R.string.fb_flash
                    FastbootPanel.Boot -> R.string.fb_boot
                    FastbootPanel.Archive -> R.string.fb_archive
                    FastbootPanel.Slot -> R.string.fb_slot
                },
            ),
            summary = when (panel) {
                FastbootPanel.Flash -> stringResource(R.string.fb_confirm_flash, target.orEmpty()) + "\n" + state.name
                FastbootPanel.Boot -> stringResource(R.string.fb_confirm_boot) + "\n" + state.name
                FastbootPanel.Slot -> stringResource(R.string.fb_slot_confirm, state.slot.uppercase())
                FastbootPanel.Archive -> ""
            },
            onDismissRequest = { confirm = false },
            onDismissFinished = confirmDialog::finish,
            onConfirm = {
                confirm = false
                if (panel == FastbootPanel.Slot) model.switchSlot(state.slot) else model.start()
            },
        )
    }
}

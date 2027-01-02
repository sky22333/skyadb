package com.sky22333.skyadb.ui.ai

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.ai.AI_INPUT_LIMIT
import com.sky22333.skyadb.ai.AiConfig
import com.sky22333.skyadb.ai.AiConversationSummary
import com.sky22333.skyadb.ai.AiDownload
import com.sky22333.skyadb.ai.AiMessage
import com.sky22333.skyadb.ai.AiRunPhase
import com.sky22333.skyadb.ai.AiStreamingAnswer
import com.sky22333.skyadb.ai.AiToolStatus
import com.sky22333.skyadb.ai.AiViewModel
import com.sky22333.skyadb.ai.McpServerConfig
import com.sky22333.skyadb.ai.inputLength
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.GlassActionButtonDefaults
import com.sky22333.skyadb.ui.components.GlassIconActionButton
import com.sky22333.skyadb.ui.components.InlineTextAction
import com.sky22333.skyadb.ui.components.AppGlassTopBar
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppDialog
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.GlassOverlayDialog
import com.sky22333.skyadb.ui.components.GlassInputField
import com.sky22333.skyadb.ui.components.LocalPageStartPadding
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TextField
import com.sky22333.skyadb.ui.components.glassTextFieldColors
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.isDarkColorScheme
import com.swmansion.enriched.markdown.compose.EnrichedMarkdownText
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun AiScreen(
    viewModel: AiViewModel = viewModel(),
    onSettingsClick: () -> Unit = {},
    listState: LazyListState? = null,
    followState: MutableState<Boolean>? = null,
) {
    // Draft edits update AiState on every keystroke; the screen-level flow omits that field so
    // typing never recomposes the timeline, top bar or dialogs. The composer subscribes to the
    // draft directly and is the only subtree that re-renders while typing.
    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val messagesListState = listState ?: rememberLazyListState()
    var showHistory by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var downloadToDelete by remember { mutableStateOf<AiDownload?>(null) }
    var downloadToExport by remember { mutableStateOf<AiDownload?>(null) }
    var pendingDeletion by remember { mutableStateOf<AiConversationSummary?>(null) }
    var composerHeight by remember { mutableIntStateOf(0) }
    val composerPadding = with(LocalDensity.current) { composerHeight.toDp() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val dialogListMaxHeight = (screenHeightDp * 0.5f).coerceIn(140f, 400f).dp
    val approvalDetailMaxHeight = (screenHeightDp * 0.35f).coerceIn(100f, 240f).dp
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val download = downloadToExport
        downloadToExport = null
        if (uri != null && download != null) viewModel.exportDownload(download, uri)
    }
    val uriHandler = LocalUriHandler.current
    val color = MiuixTheme.colorScheme.onBackground
    val accent = MiuixTheme.colorScheme.primary
    val dark = isDarkColorScheme()
    val markdownStyle = rememberAiMarkdownStyle()
    val dragging by messagesListState.interactionSource.collectIsDraggedAsState()
    val localFollowState = remember { mutableStateOf(true) }
    var followsBottom by (followState ?: localFollowState)
    val timeline = remember(state.messages) { state.messages.toTimeline().asReversed() }
    val lastMessageId = state.messages.lastOrNull()?.id
    LaunchedEffect(dragging) {
        if (dragging) followsBottom = false
    }
    LaunchedEffect(messagesListState) {
        snapshotFlow {
            !dragging && !messagesListState.isScrollInProgress &&
                messagesListState.layoutInfo.totalItemsCount > 0 && !messagesListState.canScrollBackward
        }.collect { if (it) followsBottom = true }
    }
    val surface = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val bodyBackdrop = if (blurActive) rememberLayerBackdrop(backgroundColor = surface) else null
    // The chat keeps a compact glass bar that is always material: a reply can be taller than the
    // viewport, so messages scroll under the bar even when the list sits at its newest item.
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                AppGlassTopBar(
                    title = stringResource(if (maxWidth < 360.dp) R.string.ai_title_compact else R.string.ai_title),
                    expandable = false,
                    isContentScrolled = true,
                    backdrop = bodyBackdrop,
                    actions = {
                        TopBarAction(
                            icon = AppSymbols.Download,
                            contentDescription = stringResource(R.string.ai_downloads),
                            onClick = { focusManager.clearFocus(); keyboard?.hide(); viewModel.refreshDownloads(); showDownloads = true },
                            enabled = !state.busy && !state.managingDownload,
                        )
                        TopBarAction(
                            icon = AppSymbols.ListView,
                            contentDescription = stringResource(R.string.ai_history),
                            onClick = { focusManager.clearFocus(); keyboard?.hide(); showHistory = true },
                            enabled = !state.busy && !state.historyLoading && !state.attachmentsLoading,
                        )
                        TopBarAction(
                            icon = AppSymbols.Add,
                            contentDescription = stringResource(R.string.ai_new),
                            onClick = { followsBottom = true; messagesListState.requestScrollToItem(0); viewModel.clear() },
                            enabled = !state.busy && !state.historyLoading && !state.attachmentsLoading,
                        )
                        TopBarAction(
                            icon = AppSymbols.Settings,
                            contentDescription = stringResource(R.string.ai_config),
                            onClick = { focusManager.clearFocus(); keyboard?.hide(); onSettingsClick() },
                            enabled = !state.busy,
                        )
                    },
                )
            }
        },
    ) { inner ->
        val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val startPadding = LocalPageStartPadding.current
        Box(
            Modifier
                .fillMaxSize()
                .then(if (bodyBackdrop != null) Modifier.layerBackdrop(bodyBackdrop) else Modifier.background(surface)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
                    .padding(start = startPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = AppDimens.MaxContentWidth)
                        .fillMaxSize(),
                ) {
            if (state.historyLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (state.messages.isEmpty()) {
                AiWelcome(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .padding(bottom = composerPadding),
                    onSuggestionClick = viewModel::updateDraft,
                )
            } else {
                LazyColumn(
                    state = messagesListState,
                    reverseLayout = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ai_messages"),
                    contentPadding = PaddingValues(
                        start = AppDimens.ScreenPadding,
                        end = AppDimens.ScreenPadding,
                        top = inner.calculateTopPadding() + AppDimens.ScreenPadding,
                        bottom = composerPadding + AppDimens.ScreenPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Top),
                ) {
                    item(key = AiBottomKey) { Spacer(Modifier.height(1.dp)) }
                    items(timeline, key = { it.key }, contentType = { if (it is AiTimelineEntry.Work) "work" else "message" }) { entry ->
                        if (entry is AiTimelineEntry.Work) {
                            WorkProcess(entry.messages)
                        } else {
                            val message = (entry as AiTimelineEntry.Message).message
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (message.role == "user") Alignment.End else Alignment.Start,
                            ) {
                                when (message.role) {
                                    "assistant" -> {
                                        AssistantAnswer(
                                            messageId = message.id,
                                            text = message.text,
                                            streaming = state.phase == AiRunPhase.Answering && message.id == lastMessageId,
                                            streamingFlow = viewModel.streaming,
                                            markdownStyle = markdownStyle,
                                            onLinkClick = { link ->
                                                try {
                                                    uriHandler.openUri(link)
                                                } catch (_: RuntimeException) {
                                                    // No activity can handle the link.
                                                }
                                            },
                                        )
                                    }
                                    "user" -> {
                                        Column(
                                            modifier = Modifier
                                                .widthIn(max = 320.dp)
                                                .squircleSurface(
                                                    color = if (dark) {
                                                        MiuixTheme.colorScheme.primary.copy(alpha = 0.24f)
                                                    } else {
                                                        MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                    },
                                                    topStart = 18.dp,
                                                    topEnd = 18.dp,
                                                    bottomEnd = 6.dp,
                                                    bottomStart = 18.dp,
                                                )
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (message.attachments.isNotEmpty()) {
                                                LazyRow(
                                                    modifier = Modifier.widthIn(max = 292.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(AppDimens.CompactGap),
                                                ) {
                                                    items(message.attachments, key = { it.id }) { attachment ->
                                                        Row(
                                                            modifier = Modifier.widthIn(max = 200.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            AttachmentThumbnail(attachment.uri, attachment.name)
                                                            Text(
                                                                attachment.name,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                                style = MiuixTheme.textStyles.footnote1,
                                                            )
                                                        }
                                                    }
                                                }
                                            } else if (message.attachmentName.isNotBlank()) {
                                                Text(
                                                    message.attachmentName,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    style = MiuixTheme.textStyles.footnote1,
                                                )
                                            }
                                            if (message.text.isNotBlank()) {
                                                Text(message.text, color = MiuixTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                    else -> Text(message.text)
                                }
                            }
                        }
                    }
                }
            }
            if (!followsBottom && state.messages.isNotEmpty()) {
                GlassIconActionButton(
                    onClick = { followsBottom = true; messagesListState.requestScrollToItem(0) },
                    contentDescription = stringResource(R.string.ai_back_to_latest),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = AppDimens.ScreenPadding, bottom = composerPadding + 8.dp),
                    colors = GlassActionButtonDefaults.tonalColors(),
                ) {
                    Icon(
                        AppSymbols.ArrowUp,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).rotate(180f),
                    )
                }
            }
                    AiComposer(
                        viewModel = viewModel,
                        busy = state.busy,
                        phase = state.phase,
                        hasApproval = state.approval != null,
                        downloadProgress = state.downloadProgress,
                        attachments = state.attachments,
                        attachmentsLoading = state.attachmentsLoading,
                        historyLoading = state.historyLoading,
                        onHeightChanged = { composerHeight = it },
                        onSent = {
                            followsBottom = true
                            messagesListState.requestScrollToItem(0)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
    val downloadsDialog = rememberDialogMounted(showDownloads.takeIf { it })
    if (downloadsDialog.mounted) {
        GlassOverlayDialog(
            show = showDownloads,
            onDismissRequest = { showDownloads = false },
            onDismissFinished = downloadsDialog::finish,
            title = stringResource(R.string.ai_downloads),
        ) {
            LazyColumn(Modifier.heightIn(max = dialogListMaxHeight).fillMaxWidth()) {
                state.downloadNotice?.let { notice ->
                    item(key = "notice") { Text(notice, style = MiuixTheme.textStyles.footnote1) }
                }
                if (state.downloads.isEmpty()) {
                    item(key = "empty") { Text(stringResource(R.string.ai_downloads_empty)) }
                }
                items(state.downloads, key = { it.file.path }) { download ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(download.name, maxLines = 2)
                            Text(
                                android.text.format.Formatter.formatFileSize(LocalContext.current, download.size),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        GlassDialogButton(
                            onClick = { downloadToExport = download; exportPicker.launch(download.name) },
                            enabled = !state.managingDownload,
                        ) {
                            Text(stringResource(R.string.ai_download_export), style = MiuixTheme.textStyles.button)
                        }
                        IconButton(
                            onClick = { downloadToDelete = download; showDownloads = false },
                            enabled = !state.managingDownload,
                        ) {
                            Icon(AppSymbols.Delete, stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        }
    }
    val deleteDownloadDialog = rememberDialogMounted(downloadToDelete)
    if (deleteDownloadDialog.mounted) {
        val download = downloadToDelete ?: deleteDownloadDialog.last
        if (download != null) {
            fun dismiss() { downloadToDelete = null; showDownloads = true }
            AppDialog(
                show = downloadToDelete != null,
                onDismissRequest = ::dismiss,
                onDismissFinished = deleteDownloadDialog::finish,
                title = stringResource(R.string.ai_download_delete),
                summary = download.name,
                confirmText = stringResource(R.string.action_delete),
                onConfirm = { viewModel.deleteDownload(download); dismiss() },
            )
        }
    }
    val historyDialog = rememberDialogMounted(showHistory.takeIf { it })
    if (historyDialog.mounted) {
        GlassOverlayDialog(
            show = showHistory,
            onDismissRequest = { showHistory = false },
            onDismissFinished = historyDialog::finish,
            title = stringResource(R.string.ai_history),
        ) {
            LazyColumn(Modifier.heightIn(max = dialogListMaxHeight).fillMaxWidth()) {
                if (state.conversations.isEmpty()) {
                    item(key = "empty") { Text(stringResource(R.string.ai_history_empty)) }
                }
                items(state.conversations, key = { it.id }) { conversation ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircleClip(AppDimens.ControlRadius)
                            .clickable {
                                followsBottom = true
                                messagesListState.requestScrollToItem(0)
                                viewModel.selectConversation(conversation.id)
                                showHistory = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            conversation.title,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            maxLines = 2,
                        )
                        IconButton(onClick = { showHistory = false; pendingDeletion = conversation }) {
                            Icon(AppSymbols.Delete, stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        }
    }
    val deleteHistoryDialog = rememberDialogMounted(pendingDeletion)
    if (deleteHistoryDialog.mounted) {
        val conversation = pendingDeletion ?: deleteHistoryDialog.last
        if (conversation != null) {
            fun dismiss() { pendingDeletion = null; showHistory = true }
            AppDialog(
                show = pendingDeletion != null,
                onDismissRequest = ::dismiss,
                onDismissFinished = deleteHistoryDialog::finish,
                title = stringResource(R.string.ai_history_delete),
                summary = conversation.title,
                confirmText = stringResource(R.string.action_delete),
                onConfirm = { viewModel.deleteConversation(conversation.id); dismiss() },
            )
        }
    }
    val approvalDialog = rememberDialogMounted(state.approval)
    if (approvalDialog.mounted) {
        val pending = state.approval ?: approvalDialog.last
        if (pending != null) {
            GlassOverlayDialog(
                show = state.approval != null,
                onDismissRequest = { viewModel.respond(false) },
                onDismissFinished = approvalDialog::finish,
                title = stringResource(R.string.ai_approval),
                summary = pending.title,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppDimens.DialogGap)) {
                    Text(
                        pending.detail,
                        modifier = Modifier.heightIn(max = approvalDetailMaxHeight).verticalScroll(rememberScrollState()),
                        style = MiuixTheme.textStyles.footnote1,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppDimens.DialogGap)) {
                        GlassDialogButton(onClick = { viewModel.respond(false) }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ai_deny), style = MiuixTheme.textStyles.button)
                        }
                        GlassDialogButton(
                            onClick = { viewModel.respond(true) },
                            role = GlassDialogButtonRole.Primary,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.ai_allow),
                                style = MiuixTheme.textStyles.button,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
    val errorDialog = rememberDialogMounted(state.error)
    if (errorDialog.mounted) {
        val error = state.error ?: errorDialog.last
        if (error != null) {
            AppDialog(
                show = state.error != null,
                onDismissRequest = viewModel::dismissError,
                onDismissFinished = errorDialog::finish,
                title = stringResource(R.string.ai_error),
                summary = error,
                confirmText = stringResource(R.string.action_confirm),
                onConfirm = viewModel::dismissError,
            )
        }
    }
}

/**
 * Composer strip under the chat timeline. The draft is observed only here: keystrokes update the
 * input field and send button without touching the message list above. Height changes bubble up
 * so the timeline and "back to latest" button reserve exactly the space the composer covers.
 */
@Composable
private fun AiComposer(
    viewModel: AiViewModel,
    busy: Boolean,
    phase: AiRunPhase?,
    hasApproval: Boolean,
    downloadProgress: String?,
    attachments: List<com.sky22333.skyadb.ai.AiAttachment>,
    attachmentsLoading: Boolean,
    historyLoading: Boolean,
    onHeightChanged: (Int) -> Unit,
    onSent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val inputSize = remember(draft) { inputLength(draft) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.addAttachments(uris)
    }
    Column(
        modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height) }
            .animateContentSize(),
    ) {
        if (busy) {
            Row(
                Modifier.padding(horizontal = AppDimens.ScreenPadding, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(size = 14.dp, strokeWidth = 2.dp)
                Text(
                    downloadProgress ?: stringResource(
                        when {
                            hasApproval -> R.string.ai_waiting_approval
                            phase == AiRunPhase.Preparing -> R.string.ai_preparing
                            phase == AiRunPhase.Waiting -> R.string.ai_waiting_response
                            phase == AiRunPhase.Answering -> R.string.ai_answering
                            else -> R.string.ai_running
                        },
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        }
        if (attachmentsLoading) {
            Row(
                Modifier.padding(horizontal = AppDimens.ScreenPadding, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(size = 14.dp, strokeWidth = 2.dp)
                Text(
                    stringResource(R.string.ai_attachments_loading),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        }
        if (attachments.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = AppDimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.CompactGap),
            ) {
                items(attachments, key = { it.id }) { attachment ->
                    Row(
                        modifier = Modifier
                            .animateItem()
                            .widthIn(max = 220.dp)
                            .squircleSurface(color = MiuixTheme.colorScheme.surfaceContainerHigh, cornerRadius = 14.dp)
                            .padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AttachmentThumbnail(attachment.uri, attachment.name)
                        Text(
                            attachment.name,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MiuixTheme.textStyles.footnote1,
                        )
                        IconButton(
                            onClick = { viewModel.removeAttachment(attachment.id) },
                            enabled = !busy && !attachmentsLoading,
                        ) {
                            Icon(
                                AppSymbols.Close,
                                stringResource(R.string.ai_remove_attachment_named, attachment.name),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        if (inputSize >= AI_INPUT_LIMIT - 2000) {
            Text(
                text = stringResource(
                    if (inputSize > AI_INPUT_LIMIT) R.string.ai_input_over_limit else R.string.ai_input_count,
                    inputSize,
                    AI_INPUT_LIMIT,
                ),
                modifier = Modifier.align(Alignment.End).padding(horizontal = 20.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = if (inputSize > AI_INPUT_LIMIT) {
                    MiuixTheme.colorScheme.error
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            )
        }
        // OS4 glass composer: a solid surfaceContainer capsule with 44dp glass actions.
        TextField(
            value = draft,
            onValueChange = viewModel::updateDraft,
            enabled = !historyLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = AppDimens.ScreenPadding,
                    end = AppDimens.ScreenPadding,
                    top = AppDimens.FieldGap,
                    bottom = AppDimens.FieldGap,
                ),
            colors = glassTextFieldColors().copy(
                backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
            ),
            cornerRadius = 26.dp,
            insideMargin = DpSize(12.dp, 18.dp),
            label = stringResource(R.string.ai_prompt),
            useLabelAsPlaceholder = true,
            maxLines = 4,
            leadingIcon = {
                Box(Modifier.padding(start = 8.dp, end = 8.dp)) {
                    GlassIconActionButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        contentDescription = stringResource(R.string.ai_attach),
                        size = 44.dp,
                        enabled = !busy && !attachmentsLoading && !historyLoading,
                        colors = GlassActionButtonDefaults.tonalColors(),
                    ) {
                        Icon(AppSymbols.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
            },
            trailingIcon = {
                Box(Modifier.padding(start = 8.dp, end = 8.dp)) {
                    if (busy) {
                        GlassIconActionButton(
                            onClick = viewModel::stop,
                            contentDescription = stringResource(R.string.ai_stop),
                            size = 44.dp,
                            colors = GlassActionButtonDefaults.tonalColors(),
                        ) {
                            Icon(AppSymbols.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    } else {
                        val canSend = (draft.isNotBlank() || attachments.isNotEmpty()) &&
                            inputSize <= AI_INPUT_LIMIT && !historyLoading && !attachmentsLoading
                        GlassIconActionButton(
                            onClick = { if (viewModel.send(draft)) onSent() },
                            contentDescription = stringResource(R.string.ai_send),
                            size = 44.dp,
                            enabled = canSend,
                        ) {
                            Icon(AppSymbols.ArrowUp, contentDescription = null, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            },
        )
    }
}

/**
 * Assistant reply bubble. Streaming text is observed from its dedicated flow here, so token
 * chunks only recompose this one bubble (and re-render its markdown) rather than the whole chat
 * screen, header, composer and timeline.
 */
@Composable
private fun AssistantAnswer(
    messageId: String,
    text: String,
    streaming: Boolean,
    streamingFlow: kotlinx.coroutines.flow.StateFlow<AiStreamingAnswer?>,
    markdownStyle: com.swmansion.enriched.markdown.compose.MarkdownStyle,
    onLinkClick: (String) -> Unit,
) {
    val live = rememberLiveStreaming(streaming, streamingFlow)
    val source = if (streaming && live != null && live.id == messageId) live.text else text
    val displayed = smoothStreamingText(messageId, source, streaming)
    val renderText = remember(displayed) { separateMarkdownTables(displayed) }
    EnrichedMarkdownText(
        markdown = renderText,
        style = markdownStyle,
        onLinkClick = onLinkClick,
    )
}

@Composable
private fun rememberLiveStreaming(
    streaming: Boolean,
    streamingFlow: StateFlow<AiStreamingAnswer?>,
): AiStreamingAnswer? {
    if (!streaming) return null
    val live by streamingFlow.collectAsStateWithLifecycle()
    return live
}

private const val AiBottomKey = "ai-bottom"

@Composable
internal fun WorkProcess(messages: List<AiMessage>) {
    val running = messages.any { it.toolStatus == AiToolStatus.Running }
    val hasIssue = messages.any {
        it.toolStatus == AiToolStatus.Failed || it.toolStatus == AiToolStatus.Interrupted || it.toolStatus == AiToolStatus.Declined
    }
    var manualExpanded by rememberSaveable(messages.first().id) { mutableStateOf<Boolean?>(null) }
    val expanded = manualExpanded ?: (running || hasIssue)
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .squircleSurface(color = MiuixTheme.colorScheme.surfaceContainer, cornerRadius = 16.dp)
                .squircleClip(16.dp)
                .clickable { manualExpanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                if (running) {
                    CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                } else {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(if (hasIssue) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary, CircleShape),
                    )
                }
            }
            Text(
                stringResource(R.string.ai_work_process),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MiuixTheme.textStyles.body2,
            )
            Text(
                stringResource(R.string.ai_work_steps, messages.size),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Icon(
                AppSymbols.ChevronBackward,
                stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                modifier = Modifier.size(18.dp).rotate(if (expanded) 90f else 270f),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                messages.forEach { message -> key(message.id) { ToolStep(message) } }
            }
        }
    }
}

@Composable
private fun ToolStep(message: AiMessage) {
    var expanded by rememberSaveable(message.id) { mutableStateOf(false) }
    val toolName = message.text.substringBefore('\n')
    val toolLabel = when (toolName) {
        "download_file" -> stringResource(R.string.ai_tool_download)
        "pull_device_file" -> stringResource(R.string.ai_tool_pull)
        "export_device_apk" -> stringResource(R.string.ai_tool_export_apk)
        "list_authorized_files" -> stringResource(R.string.ai_tool_local_list)
        "read_authorized_file" -> stringResource(R.string.ai_tool_local_read)
        "write_authorized_file" -> stringResource(R.string.ai_tool_local_write)
        "open_local_app" -> stringResource(R.string.ai_tool_open_app)
        "agent_environments" -> stringResource(R.string.ai_agent_environments)
        "agent_discover" -> stringResource(R.string.ai_agent_discover)
        "agent_connect" -> stringResource(R.string.ai_agent_connect)
        "agent_disconnect" -> stringResource(R.string.ai_agent_disconnect)
        "agent_shell" -> stringResource(R.string.ai_agent_shell)
        "agent_screen" -> stringResource(R.string.ai_agent_screen)
        "agent_transfer" -> stringResource(R.string.ai_agent_transfer)
        "get_device_info" -> stringResource(R.string.ai_tool_device)
        "list_remote_files" -> stringResource(R.string.ai_tool_files)
        "run_device_shell" -> stringResource(R.string.ai_tool_shell)
        "upload_selected_file" -> stringResource(R.string.ai_tool_upload)
        "read_selected_file" -> stringResource(R.string.ai_tool_read)
        "list_selected_archive" -> stringResource(R.string.ai_tool_archive_list)
        "read_selected_archive_text" -> stringResource(R.string.ai_tool_archive_read)
        "list_local_files" -> stringResource(R.string.ai_tool_local_list)
        "read_local_file" -> stringResource(R.string.ai_tool_local_read)
        "upload_local_file" -> stringResource(R.string.ai_tool_local_upload)
        else -> toolName
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .squircleSurface(color = MiuixTheme.colorScheme.surfaceContainer, cornerRadius = 14.dp)
                .squircleClip(14.dp)
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                toolLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MiuixTheme.colorScheme.onBackground,
                style = MiuixTheme.textStyles.body2,
            )
            message.toolStatus?.let { status ->
                Text(
                    stringResource(
                        when (status) {
                            AiToolStatus.Running -> R.string.ai_running
                            AiToolStatus.Finished -> R.string.ai_tool_finished
                            AiToolStatus.Failed -> R.string.ai_tool_failed
                            AiToolStatus.Interrupted -> R.string.ai_operation_interrupted
                            AiToolStatus.Declined -> R.string.ai_tool_declined
                        },
                    ),
                    maxLines = 1,
                    style = MiuixTheme.textStyles.footnote1,
                    color = if (status == AiToolStatus.Failed || status == AiToolStatus.Interrupted) {
                        MiuixTheme.colorScheme.error
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                )
            }
            Icon(
                AppSymbols.ChevronBackward,
                stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                modifier = Modifier.size(18.dp).rotate(if (expanded) 90f else 270f),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                message.text.substringAfter('\n', ""),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}

@Composable
private fun AttachmentThumbnail(uri: String, name: String) {
    val context = LocalContext.current
    val parsed = remember(uri) { Uri.parse(uri) }
    val bitmap by produceState<android.graphics.Bitmap?>(null, parsed, name) {
        val target = parsed
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                if (com.sky22333.skyadb.ai.imageMime(resolver.getType(target), name)?.startsWith("image/") != true) return@runCatching null
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(target)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 96 || bounds.outHeight / sample > 96) sample *= 2
                resolver.openInputStream(target)?.use {
                    android.graphics.BitmapFactory.decodeStream(
                        it,
                        null,
                        android.graphics.BitmapFactory.Options().apply { inSampleSize = sample },
                    )
                }
            }.getOrNull()
        }
    }
    Box(
        Modifier
            .padding(end = 8.dp)
            .size(40.dp)
            .squircleSurface(color = MiuixTheme.colorScheme.surfaceContainerHigh, cornerRadius = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap!!.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(
                stringResource(R.string.ai_file),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
fun AiSettingsScreen(viewModel: AiViewModel, onDismiss: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    fun close() { viewModel.clearModels(); viewModel.clearMcpTest(); onDismiss() }
    AiConfigPage(
        initial = state.config,
        models = state.models,
        loading = state.loadingModels,
        saving = state.savingConfig,
        onDismiss = ::close,
        onFetch = viewModel::loadModels,
        onClearModels = viewModel::clearModels,
        mcpTesting = state.mcpTesting,
        mcpNotice = state.mcpNotice,
        mcpNoticeId = state.mcpNoticeId,
        mcpToolNames = state.mcpToolNames,
        onMcpChanged = viewModel::clearMcpNotice,
        onCloseMcp = viewModel::clearMcpTest,
        onTestMcp = viewModel::testMcp,
        onSave = { viewModel.saveConfig(it, ::close) },
    )
}

@Composable
private fun AiConfigPage(
    initial: AiConfig,
    models: List<String>,
    loading: Boolean,
    saving: Boolean,
    onDismiss: () -> Unit,
    onFetch: (AiConfig) -> Unit,
    onClearModels: () -> Unit,
    mcpTesting: Boolean,
    mcpNotice: String?,
    mcpNoticeId: String?,
    mcpToolNames: List<String>,
    onMcpChanged: () -> Unit,
    onCloseMcp: () -> Unit,
    onTestMcp: (McpServerConfig) -> Unit,
    onSave: (AiConfig) -> Unit,
) {
    var config by remember(initial) { mutableStateOf(initial) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var directoryError by remember { mutableStateOf(false) }
    var editingMcp by remember { mutableStateOf<McpServerConfig?>(null) }
    val backdrop = LocalPageBackdrop.current
    fun releaseTemporaryDirectory() {
        if (config.documentTree.isNotEmpty() && config.documentTree != initial.documentTree) {
            try {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(config.documentTree),
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The grant was already released or revoked.
            }
        }
    }
    val directoryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val result = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            directoryError = result.isFailure
            if (result.isSuccess) {
                if (uri.toString() != config.documentTree) releaseTemporaryDirectory()
                config = config.copy(documentTree = uri.toString())
            }
        }
    }
    LaunchedEffect(models) { if (config.model.isBlank() && models.isNotEmpty()) config = config.copy(model = models.first()) }
    val onBack = { if (!saving) { releaseTemporaryDirectory(); onDismiss() } }
    BackHandler(enabled = !WindowInsets.isImeVisible, onBack = onBack)

    AppListPage(
        title = stringResource(R.string.ai_config),
        onBack = onBack,
        bottomBar = {
            // Pinned footer: keeps cancel/save above the system navigation bar on three-button
            // devices and visible without scrolling to the end of the settings list.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = AppDimens.MaxContentWidth)
                        .fillMaxWidth()
                        .padding(horizontal = AppDimens.ScreenPadding, vertical = AppDimens.FieldGap),
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.DialogGap),
                ) {
                    GlassActionButton(
                        onClick = onBack,
                        enabled = !saving,
                        colors = GlassActionButtonDefaults.tonalColors(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    GlassActionButton(
                        onClick = { onSave(config) },
                        enabled = !saving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.ai_save))
                    }
                }
            }
        },
    ) {
        item(key = "model-service") {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = stringResource(R.string.ai_group_service))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.FieldGap),
                ) {
                    ConfigTextField(
                        value = config.baseUrl,
                        onValueChange = { config = config.copy(baseUrl = it); onClearModels() },
                        label = stringResource(R.string.ai_url),
                        enabled = !saving && !loading,
                        keyboardType = KeyboardType.Uri,
                    )
                    ConfigTextField(
                        value = config.apiKey,
                        onValueChange = { config = config.copy(apiKey = it); onClearModels() },
                        label = stringResource(R.string.ai_key),
                        enabled = !saving && !loading,
                        keyboardType = KeyboardType.Password,
                        obscure = true,
                    )
                    ConfigTextField(
                        value = config.model,
                        onValueChange = { config = config.copy(model = it) },
                        label = stringResource(R.string.ai_model),
                        enabled = !saving && !loading,
                    )
                }
                Spacer(Modifier.height(12.dp))
                AppCard {
                    Column {
                        GlassDropdownPreference(
                            title = stringResource(R.string.ai_protocol),
                            items = listOf("Chat Completions", "Responses"),
                            selectedIndex = if (config.responses) 1 else 0,
                            onSelectedIndexChange = { config = config.copy(responses = it == 1) },
                            enabled = !saving,
                            backdrop = backdrop,
                            onExpandedChange = { if (it) { focusManager.clearFocus(); keyboard?.hide() } },
                        )
                        GlassDropdownPreference(
                            title = stringResource(R.string.ai_execution_mode),
                            items = listOf(
                                stringResource(R.string.ai_execution_confirm),
                                stringResource(R.string.ai_execution_auto),
                            ),
                            selectedIndex = if (config.autoExecute) 1 else 0,
                            onSelectedIndexChange = { config = config.copy(autoExecute = it == 1) },
                            enabled = !saving,
                            backdrop = backdrop,
                            onExpandedChange = { if (it) { focusManager.clearFocus(); keyboard?.hide() } },
                        )
                        if (models.isNotEmpty()) {
                            GlassDropdownPreference(
                                title = stringResource(R.string.ai_model_list),
                                items = models,
                                selectedIndex = models.indexOf(config.model),
                                onSelectedIndexChange = { config = config.copy(model = models[it]) },
                                enabled = !loading && !saving,
                                backdrop = backdrop,
                                onExpandedChange = { if (it) { focusManager.clearFocus(); keyboard?.hide() } },
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassActionButton(
                                onClick = { focusManager.clearFocus(); keyboard?.hide(); onFetch(config) },
                                enabled = !loading && !saving,
                                minHeight = 44.dp,
                                colors = GlassActionButtonDefaults.tonalColors(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(if (loading) R.string.ai_running else R.string.ai_models))
                            }
                            if (models.isEmpty()) {
                                Text(
                                    stringResource(R.string.ai_empty_models),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "directory") {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = stringResource(R.string.ai_group_workspace))
                AppCard {
                    Column {
                        ArrowPreference(
                            title = stringResource(
                                if (config.documentTree.isEmpty()) R.string.ai_directory_choose else R.string.ai_directory_change,
                            ),
                            enabled = !saving,
                            onClick = { focusManager.clearFocus(); keyboard?.hide(); directoryPicker.launch(null) },
                        )
                        if (config.documentTree.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = Uri.parse(config.documentTree).lastPathSegment.orEmpty(),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                IconButton(
                                    onClick = { releaseTemporaryDirectory(); config = config.copy(documentTree = "") },
                                    enabled = !saving,
                                ) {
                                    Icon(AppSymbols.Delete, stringResource(R.string.ai_directory_remove))
                                }
                            }
                        }
                    }
                }
                if (directoryError) {
                    Text(
                        text = stringResource(R.string.ai_directory_failed),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        color = MiuixTheme.colorScheme.error,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
        item(key = "mcp") {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = stringResource(R.string.ai_mcp_title),
                    trailing = {
                        InlineTextAction(
                            text = stringResource(R.string.ai_mcp_add),
                            onClick = { onMcpChanged(); focusManager.clearFocus(); keyboard?.hide(); editingMcp = McpServerConfig() },
                            enabled = !saving,
                        )
                    },
                )
                AppCard {
                    Column {
                        config.mcpServers.forEach { server ->
                            ArrowPreference(
                                title = server.name,
                                enabled = !saving,
                                onClick = { onMcpChanged(); focusManager.clearFocus(); keyboard?.hide(); editingMcp = server },
                                endActions = {
                                    top.yukonga.miuix.kmp.basic.Switch(
                                        checked = server.enabled,
                                        onCheckedChange = { enabled ->
                                            onMcpChanged()
                                            config = config.copy(
                                                mcpServers = config.mcpServers.map {
                                                    if (it.id == server.id) it.copy(enabled = enabled) else it
                                                },
                                            )
                                        },
                                        modifier = Modifier.semantics { contentDescription = server.name },
                                        enabled = !saving,
                                    )
                                },
                            )
                        }
                        if (config.mcpServers.isEmpty()) {
                            Text(
                                text = stringResource(R.string.ai_mcp_empty),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                style = MiuixTheme.textStyles.footnote1,
                            )
                        }
                    }
                }
            }
        }
    }
    val mcpEditorDialog = rememberDialogMounted(editingMcp)
    if (mcpEditorDialog.mounted) {
        val server = editingMcp ?: mcpEditorDialog.last
        if (server != null) {
            val exists = config.mcpServers.any { it.id == server.id }
            McpServerEditor(
                show = editingMcp != null,
                initial = server,
                isNew = !exists,
                testing = mcpTesting,
                notice = mcpNotice.takeIf { mcpNoticeId == server.id },
                toolNames = if (mcpNoticeId == server.id) mcpToolNames else emptyList(),
                onChanged = onMcpChanged,
                onTest = onTestMcp,
                onDismiss = { onCloseMcp(); editingMcp = null },
                onDismissFinished = mcpEditorDialog::finish,
                onSave = { updated ->
                    config = config.copy(
                        mcpServers = if (exists) {
                            config.mcpServers.map { if (it.id == updated.id) updated else it }
                        } else {
                            config.mcpServers + updated
                        },
                    )
                    onCloseMcp()
                    editingMcp = null
                },
                onDelete = {
                    config = config.copy(mcpServers = config.mcpServers.filterNot { it.id == server.id })
                    onCloseMcp()
                    editingMcp = null
                },
            )
        }
    }
}

@Composable
private fun ConfigTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    obscure: Boolean = false,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = label,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        obscureText = obscure,
    )
}

@Composable
private fun McpServerEditor(
    show: Boolean,
    initial: McpServerConfig,
    isNew: Boolean,
    testing: Boolean,
    notice: String?,
    toolNames: List<String>,
    onChanged: () -> Unit,
    onTest: (McpServerConfig) -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: (McpServerConfig) -> Unit,
    onDelete: () -> Unit,
) {
    var draft by remember(initial.id) { mutableStateOf(initial) }
    var invalid by remember(initial.id) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun update(value: McpServerConfig) { draft = value; invalid = false; onChanged() }
    GlassOverlayDialog(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        title = stringResource(if (isNew) R.string.ai_mcp_add else R.string.ai_mcp_server),
    ) {
        val editorMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).coerceIn(160f, 420f).dp
        Column(
            modifier = Modifier.heightIn(max = editorMaxHeight).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppDimens.FieldGap),
        ) {
            GlassInputField(value = draft.name, onValueChange = { update(draft.copy(name = it)) }, modifier = Modifier.fillMaxWidth(), label = stringResource(R.string.ai_mcp_name), enabled = !testing)
            GlassInputField(value = draft.url, onValueChange = { update(draft.copy(url = it)) }, modifier = Modifier.fillMaxWidth(), label = stringResource(R.string.ai_mcp_url), enabled = !testing, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            GlassInputField(value = draft.token, onValueChange = { update(draft.copy(token = it)) }, modifier = Modifier.fillMaxWidth(), label = stringResource(R.string.ai_mcp_token), enabled = !testing, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), obscureText = true)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppDimens.CompactGap)) {
                GlassDialogButton(
                    onClick = { focusManager.clearFocus(); keyboard?.hide(); onTest(draft.copy(url = draft.url.trim())) },
                    enabled = !testing,
                    minHeight = 40.dp,
                ) {
                    Text(stringResource(if (testing) R.string.ai_running else R.string.ai_mcp_test), style = MiuixTheme.textStyles.button)
                }
                Spacer(Modifier.weight(1f))
                if (!isNew) {
                    GlassDialogButton(
                        onClick = onDelete,
                        enabled = !testing,
                        role = GlassDialogButtonRole.Destructive,
                        minHeight = 40.dp,
                    ) {
                        Text(stringResource(R.string.action_delete), style = MiuixTheme.textStyles.button)
                    }
                }
            }
            if (invalid) Text(stringResource(R.string.ai_mcp_invalid), color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1)
            notice?.let { Text(it, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            if (toolNames.isNotEmpty()) {
                Text(toolNames.joinToString(" · "), style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.DialogGap), modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_cancel), style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = {
                        val updated = draft.copy(name = draft.name.trim(), url = draft.url.trim())
                        if (updated.name.isBlank() || updated.url.toHttpUrlOrNull() == null) invalid = true else onSave(updated)
                    },
                    enabled = !testing,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(R.string.action_confirm),
                        style = MiuixTheme.textStyles.button,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private data class AiSuggestion(
    @param:StringRes val titleRes: Int,
    val icon: ImageVector,
)

private val aiSuggestions = listOf(
    AiSuggestion(R.string.ai_suggestion_info, AppSymbols.Info),
    AiSuggestion(R.string.ai_suggestion_install, AppSymbols.Install),
    AiSuggestion(R.string.ai_suggestion_screenshot, AppSymbols.ScreenCapture),
    AiSuggestion(R.string.ai_suggestion_reboot, AppSymbols.Power),
)

/**
 * Landing state for an empty conversation: a brand mark, one line of guidance and a few
 * tappable prompts that prefill the composer instead of leaving the page blank.
 */
@Composable
private fun AiWelcome(
    modifier: Modifier = Modifier,
    onSuggestionClick: (String) -> Unit,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val compact = maxHeight < 420.dp
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = if (compact) 4.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 40.dp else 80.dp)
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppSymbols.Ai,
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 22.dp else 40.dp),
                    tint = MiuixTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 16.dp))
            Text(
                text = stringResource(R.string.ai_welcome_title),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.ai_empty),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 22.dp))
            aiSuggestions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = if (compact) 6.dp else 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { suggestion ->
                        val label = stringResource(suggestion.titleRes)
                        Card(
                            onClick = { onSuggestionClick(label) },
                            modifier = Modifier.weight(1f),
                            cornerRadius = AppDimens.CardRadius,
                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                            showIndication = true,
                            pressFeedbackType = PressFeedbackType.Sink,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(
                                    horizontal = 12.dp,
                                    vertical = if (compact) 7.dp else 12.dp,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = suggestion.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.footnote1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

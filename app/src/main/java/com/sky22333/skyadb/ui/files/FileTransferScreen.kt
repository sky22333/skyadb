package com.sky22333.skyadb.ui.files

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.model.RemoteFileEntry
import com.sky22333.skyadb.ui.components.AppDialog
import com.sky22333.skyadb.ui.components.AppGlassTopBar
import com.sky22333.skyadb.ui.components.AppRootOverlay
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.CardSegment
import com.sky22333.skyadb.ui.components.EmptyState
import com.sky22333.skyadb.ui.components.GlassInputField
import com.sky22333.skyadb.ui.components.GlassOverlayDialog
import com.sky22333.skyadb.ui.components.InlineTextAction
import com.sky22333.skyadb.ui.components.LocalPageStartPadding
import com.sky22333.skyadb.ui.components.LocalWideLayout
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

private val FileMotion = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
private val RowIconSize = 24.dp

@Composable
fun FileTransferScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: FileTransferViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onStoragePermissionResult()
    }
    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onStoragePermissionResult()
    }

    LaunchedEffect(Unit) {
        viewModel.onStoragePermissionResult()
        viewModel.refreshAll()
    }

    FileManagerContent(
        uiState = uiState,
        bottomPadding = bottomPadding,
        onBackClick = onBackClick,
        onRefreshClick = viewModel::refreshAll,
        onGoUpPane = viewModel::goUp,
        onSyncClick = viewModel::syncPathFromOther,
        onTransferClick = viewModel::transferSelected,
        onCancelTransfer = viewModel::cancelTransfer,
        onNewFolderClick = viewModel::showNewFolderDialog,
        onRenameEntry = viewModel::renameEntry,
        onTransferEntry = viewModel::transferEntry,
        onDeleteSelected = viewModel::requestDeleteSelected,
        onPathClick = viewModel::showJumpDialog,
        onActivatePane = viewModel::setActivePane,
        onOpenEntry = viewModel::openEntry,
        onSelectEntry = viewModel::selectEntry,
        onDeleteEntry = viewModel::requestDelete,
        onCancelDelete = viewModel::cancelDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissNewFolder = viewModel::dismissNewFolderDialog,
        onCreateFolder = viewModel::createFolder,
        onDismissRename = viewModel::dismissRenameDialog,
        onRenameInputChanged = viewModel::onRenameInputChanged,
        onConfirmRename = viewModel::confirmRename,
        onDismissJump = viewModel::dismissJumpDialog,
        onJumpInputChanged = viewModel::onJumpInputChanged,
        onConfirmJump = viewModel::confirmJump,
        onRequestStoragePermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                permissionLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            } else {
                legacyPermissionLauncher.launch(
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
                )
            }
        },
    )
}

@Composable
internal fun FileManagerContent(
    uiState: FileTransferUiState,
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onGoUpPane: (FilePaneId) -> Unit,
    onSyncClick: () -> Unit,
    onTransferClick: () -> Unit,
    onCancelTransfer: () -> Unit,
    onNewFolderClick: () -> Unit,
    onRenameEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onTransferEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onDeleteSelected: () -> Unit,
    onPathClick: () -> Unit,
    onActivatePane: (FilePaneId) -> Unit,
    onOpenEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onSelectEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onDeleteEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissNewFolder: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onDismissRename: () -> Unit,
    onRenameInputChanged: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onDismissJump: () -> Unit,
    onJumpInputChanged: (String) -> Unit,
    onConfirmJump: () -> Unit,
    onRequestStoragePermission: () -> Unit,
) {
    val context = LocalContext.current
    var menuEntry by remember { mutableStateOf<Pair<FilePaneId, RemoteFileEntry>?>(null) }
    var detailsEntry by remember { mutableStateOf<RemoteFileEntry?>(null) }
    val transferring = uiState.operationStatus is OperationStatus.Running
    val active = uiState.active
    val sideLabel = stringResource(
        if (uiState.activePane == FilePaneId.Local) R.string.files_side_local else R.string.files_side_remote,
    )
    val selectedCount = uiState.selectedPaths.size
    val wide = LocalWideLayout.current
    val surface = MiuixTheme.colorScheme.surface
    val bodyBackdrop = if (LocalBlurActive.current) {
        rememberLayerBackdrop(backgroundColor = surface)
    } else {
        null
    }
    val segmentedBackdrop = rememberLayerBackdrop()
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scroll = MiuixScrollBehavior()
    val scrollState = scroll.state
    val onOverscroll: (Float) -> Unit = remember(scrollState) { { scrollState.overscrollOffset = it } }
    val localListState = rememberLazyListState()
    val remoteListState = rememberLazyListState()
    val activeListState = if (uiState.activePane == FilePaneId.Local) localListState else remoteListState
    LaunchedEffect(uiState.activePane) {
        scrollState.heightOffset = 0f
        scrollState.contentOffset = 0f
    }
    val onEntryLongPress: (FilePaneId, RemoteFileEntry) -> Unit = { pane, entry ->
        onActivatePane(pane)
        menuEntry = pane to entry
    }
    val moreAnchor = rememberGlassPopupAnchor()
    var moreExpanded by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppGlassTopBar(
                title = stringResource(R.string.action_file_manage),
                subtitle = if (selectedCount > 0) {
                    stringResource(R.string.files_title_selected_format, sideLabel, selectedCount)
                } else {
                    stringResource(R.string.files_title_count_format, sideLabel, active.entries.size)
                },
                onBack = onBackClick,
                expandable = !wide,
                scrollBehavior = scroll,
                isContentScrolled = activeListState.canScrollBackward,
                backdrop = bodyBackdrop,
                actions = {
                    if (transferring) {
                        TopBarAction(
                            icon = AppSymbols.Close,
                            contentDescription = stringResource(R.string.files_cancel_transfer_desc),
                            onClick = onCancelTransfer,
                        )
                    } else {
                        TopBarAction(
                            icon = AppSymbols.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            onClick = onRefreshClick,
                        )
                        GlassIconButton(
                            onClick = { moreExpanded = true },
                            modifier = Modifier.glassPopupAnchor(
                                moreAnchor,
                                cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                            ),
                        ) {
                            Icon(
                                imageVector = AppSymbols.More,
                                contentDescription = stringResource(R.string.files_more_actions),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                },
            )
        },
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (bodyBackdrop != null) {
                        Modifier.layerBackdrop(bodyBackdrop)
                    } else {
                        Modifier.background(surface)
                    },
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
                    .padding(start = LocalPageStartPadding.current)
                    .padding(inner)
                    .padding(bottom = maxOf(bottomPadding, bottomInset)),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(modifier = Modifier.widthIn(max = AppDimens.MaxContentWidth).fillMaxSize()) {
                    AnimatedVisibility(
                        visible = uiState.needsStoragePermission,
                        enter = fadeIn(FileMotion),
                        exit = fadeOut(tween(100)),
                    ) {
                        PermissionBanner(onRequestStoragePermission = onRequestStoragePermission)
                    }

                    AnimatedVisibility(
                        visible = transferring,
                        enter = fadeIn(FileMotion),
                        exit = fadeOut(tween(100)),
                    ) {
                        TransferProgress(status = uiState.operationStatus)
                    }

                    if (wide) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            PaneSection(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                paneId = FilePaneId.Local,
                                pane = uiState.local,
                                selectedPaths = uiState.selectedPaths.takeIf { uiState.activePane == FilePaneId.Local }.orEmpty(),
                                active = uiState.activePane == FilePaneId.Local,
                                enabled = !transferring,
                                listState = localListState,
                                scroll = scroll,
                                onOverscroll = onOverscroll,
                                onActivatePane = onActivatePane,
                                onPathClick = onPathClick,
                                onOpenEntry = onOpenEntry,
                                onSelectEntry = onSelectEntry,
                                onLongPressEntry = onEntryLongPress,
                                onNavigateUp = { onGoUpPane(FilePaneId.Local) },
                            )
                            PaneSection(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                paneId = FilePaneId.Remote,
                                pane = uiState.remote,
                                selectedPaths = uiState.selectedPaths.takeIf { uiState.activePane == FilePaneId.Remote }.orEmpty(),
                                active = uiState.activePane == FilePaneId.Remote,
                                enabled = !transferring,
                                listState = remoteListState,
                                scroll = scroll,
                                onOverscroll = onOverscroll,
                                onActivatePane = onActivatePane,
                                onPathClick = onPathClick,
                                onOpenEntry = onOpenEntry,
                                onSelectEntry = onSelectEntry,
                                onLongPressEntry = onEntryLongPress,
                                onNavigateUp = { onGoUpPane(FilePaneId.Remote) },
                            )
                        }
                    } else {
                        GlassSegmentedTabRow(
                            tabs = listOf(
                                stringResource(R.string.files_side_local),
                                stringResource(R.string.files_side_remote),
                            ),
                            selectedIndex = if (uiState.activePane == FilePaneId.Local) 0 else 1,
                            onSelect = { index ->
                                onActivatePane(if (index == 0) FilePaneId.Local else FilePaneId.Remote)
                            },
                            backdrop = segmentedBackdrop,
                            surfaceAlpha = 0f,
                            shadow = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = AppDimens.ScreenPadding, end = AppDimens.ScreenPadding, top = 4.dp),
                        )
                        PathBar(
                            path = active.path,
                            onClick = onPathClick,
                            modifier = Modifier.padding(
                                start = AppDimens.ScreenPadding,
                                end = AppDimens.ScreenPadding,
                                top = AppDimens.CompactGap,
                                bottom = 4.dp,
                            ),
                        )
                        FilePane(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            paneId = uiState.activePane,
                            pane = active,
                            selectedPaths = uiState.selectedPaths,
                            enabled = !transferring,
                            listState = activeListState,
                            scroll = scroll,
                            onOverscroll = onOverscroll,
                            onActivate = { onActivatePane(uiState.activePane) },
                            onOpenEntry = onOpenEntry,
                            onSelectEntry = onSelectEntry,
                            onLongPressEntry = onEntryLongPress,
                            onNavigateUp = { onGoUpPane(uiState.activePane) },
                        )
                    }

                    StatusFooter(status = uiState.operationStatus)
                }
            }
        }
    }

    val newFolderLabel = stringResource(R.string.files_new_folder_desc)
    val syncPathLabel = stringResource(R.string.files_sync_path_desc)
    val transferLabel = stringResource(R.string.files_transfer_selected)
    val deleteLabel = stringResource(R.string.files_delete_selected)
    val hasSelectedFiles = uiState.selectedFiles.isNotEmpty()
    val moreEntries = remember(
        newFolderLabel,
        syncPathLabel,
        transferLabel,
        deleteLabel,
        hasSelectedFiles,
        selectedCount,
        onNewFolderClick,
        onSyncClick,
        onTransferClick,
        onDeleteSelected,
    ) {
        DropdownEntry(buildList {
            add(DropdownItem(text = newFolderLabel, onClick = onNewFolderClick))
            add(DropdownItem(text = syncPathLabel, onClick = onSyncClick))
            if (hasSelectedFiles) {
                add(DropdownItem(text = transferLabel, onClick = onTransferClick))
            }
            if (selectedCount > 0) {
                add(DropdownItem(text = deleteLabel, onClick = onDeleteSelected))
            }
        })
    }
    AppRootOverlay("files-more-menu") {
        GlassIconDropdownMenu(
            show = moreExpanded && !transferring,
            onDismissRequest = { moreExpanded = false },
            anchor = moreAnchor,
            anchorContent = {
                Icon(
                    imageVector = AppSymbols.More,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
            },
            entry = moreEntries,
            backdrop = LocalPageBackdrop.current,
        )
    }
    }

    val actionDialog = rememberDialogMounted(menuEntry)
    if (actionDialog.mounted) {
        val selected = menuEntry ?: actionDialog.last
        if (selected != null) {
            val (pane, entry) = selected
            FileActionDialog(
                show = menuEntry != null,
                entry = entry,
                onDismiss = { menuEntry = null },
                onDismissFinished = actionDialog::finish,
                onTransfer = { menuEntry = null; onTransferEntry(pane, entry) },
                onRename = { menuEntry = null; onRenameEntry(pane, entry) },
                onDelete = { menuEntry = null; onDeleteEntry(pane, entry) },
                onCopyPath = {
                    copyFileText(context, entry.name, entry.path)
                    menuEntry = null
                },
                onCopyName = {
                    copyFileText(context, entry.name, entry.name)
                    menuEntry = null
                },
                onDetails = { menuEntry = null; detailsEntry = entry },
            )
        }
    }
    val detailsDialog = rememberDialogMounted(detailsEntry)
    if (detailsDialog.mounted) {
        val entry = detailsEntry ?: detailsDialog.last
        if (entry != null) {
            GlassOverlayDialog(
                show = detailsEntry != null,
                onDismissRequest = { detailsEntry = null },
                onDismissFinished = detailsDialog::finish,
                title = entry.name,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppDimens.FieldGap)) {
                    Text(
                        text = stringResource(R.string.files_path_label) + ": " + entry.path,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Text(
                        text = if (entry.isDirectory) stringResource(R.string.files_dir_meta) else formatBytes(entry.sizeBytes),
                        style = MiuixTheme.textStyles.body2,
                    )
                    GlassDialogButton(
                        onClick = { detailsEntry = null },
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
        }
    }
    DeleteConfirmDialog(
        label = uiState.pendingDeleteLabel,
        onDismiss = onCancelDelete,
        onConfirm = onConfirmDelete,
    )
    NewFolderDialog(
        visible = uiState.newFolderDialogVisible,
        onDismiss = onDismissNewFolder,
        onCreate = onCreateFolder,
    )
    RenameDialog(
        visible = uiState.renameDialogVisible,
        value = uiState.renameInput,
        error = uiState.renameError,
        onDismiss = onDismissRename,
        onValueChange = onRenameInputChanged,
        onConfirm = onConfirmRename,
    )
    JumpPathDialog(
        visible = uiState.jumpDialogVisible,
        value = uiState.jumpInput,
        error = uiState.jumpError,
        isRemote = uiState.activePane == FilePaneId.Remote,
        onDismiss = onDismissJump,
        onValueChange = onJumpInputChanged,
        onConfirm = onConfirmJump,
    )
}

/** One pane of the wide two-column layout: side heading, clickable path and file list. */
@Composable
private fun PaneSection(
    modifier: Modifier,
    paneId: FilePaneId,
    pane: FilePaneState,
    selectedPaths: Set<String>,
    active: Boolean,
    enabled: Boolean,
    listState: LazyListState,
    scroll: ScrollBehavior,
    onOverscroll: (Float) -> Unit,
    onActivatePane: (FilePaneId) -> Unit,
    onPathClick: () -> Unit,
    onOpenEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onSelectEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onLongPressEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onNavigateUp: () -> Unit,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (paneId == FilePaneId.Local) R.string.files_side_local else R.string.files_side_remote,
                ),
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.subtitle,
                color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackgroundVariant,
            )
            Text(
                text = stringResource(R.string.files_items_count, pane.entries.size),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        PathBar(
            path = pane.path,
            onClick = {
                if (!active) onActivatePane(paneId)
                onPathClick()
            },
            modifier = Modifier.padding(
                start = AppDimens.ScreenPadding,
                end = AppDimens.ScreenPadding,
                bottom = 4.dp,
            ),
        )
        FilePane(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            paneId = paneId,
            pane = pane,
            selectedPaths = selectedPaths,
            enabled = enabled,
            listState = listState,
            scroll = scroll,
            onOverscroll = onOverscroll,
            onActivate = { onActivatePane(paneId) },
            onOpenEntry = onOpenEntry,
            onSelectEntry = onSelectEntry,
            onLongPressEntry = onLongPressEntry,
            onNavigateUp = onNavigateUp,
        )
    }
}

/** Clickable path bar that opens the jump-to-path dialog for its pane. */
@Composable
private fun PathBar(
    path: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = AppSymbols.Folder,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MiuixTheme.colorScheme.primary,
            )
            Text(
                text = shortPath(path),
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = AppSymbols.ChevronForward,
                contentDescription = stringResource(R.string.files_path_label),
                modifier = Modifier.size(18.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

private fun copyFileText(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, R.string.files_copied, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun TransferProgress(status: OperationStatus) {
    if (status !is OperationStatus.Running) return
    if (status.progress == null) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
        )
    } else {
        LinearProgressIndicator(
            progress = status.progress.coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
        )
    }
}

@Composable
private fun StatusFooter(status: OperationStatus) {
    val visible = status is OperationStatus.Running ||
        status is OperationStatus.Failed ||
        status is OperationStatus.Success
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(FileMotion),
        exit = fadeOut(tween(120)),
    ) {
        val text = when (status) {
            is OperationStatus.Running -> status.text
            is OperationStatus.Failed -> stringResource(R.string.device_status_error_format, status.text, status.suggestion)
            is OperationStatus.Success -> status.text
            OperationStatus.Idle -> ""
        }
        val color = when (status) {
            is OperationStatus.Failed -> MiuixTheme.colorScheme.error
            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        }
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.ScreenPadding + 4.dp, vertical = 6.dp),
            style = MiuixTheme.textStyles.footnote2,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PermissionBanner(onRequestStoragePermission: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.ScreenPadding, vertical = 6.dp)
            .squircleBackground(
                color = MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                cornerRadius = 16.dp,
            )
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.files_permission_required),
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onErrorContainer,
        )
        InlineTextAction(
            text = stringResource(R.string.action_authorize),
            onClick = onRequestStoragePermission,
            color = MiuixTheme.colorScheme.onErrorContainer,
            disabledColor = MiuixTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun FilePane(
    modifier: Modifier = Modifier,
    paneId: FilePaneId,
    pane: FilePaneState,
    selectedPaths: Set<String>,
    enabled: Boolean,
    listState: LazyListState,
    scroll: ScrollBehavior,
    onOverscroll: (Float) -> Unit,
    onActivate: () -> Unit,
    onOpenEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onSelectEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onLongPressEntry: (FilePaneId, RemoteFileEntry) -> Unit,
    onNavigateUp: () -> Unit,
) {
    val emptyText = pane.error ?: stringResource(R.string.files_empty_dir)
    Box(modifier = modifier) {
        when {
            pane.loading && pane.entries.isEmpty() -> {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(26.dp)
                        .align(Alignment.Center),
                    strokeWidth = 2.dp,
                )
            }
            pane.entries.isEmpty() && !pane.canGoUp -> {
                EmptyState(
                    title = emptyText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppDimens.CardInsidePadding),
                    icon = if (pane.error != null) AppSymbols.Error else AppSymbols.Folder,
                )
            }
            else -> {
                val hasUp = pane.canGoUp
                val hasEmptyHint = pane.entries.isEmpty()
                val segmentCount = pane.entries.size + (if (hasUp) 1 else 0) + (if (hasEmptyHint) 1 else 0)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .nestedScroll(scroll.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = AppDimens.ScreenPadding,
                        end = AppDimens.ScreenPadding,
                        top = 4.dp,
                        bottom = AppDimens.ScreenPadding,
                    ),
                    overscrollEffect = null,
                ) {
                    if (hasUp) {
                        item(key = "$paneId-up", contentType = "up") {
                            CardSegment(isFirst = true, isLast = segmentCount == 1) {
                                NavigateUpRow(enabled = enabled, onClick = onNavigateUp)
                            }
                        }
                    }
                    if (hasEmptyHint) {
                        item(key = "$paneId-empty", contentType = "empty") {
                            CardSegment(isFirst = !hasUp, isLast = true) {
                                Text(
                                    text = emptyText,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (pane.error != null) {
                                        MiuixTheme.colorScheme.error
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                )
                            }
                        }
                    } else {
                        pane.entries.forEachIndexed { index, entry ->
                            val segmentIndex = index + if (hasUp) 1 else 0
                            item(key = entry.path, contentType = if (entry.isDirectory) "dir" else "file") {
                                CardSegment(
                                    isFirst = segmentIndex == 0,
                                    isLast = segmentIndex == segmentCount - 1,
                                ) {
                                    FileRow(
                                        entry = entry,
                                        selected = entry.path in selectedPaths,
                                        enabled = enabled,
                                        onClick = {
                                            onActivate()
                                            if (entry.isDirectory) onOpenEntry(paneId, entry)
                                            else onSelectEntry(paneId, entry)
                                        },
                                        onLongClick = { onLongPressEntry(paneId, entry) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (pane.loading && pane.entries.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun NavigateUpRow(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = AppSymbols.Folder,
            contentDescription = null,
            modifier = Modifier.size(RowIconSize),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = stringResource(R.string.files_parent_dir),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun FileRow(
    entry: RemoteFileEntry,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val folderLabel = stringResource(R.string.files_dir_meta)
    val meta = remember(entry.isDirectory, entry.sizeBytes, folderLabel) {
        if (entry.isDirectory) folderLabel else formatBytes(entry.sizeBytes)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected }
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (entry.isDirectory) AppSymbols.Folder else AppSymbols.File,
            contentDescription = null,
            modifier = Modifier.size(RowIconSize),
            tint = if (entry.isDirectory) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.name,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = AppSymbols.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FileActionDialog(
    show: Boolean,
    entry: RemoteFileEntry,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onTransfer: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onCopyPath: () -> Unit,
    onCopyName: () -> Unit,
    onDetails: () -> Unit,
) {
    GlassOverlayDialog(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        title = entry.name,
    ) {
        Column {
            if (!entry.isDirectory) FileAction(stringResource(R.string.files_transfer_to_other_desc), onTransfer)
            FileAction(stringResource(R.string.action_rename), onRename)
            FileAction(stringResource(R.string.files_copy_name), onCopyName)
            FileAction(stringResource(R.string.files_copy_path), onCopyPath)
            FileAction(stringResource(R.string.files_details), onDetails)
            FileAction(stringResource(R.string.action_delete), onDelete, destructive = true)
        }
    }
}

@Composable
private fun FileAction(label: String, onClick: () -> Unit, destructive: Boolean = false) {
    BasicComponent(
        modifier = Modifier.fillMaxWidth().squircleClip(AppDimens.ControlRadius),
        insideMargin = PaddingValues(vertical = 12.dp),
        onClick = onClick,
    ) {
        Text(label, style = MiuixTheme.textStyles.main, color = if (destructive) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DialogActions(onDismiss: () -> Unit, onConfirm: () -> Unit, confirmLabel: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.action_cancel), style = MiuixTheme.textStyles.button)
        }
        GlassDialogButton(
            onClick = onConfirm,
            role = GlassDialogButtonRole.Primary,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = confirmLabel,
                style = MiuixTheme.textStyles.button,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DeleteConfirmDialog(label: String?, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val host = rememberDialogMounted(label)
    if (!host.mounted) return
    val current = label ?: host.last ?: return
    AppDialog(
        show = label != null,
        onDismissRequest = onDismiss,
        onDismissFinished = host::finish,
        title = stringResource(R.string.files_delete_title_format, current),
        summary = stringResource(R.string.files_delete_confirm_message),
        confirmText = stringResource(R.string.action_delete),
        onConfirm = onConfirm,
    )
}

@Composable
private fun RenameDialog(visible: Boolean, value: String, error: String?, onDismiss: () -> Unit, onValueChange: (String) -> Unit, onConfirm: () -> Unit) {
    val host = rememberDialogMounted(visible.takeIf { it })
    if (!host.mounted) return
    GlassOverlayDialog(
        show = visible,
        onDismissRequest = onDismiss,
        onDismissFinished = host::finish,
        title = stringResource(R.string.action_rename),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassInputField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(), label = stringResource(R.string.files_new_name_label))
            error?.let { Text(it, color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1) }
            DialogActions(onDismiss, onConfirm, stringResource(R.string.action_confirm))
        }
    }
}

@Composable
private fun NewFolderDialog(visible: Boolean, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    val host = rememberDialogMounted(visible.takeIf { it })
    if (!host.mounted) return
    var name by remember { mutableStateOf("") }
    GlassOverlayDialog(
        show = visible,
        onDismissRequest = onDismiss,
        onDismissFinished = host::finish,
        title = stringResource(R.string.files_new_folder_desc),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassInputField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), label = stringResource(R.string.files_folder_name_label))
            DialogActions(onDismiss, { onCreate(name) }, stringResource(R.string.action_create))
        }
    }
}

@Composable
private fun JumpPathDialog(visible: Boolean, value: String, error: String?, isRemote: Boolean, onDismiss: () -> Unit, onValueChange: (String) -> Unit, onConfirm: () -> Unit) {
    val host = rememberDialogMounted(visible.takeIf { it })
    if (!host.mounted) return
    GlassOverlayDialog(
        show = visible,
        onDismissRequest = onDismiss,
        onDismissFinished = host::finish,
        title = stringResource(if (isRemote) R.string.files_jump_remote_title else R.string.files_jump_local_title),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassInputField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(), label = stringResource(R.string.files_path_label))
            error?.let { Text(it, color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1) }
            DialogActions(onDismiss, onConfirm, stringResource(R.string.action_confirm))
        }
    }
}

private fun shortPath(path: String): String {
    val trimmed = path.trimEnd('/', '\\')
    if (trimmed.length <= 32) return trimmed.ifBlank { "/" }
    return "…" + trimmed.takeLast(31)
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}

@Preview(name = "文件管理", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun FileManagerContentPreview() {
    AdbManagerTheme {
        FileManagerContent(
            uiState = FileTransferUiState(
                local = FilePaneState(
                    path = "/sdcard/Download",
                    entries = listOf(
                        RemoteFileEntry("DCIM", "/sdcard/Download/DCIM", true, 0L),
                        RemoteFileEntry("notes.txt", "/sdcard/Download/notes.txt", false, 2048L),
                    ),
                ),
                remote = FilePaneState(
                    path = "/sdcard/Download",
                    entries = listOf(
                        RemoteFileEntry("demo.apk", "/sdcard/Download/demo.apk", false, 12_400_000L),
                        RemoteFileEntry("Movies", "/sdcard/Download/Movies", true, 0L),
                    ),
                ),
                activePane = FilePaneId.Local,
                selectedPaths = setOf("/sdcard/Download/notes.txt"),
            ),
            onBackClick = {},
            onRefreshClick = {},
            onGoUpPane = {},
            onSyncClick = {},
            onTransferClick = {},
            onCancelTransfer = {},
            onNewFolderClick = {},
            onRenameEntry = { _, _ -> },
            onTransferEntry = { _, _ -> },
            onDeleteSelected = {},
            onPathClick = {},
            onActivatePane = {},
            onOpenEntry = { _, _ -> },
            onSelectEntry = { _, _ -> },
            onDeleteEntry = { _, _ -> },
            onCancelDelete = {},
            onConfirmDelete = {},
            onDismissNewFolder = {},
            onCreateFolder = {},
            onDismissRename = {},
            onRenameInputChanged = {},
            onConfirmRename = {},
            onDismissJump = {},
            onJumpInputChanged = {},
            onConfirmJump = {},
            onRequestStoragePermission = {},
        )
    }
}

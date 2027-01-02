package com.sky22333.skyadb.ui.files

import android.os.ParcelFileDescriptor
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.sky22333.skyadb.launchMainActivity
import com.sky22333.skyadb.MainActivity
import com.sky22333.skyadb.R
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.model.RemoteFileEntry
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.basic.Scaffold

@RunWith(AndroidJUnit4::class)
class FileActionsUiTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun longPressShowsActionsForTheActualEntryAndFolderHasNoTransfer() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        launchMainActivity()
        var activity: MainActivity? = null
        withTimeout(10_000) {
            while (activity == null) {
                instrumentation.runOnMainSync {
                    activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<MainActivity>().firstOrNull()
                }
                if (activity == null) delay(50)
            }
        }
        val resumed = requireNotNull(activity)
        val file = RemoteFileEntry("test-file.txt", "/sdcard/Download/test-file.txt", false, 42)
        val folder = RemoteFileEntry("test-folder", "/sdcard/Download/test-folder", true, 0)
        var renamed: RemoteFileEntry? = null
        var newFolder = false
        var batchTransfer = false
        instrumentation.runOnMainSync {
            resumed.setContent {
                AdbManagerTheme {
                    Scaffold {
                        FileManagerContent(
                            uiState = FileTransferUiState(local = FilePaneState("/sdcard/Download", listOf(file, folder)), selectedPaths = setOf(file.path)),
                            onBackClick = {}, onRefreshClick = {}, onGoUpPane = {}, onSyncClick = {},
                            onTransferClick = { batchTransfer = true }, onCancelTransfer = {}, onNewFolderClick = { newFolder = true },
                            onRenameEntry = { _, entry -> renamed = entry }, onTransferEntry = { _, _ -> }, onDeleteSelected = {},
                            onPathClick = {}, onActivatePane = {}, onOpenEntry = { _, _ -> }, onSelectEntry = { _, _ -> },
                            onDeleteEntry = { _, _ -> }, onCancelDelete = {}, onConfirmDelete = {},
                            onDismissNewFolder = {}, onCreateFolder = {}, onDismissRename = {}, onRenameInputChanged = {},
                            onConfirmRename = {}, onDismissJump = {}, onJumpInputChanged = {}, onConfirmJump = {}, onRequestStoragePermission = {},
                        )
                    }
                }
            }
        }
        try {
            compose.onNodeWithText(file.name).performTouchInput { longClick() }
            compose.onNodeWithText(appString(R.string.files_copy_path)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.files_details)).assertIsDisplayed().performClick()
            compose.onNodeWithText(file.path, substring = true).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_confirm)).performClick()
            compose.onNodeWithText(file.name).performTouchInput { longClick() }
            compose.onNodeWithText(appString(R.string.action_rename)).performClick()
            compose.waitForIdle()
            assertEquals(file, renamed)
            compose.onNodeWithText(folder.name).performTouchInput { longClick() }
            compose.onNodeWithText(appString(R.string.files_transfer_to_other_desc)).assertDoesNotExist()
            val copyName = appString(R.string.files_copy_name)
            compose.onNodeWithText(copyName).assertIsDisplayed()
            compose.waitForIdle()
            instrumentation.uiAutomation.executeShellCommand("input keyevent KEYCODE_BACK").close()
            compose.waitUntil(5_000) { compose.onAllNodesWithText(copyName).fetchSemanticsNodes().isEmpty() }
            compose.onNodeWithContentDescription(appString(R.string.files_more_actions)).performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.files_new_folder_desc)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(appString(R.string.files_new_folder_desc)).performClick()
            compose.waitForIdle()
            assertEquals(true, newFolder)
            compose.onNodeWithContentDescription(appString(R.string.files_more_actions)).performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.files_transfer_selected)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(appString(R.string.files_transfer_selected)).performClick()
            compose.waitForIdle()
            assertEquals(true, batchTransfer)
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }

    @Test fun dialogsConfirmRenameDeleteAndNewFolder() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        launchMainActivity()
        var activity: MainActivity? = null
        withTimeout(10_000) {
            while (activity == null) {
                instrumentation.runOnMainSync {
                    activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<MainActivity>().firstOrNull()
                }
                if (activity == null) delay(50)
            }
        }
        val resumed = requireNotNull(activity)
        val file = RemoteFileEntry("test-file.txt", "/sdcard/Download/test-file.txt", false, 42)
        var state by mutableStateOf(
            FileTransferUiState(local = FilePaneState("/sdcard/Download", listOf(file))),
        )
        var renamedEntry: RemoteFileEntry? = null
        var renameConfirmed: String? = null
        var deleteConfirmed = false
        var createdFolder: String? = null
        instrumentation.runOnMainSync {
            resumed.setContent {
                AdbManagerTheme {
                    Scaffold {
                        FileManagerContent(
                            uiState = state,
                            onBackClick = {},
                            onRefreshClick = {},
                            onGoUpPane = {},
                            onSyncClick = {},
                            onTransferClick = {},
                            onCancelTransfer = {},
                            onNewFolderClick = { state = state.copy(newFolderDialogVisible = true) },
                            onRenameEntry = { _, entry ->
                                renamedEntry = entry
                                state = state.copy(renameDialogVisible = true, renameInput = entry.name, renameError = null)
                            },
                            onTransferEntry = { _, _ -> },
                            onDeleteSelected = {},
                            onPathClick = {},
                            onActivatePane = {},
                            onOpenEntry = { _, _ -> },
                            onSelectEntry = { _, _ -> },
                            onDeleteEntry = { _, entry -> state = state.copy(pendingDeletePaths = setOf(entry.path)) },
                            onCancelDelete = { state = state.copy(pendingDeletePaths = emptySet()) },
                            onConfirmDelete = {
                                deleteConfirmed = true
                                state = state.copy(pendingDeletePaths = emptySet())
                            },
                            onDismissNewFolder = { state = state.copy(newFolderDialogVisible = false) },
                            onCreateFolder = { name ->
                                createdFolder = name
                                state = state.copy(newFolderDialogVisible = false)
                            },
                            onDismissRename = { state = state.copy(renameDialogVisible = false) },
                            onRenameInputChanged = { state = state.copy(renameInput = it) },
                            onConfirmRename = {
                                renameConfirmed = state.renameInput
                                state = state.copy(renameDialogVisible = false)
                            },
                            onDismissJump = { state = state.copy(jumpDialogVisible = false) },
                            onJumpInputChanged = { state = state.copy(jumpInput = it) },
                            onConfirmJump = { state = state.copy(jumpDialogVisible = false) },
                            onRequestStoragePermission = {},
                        )
                    }
                }
            }
        }
        try {
            compose.onNodeWithText(file.name).performTouchInput { longClick() }
            compose.onNodeWithText(appString(R.string.action_rename)).performClick()
            compose.waitUntil(5_000) {
                renamedEntry == file &&
                    compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasSetTextAction()).performTextReplacement("renamed.txt")
            compose.onNodeWithText(appString(R.string.action_confirm)).performClick()
            compose.waitUntil(5_000) { renameConfirmed == "renamed.txt" }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.action_rename)).fetchSemanticsNodes().isEmpty()
            }

            compose.onNodeWithText(file.name).performTouchInput { longClick() }
            compose.onNodeWithText(appString(R.string.action_delete)).performClick()
            val deleteTitle = appString(R.string.files_delete_title_format, file.name)
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(deleteTitle).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodesWithText(appString(R.string.action_delete)).onLast().performClick()
            compose.waitUntil(5_000) { deleteConfirmed }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(deleteTitle).fetchSemanticsNodes().isEmpty()
            }

            compose.onNodeWithContentDescription(appString(R.string.files_more_actions)).performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.files_new_folder_desc)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(appString(R.string.files_new_folder_desc)).performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasSetTextAction()).performTextInput("newdir")
            compose.onNodeWithText(appString(R.string.action_create)).performClick()
            compose.waitUntil(5_000) { createdFolder == "newdir" }
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }
}

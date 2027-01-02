package com.sky22333.skyadb.ui.logs

import android.os.ParcelFileDescriptor
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.sky22333.skyadb.launchMainActivity
import com.sky22333.skyadb.AppServices
import com.sky22333.skyadb.MainActivity
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.model.AdbOperationResult
import com.sky22333.skyadb.model.ShellCommandResult
import com.sky22333.skyadb.repository.AdbRepository
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SystemLogUiTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun filtersRemainUsableAndLogsAreVisible() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        launchMainActivity()
        var activity: MainActivity? = null
        withTimeout(10_000) {
            while (activity == null) {
                instrumentation.runOnMainSync {
                    activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                        .filterIsInstance<MainActivity>().firstOrNull()
                }
                if (activity == null) delay(50)
            }
        }
        val resumed = requireNotNull(activity)
        instrumentation.runOnMainSync {
            resumed.setContent {
                var state by remember { mutableStateOf(SystemLogUiState(logs = listOf("01 I first log", "02 E second log", "03 W third log"))) }
                AdbManagerTheme {
                    SystemLogContent(
                        uiState = state, onBackClick = {}, onRefreshClick = {}, onClearClick = {}, onCopyClick = {},
                        onQueryChanged = { state = state.copy(query = it) },
                        onLevelSelected = { state = state.copy(level = it) },
                        onLineLimitSelected = { state = state.copy(lineLimit = it) },
                    )
                }
            }
        }
        try {
            compose.onNodeWithText("01 I first log").assertIsDisplayed()
            compose.onNodeWithText("100").performClick().assertIsSelected()
            compose.onNodeWithText("E").performClick().assertIsSelected()
            compose.onNodeWithText("02 E second log").assertIsDisplayed()
            compose.onNodeWithText("01 I first log").assertDoesNotExist()
            compose.onNode(hasSetTextAction()).performTextInput("missing")
            compose.onNodeWithText("02 E second log").assertDoesNotExist()
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }

    @Test
    fun connectedReadLoadsAndFiltersLogsThroughRepository() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        launchMainActivity()
        var activity: MainActivity? = null
        withTimeout(10_000) {
            while (activity == null) {
                instrumentation.runOnMainSync {
                    activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                        .filterIsInstance<MainActivity>().firstOrNull()
                }
                if (activity == null) delay(50)
            }
        }
        val resumed = requireNotNull(activity)
        val commands = mutableListOf<String>()
        val infoLine = "01-02 12:00:00.000  100  100 I ActivityManager: boot finished"
        val errorLine = "01-02 12:00:01.000  100  100 E AndroidRuntime: test failure line"
        val repository = object : AdbRepository by AppServices.adbRepository {
            override suspend fun runShell(
                command: String,
                timeoutMillis: Long?,
            ): AdbOperationResult<ShellCommandResult> {
                commands += command
                return AdbOperationResult.Success(
                    ShellCommandResult(command, listOf(infoLine, errorLine).joinToString("\n"), "", 0),
                )
            }
        }
        val viewModel = SystemLogViewModel(repository)
        instrumentation.runOnMainSync {
            resumed.setContent {
                AdbManagerTheme { SystemLogScreen(onBackClick = {}, viewModel = viewModel) }
            }
        }
        try {
            compose.waitUntil(5_000) {
                compose.onAllNodesWithContentDescription(appString(com.sky22333.skyadb.R.string.syslog_refresh_desc))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription(appString(com.sky22333.skyadb.R.string.syslog_refresh_desc)).performClick()
            compose.waitUntil(10_000) { commands.isNotEmpty() && viewModel.uiState.value.logs.size == 2 }
            assertTrue(commands.single().startsWith("logcat -d -t "))
            compose.waitForIdle()
            compose.onNodeWithText(errorLine).assertIsDisplayed()
            compose.onNodeWithText("E").performClick()
            compose.waitForIdle()
            compose.onNodeWithText(errorLine).assertIsDisplayed()
            compose.onNodeWithText(infoLine).assertDoesNotExist()
            assertEquals(1, commands.size)
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }
}

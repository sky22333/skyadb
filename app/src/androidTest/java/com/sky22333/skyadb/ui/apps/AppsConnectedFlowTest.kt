package com.sky22333.skyadb.ui.apps

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.sky22333.skyadb.AppServices
import com.sky22333.skyadb.MainActivity
import com.sky22333.skyadb.R
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.launchMainActivity
import com.sky22333.skyadb.model.AdbOperationResult
import com.sky22333.skyadb.model.AppInfo
import com.sky22333.skyadb.repository.AdbRepository
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.basic.Scaffold

/**
 * Drives the connected apps screen through [AppsViewModel] and a fake repository: the anchored
 * action menu launches an app and the confirmation dialog uninstalls it via repository calls.
 */
@RunWith(AndroidJUnit4::class)
class AppsConnectedFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun appMenuLaunchAndUninstallReachRepository() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        launchMainActivity()
        var activity: MainActivity? = null
        withTimeout(10_000) {
            while (activity == null) {
                instrumentation.runOnMainSync {
                    activity = ActivityLifecycleMonitorRegistry.getInstance()
                        .getActivitiesInStage(Stage.RESUMED)
                        .filterIsInstance<MainActivity>()
                        .firstOrNull()
                }
                if (activity == null) delay(50)
            }
        }
        val resumed = requireNotNull(activity)
        val apps = listOf(
            AppInfo("com.example.player", "Example Player", isSystem = false, enabled = true),
            AppInfo("com.example.notes", "Example Notes", isSystem = false, enabled = true),
        )
        val launched = mutableListOf<String>()
        val uninstalled = mutableListOf<String>()
        val repository = object : AdbRepository by AppServices.adbRepository {
            override suspend fun listPackages(): AdbOperationResult<List<AppInfo>> =
                AdbOperationResult.Success(apps)
            override suspend fun launchApp(packageName: String): AdbOperationResult<Unit> {
                launched += packageName
                return AdbOperationResult.Success(Unit)
            }
            override suspend fun uninstall(packageName: String): AdbOperationResult<Unit> {
                uninstalled += packageName
                return AdbOperationResult.Success(Unit)
            }
        }
        val viewModel = AppsViewModel(adbRepository = repository)
        instrumentation.runOnMainSync {
            resumed.setContent {
                AdbManagerTheme { Scaffold { AppsScreen(onBackClick = {}, viewModel = viewModel) } }
            }
        }
        try {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Example Player").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodesWithContentDescription(appString(R.string.apps_action_menu_desc))
                .onFirst().performClick()
            compose.waitForIdle()
            compose.onNodeWithText(appString(R.string.action_launch)).performClick()
            compose.waitUntil(5_000) { launched == listOf("com.example.player") }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.action_launch)).fetchSemanticsNodes().isEmpty()
            }
            compose.waitForIdle()
            compose.onAllNodesWithContentDescription(appString(R.string.apps_action_menu_desc))
                .onFirst().performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.action_uninstall)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(appString(R.string.action_uninstall)).performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.apps_confirm_uninstall_title))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(appString(R.string.action_uninstall)).performClick()
            compose.waitUntil(10_000) { uninstalled == listOf("com.example.player") }
            assertEquals(listOf("com.example.player"), launched)
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }
}

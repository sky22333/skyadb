package com.sky22333.skyadb.ui.apps

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.sky22333.skyadb.MainActivity
import com.sky22333.skyadb.R
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.model.AppInfo
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.basic.Scaffold

/**
 * Drives the connected app list end to end: opens the anchored glass action menu hosted by the
 * page, runs Export, then confirms an uninstall through the pending-action dialog.
 */
@RunWith(AndroidJUnit4::class)
class AppsContentMenuTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun pageHostedMenuRunsExportAndConfirmedUninstall() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand("am start -n com.sky22333.skyadb/.MainActivity"),
        ).use { it.readBytes() }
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
        val state = mutableStateOf(
            AppsUiState(
                apps = listOf(
                    AppInfo("com.example.player", "Example Player", isSystem = false, enabled = true),
                    AppInfo("com.example.notes", "Example Notes", isSystem = false, enabled = true),
                ),
            ),
        )
        val exported = mutableListOf<String>()
        var uninstallRequests = 0
        var confirms = 0
        instrumentation.runOnMainSync {
            resumed.setContent {
                AdbManagerTheme {
                    Scaffold {
                        AppsContent(
                            uiState = state.value,
                            onBackClick = {},
                            onQueryChanged = {},
                            onFilterChanged = {},
                            onRefreshClick = {},
                            loadIcon = { null },
                            onLaunchClick = {},
                            onStopClick = {},
                            onSetEnabledClick = { _, _ -> },
                            onExportClick = { exported += it },
                            onUninstallClick = { pkg ->
                                uninstallRequests++
                                state.value = state.value.copy(pendingAction = AppPendingAction.Uninstall(pkg))
                            },
                            onCancelPendingAction = { state.value = state.value.copy(pendingAction = null) },
                            onConfirmPendingAction = {
                                confirms++
                                state.value = state.value.copy(pendingAction = null)
                            },
                        )
                    }
                }
            }
        }
        try {
            compose.waitUntil(5_000) {
                compose.onAllNodesWithContentDescription(appString(R.string.apps_action_menu_desc))
                    .fetchSemanticsNodes().size == 2
            }
            compose.onNodeWithText("Example Player").assertIsDisplayed()
            compose.onAllNodesWithContentDescription(appString(R.string.apps_action_menu_desc)).onFirst().performClick()
            compose.waitForIdle()
            compose.onNodeWithText(appString(R.string.action_launch)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_stop)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_freeze)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_uninstall)).assertIsDisplayed()
            val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "ui-verify").apply { mkdirs() }
            File(dir, "apps-action-menu.png").outputStream().use {
                instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            compose.onNodeWithText(appString(R.string.action_export)).performClick()
            compose.waitForIdle()
            assertEquals(listOf("com.example.player"), exported)

            compose.onAllNodesWithContentDescription(appString(R.string.apps_action_menu_desc)).onLast().performClick()
            compose.waitForIdle()
            compose.onNodeWithText(appString(R.string.action_uninstall)).performClick()
            compose.waitForIdle()
            compose.onNodeWithText(appString(R.string.apps_confirm_uninstall_title)).assertIsDisplayed()
            File(dir, "apps-uninstall-confirm.png").outputStream().use {
                instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            compose.onNodeWithText(appString(R.string.action_uninstall)).performClick()
            compose.waitForIdle()
            assertEquals(1, uninstallRequests)
            assertEquals(1, confirms)
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }
}

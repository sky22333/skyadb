package com.sky22333.skyadb.ui.home

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.sky22333.skyadb.launchMainActivity
import com.sky22333.skyadb.MainActivity
import com.sky22333.skyadb.R
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.model.AdbDevice
import com.sky22333.skyadb.model.ConnectionState
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.basic.Scaffold

/**
 * Renders the real [HomeContent] on the device with a connected and a disconnected state so the
 * connected hero, the glass disconnect capsule, the 2x2 quick-action tiles and the pairing /
 * discovery entry points are exercised without a live ADB session.
 */
@RunWith(AndroidJUnit4::class)
class HomeContentTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun launchActivity(): MainActivity = runBlocking {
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
        requireNotNull(activity)
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "ui-verify").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun connectedHomeShowsDisconnectAndQuickTiles() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val activity = launchActivity()
        val state = mutableStateOf(
            HomeUiState(
                endpoint = "192.168.1.20:5555",
                connectEnabled = true,
                canDisconnect = true,
                recentDevices = listOf(
                    AdbDevice("test-id", "Test TV", "192.168.1.20", 5555, ConnectionState.Connected),
                ),
            ),
        )
        val clicks = mutableListOf<String>()
        instrumentation.runOnMainSync {
            activity.setContent {
                AdbManagerTheme {
                    Scaffold {
                        HomeContent(
                            uiState = state.value,
                            onFilesClick = { clicks += "files" },
                            onAppsClick = { clicks += "apps" },
                            onScreenshotClick = { clicks += "screenshot" },
                            onShellClick = { clicks += "shell" },
                            onDisconnectClick = { clicks += "disconnect" },
                            onConnectClick = { clicks += "connect" },
                        )
                    }
                }
            }
        }
        try {
            compose.onAllNodesWithText("Test TV").onFirst().assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_disconnect)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_file_manage)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_apps)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.nav_screenshot)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.nav_shell)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.home_pair_action)).assertDoesNotExist()
            compose.onNodeWithText(appString(R.string.action_connect)).assertDoesNotExist()
            // The connected device owns the hero card and is excluded from the history group.
            assertEquals(1, compose.onAllNodesWithText("Test TV").fetchSemanticsNodes().size)
            compose.onNodeWithText(appString(R.string.home_recent_devices_title)).assertDoesNotExist()

            // Quick actions keep the 2x2 rhythm: two columns, then a second row below.
            val files = compose.onNodeWithText(appString(R.string.action_file_manage)).fetchSemanticsNode().boundsInRoot
            val apps = compose.onNodeWithText(appString(R.string.action_apps)).fetchSemanticsNode().boundsInRoot
            val screenshot = compose.onNodeWithText(appString(R.string.nav_screenshot)).fetchSemanticsNode().boundsInRoot
            val shell = compose.onNodeWithText(appString(R.string.nav_shell)).fetchSemanticsNode().boundsInRoot
            assertTrue("apps tile should sit right of files tile", apps.left >= files.right - 1f)
            assertTrue("screenshot tile should sit below files tile", screenshot.top >= files.bottom - 1f)
            assertTrue("shell tile should sit right of screenshot tile", shell.left >= screenshot.right - 1f)
            capture("home-connected")

            compose.onNodeWithText(appString(R.string.action_file_manage)).performClick()
            compose.onNodeWithText(appString(R.string.action_apps)).performClick()
            compose.onNodeWithText(appString(R.string.nav_screenshot)).performClick()
            compose.onNodeWithText(appString(R.string.nav_shell)).performClick()
            compose.onNodeWithText(appString(R.string.action_disconnect)).performClick()
            compose.waitForIdle()
            assertEquals(listOf("files", "apps", "screenshot", "shell", "disconnect"), clicks)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Test
    fun disconnectedHomeShowsManualPairingAndDiscovery() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val activity = launchActivity()
        val clicks = mutableListOf<String>()
        instrumentation.runOnMainSync {
            activity.setContent {
                AdbManagerTheme {
                    Scaffold {
                        HomeContent(
                            uiState = HomeUiState(endpoint = "192.168.1.20:5555", connectEnabled = true),
                            onPairingClick = { clicks += "pair" },
                            onDiscoveryClick = { clicks += "discover" },
                            onConnectClick = { clicks += "connect" },
                        )
                    }
                }
            }
        }
        try {
            compose.onNodeWithText(appString(R.string.action_connect)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.home_pair_action)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.home_discover_action)).assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_disconnect)).assertDoesNotExist()
            capture("home-disconnected")
            compose.onNodeWithText(appString(R.string.home_pair_action)).performClick()
            compose.onNodeWithText(appString(R.string.home_discover_action)).performClick()
            compose.waitForIdle()
            assertEquals(listOf("pair", "discover"), clicks)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}

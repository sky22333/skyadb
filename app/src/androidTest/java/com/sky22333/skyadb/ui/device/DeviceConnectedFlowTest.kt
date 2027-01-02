package com.sky22333.skyadb.ui.device

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.sky22333.skyadb.AppServices
import com.sky22333.skyadb.MainActivity
import com.sky22333.skyadb.R
import com.sky22333.skyadb.adb.AdbSessionKind
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.launchMainActivity
import com.sky22333.skyadb.model.AdbDevice
import com.sky22333.skyadb.model.AdbOperationResult
import com.sky22333.skyadb.model.ConnectionState
import com.sky22333.skyadb.model.DeviceInfo
import com.sky22333.skyadb.model.RebootMode
import com.sky22333.skyadb.repository.AdbRepository
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.basic.Scaffold

/**
 * Drives the full connected device page through [DeviceViewModel] and a fake repository so the
 * device-info dialog and restart menu run end to end without a live ADB target.
 */
@RunWith(AndroidJUnit4::class)
class DeviceConnectedFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun connectedDeviceShowsInfoAndRebootsThroughRepository() = runBlocking {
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
        val device = AdbDevice(
            id = "device-1",
            name = "Test TV",
            host = "192.168.1.20",
            port = 5555,
            connectionState = ConnectionState.Connected,
        )
        val info = DeviceInfo(
            brand = "TestBrand",
            manufacturer = "TestMaker",
            model = "TestModel",
            device = "testdev",
            androidVersion = "16",
            sdk = "36",
            abi = "arm64-v8a",
            buildId = "BUILD-1",
            securityPatch = "2027-01-01",
            resolution = "1080x2400",
            battery = "87%",
        )
        val reboots = mutableListOf<Pair<RebootMode, String>>()
        val repository = object : AdbRepository by AppServices.adbRepository {
            override val recentDevices: Flow<List<AdbDevice>> = MutableStateFlow(listOf(device))
            override val selectedDeviceInfo: Flow<DeviceInfo> = MutableStateFlow(info)
            override fun sessionKind(): AdbSessionKind = AdbSessionKind.Wifi
            override suspend fun reboot(mode: RebootMode, deviceId: String): AdbOperationResult<String> {
                reboots += mode to deviceId
                return AdbOperationResult.Success("ok")
            }
        }
        val viewModel = DeviceViewModel(repository)
        instrumentation.runOnMainSync {
            resumed.setContent {
                AdbManagerTheme { Scaffold { DeviceScreen(viewModel = viewModel) } }
            }
        }
        try {
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(device.name).fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            compose.onNodeWithText(device.name).performClick()
            compose.waitForIdle()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("TestMaker").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("TestMaker").assertIsDisplayed()
            compose.onNodeWithText("TestModel").assertIsDisplayed()
            compose.onNodeWithText("87%").assertIsDisplayed()
            compose.onNodeWithText(appString(R.string.action_confirm)).performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("TestMaker").fetchSemanticsNodes().isEmpty()
            }

            compose.onNodeWithContentDescription(appString(R.string.fastboot_reboot_to)).performClick()
            val recovery = appString(R.string.fastboot_reboot_recovery)
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(recovery).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(recovery).performClick()
            compose.waitUntil(5_000) { reboots.isNotEmpty() }
            assertEquals(listOf(RebootMode.Recovery to device.id), reboots)
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(appString(R.string.fastboot_reboot_sent))
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            instrumentation.runOnMainSync { resumed.finish() }
        }
    }
}

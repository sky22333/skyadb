package com.sky22333.skyadb.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Collects the profiles for the critical journeys on a connected device.
 *
 * [startup] only covers the cold launch to the first home screen, so its rules become the
 * startup profile used for primary-dex layout. [criticalUserJourney] also visits every root
 * destination; its rules form the baseline profile.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() {
        rule.collect(
            packageName = TargetPackage,
            includeInStartupProfile = true,
        ) {
            launchHome()
        }
    }

    @Test
    fun criticalUserJourney() {
        rule.collect(packageName = TargetPackage) {
            launchHome()
            selectBottomTab("详情", "Details")
            selectBottomTab("AI")
            selectBottomTab("设置", "Settings")
            selectBottomTab("设备", "Devices")
        }
    }
}

private fun MacrobenchmarkScope.launchHome() {
    pressHome()
    startActivityAndWait()
    device.wait(Until.hasObject(By.pkg(TargetPackage).depth(0)), 5_000)
}

private fun MacrobenchmarkScope.selectBottomTab(vararg labels: String) {
    val node = labels.firstNotNullOfOrNull { label ->
        device.wait(Until.findObject(By.desc(label)), 3_000)
            ?: device.wait(Until.findObject(By.text(label)), 500)
    } ?: return
    node.click()
    device.waitForIdle()
}

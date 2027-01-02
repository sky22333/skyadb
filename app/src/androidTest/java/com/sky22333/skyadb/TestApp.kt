package com.sky22333.skyadb

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

/**
 * Starts [MainActivity] through the shell in the runtime application id. Isolated verification
 * builds add an applicationId suffix, so tests must resolve the target package dynamically
 * instead of hard-coding the production package name.
 */
internal fun launchMainActivity(flags: String = ""): String {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val packageName = instrumentation.targetContext.packageName
    val component = "$packageName/${MainActivity::class.java.name}"
    val extra = flags.trim().takeIf { it.isNotEmpty() }?.plus(" ").orEmpty()
    return ParcelFileDescriptor.AutoCloseInputStream(
        instrumentation.uiAutomation.executeShellCommand("am start ${extra}-n $component")
    ).use { it.readBytes().toString(Charsets.UTF_8) }
}

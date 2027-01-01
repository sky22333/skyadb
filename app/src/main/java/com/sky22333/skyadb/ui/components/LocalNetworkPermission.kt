package com.sky22333.skyadb.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Returns a gate that runs a network action immediately when the Android 17+ local-network
 * permission is already granted, or requests it first and runs the action after the system
 * dialog is answered.
 *
 * Prompting at first launch covers the UI with a system dialog before the user has done
 * anything; the gate is invoked lazily from the connect, pairing and discovery entries instead.
 */
@Composable
fun rememberLocalNetworkPermissionGate(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN) {
        return remember { { action: () -> Unit -> action() } }
    }
    val pending = remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending.value?.invoke()
        pending.value = null
    }
    return remember(context, launcher) {
        { action: () -> Unit ->
            val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                pending.value = action
                launcher.launch(permission)
            } else {
                action()
            }
        }
    }
}

package com.sky22333.skyadb.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.sky22333.skyadb.data.ThemeMode
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/** Whether the OS4 glass materials can sample and blur a backdrop on this device. */
val LocalBlurActive = staticCompositionLocalOf { false }

/** Whole-page recording used by dialogs, bottom sheets and dropdown menus. */
val LocalPageBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * App-wide Miuix theme following the official OS4 palette: the static HyperOS light/dark
 * schemes by default (white cards on #F7F7F7, blue accent) with smooth corners enabled.
 * Glass surfaces blur the recorded backdrop when the device supports runtime shaders and
 * fall back to their opaque container colors otherwise.
 */
@Composable
fun AdbManagerTheme(
    themeMode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val controller = remember(themeMode) {
        ThemeController(
            colorSchemeMode = when (themeMode) {
                ThemeMode.System -> ColorSchemeMode.System
                ThemeMode.Light -> ColorSchemeMode.Light
                ThemeMode.Dark -> ColorSchemeMode.Dark
            },
        )
    }
    val blurActive = remember { isRuntimeShaderSupported() }
    CompositionLocalProvider(
        LocalSquircleEnabled provides true,
        LocalBlurActive provides blurActive,
    ) {
        MiuixTheme(controller = controller) {
            CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onBackground) {
                content()
            }
        }
    }
}

/** Overload for previews and tests that pin a light or dark appearance. */
@Composable
fun AdbManagerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    AdbManagerTheme(
        themeMode = if (darkTheme) ThemeMode.Dark else ThemeMode.Light,
        content = content,
    )
}

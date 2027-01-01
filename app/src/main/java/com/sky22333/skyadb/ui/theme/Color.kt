package com.sky22333.skyadb.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Dark-mode aware status colors with readable contrast on both themes. */
@Composable
fun successColor(): Color = if (isDarkColorScheme()) Color(0xFF4ADE80) else Color(0xFF15803D)

@Composable
fun warningColor(): Color = if (isDarkColorScheme()) Color(0xFFFACC15) else Color(0xFFB45309)

@Composable
fun isDarkColorScheme(): Boolean = MiuixTheme.colorScheme.background.luminance() < 0.5f

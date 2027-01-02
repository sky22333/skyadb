package com.sky22333.skyadb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButtonDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Defaults for [GlassActionButton] and [GlassIconActionButton]. */
object GlassActionButtonDefaults {
    /** Capsule height; the silhouette radius follows half of it. */
    val Height: Dp = 52.dp
    val IconSize: Dp = 40.dp

    /**
     * Accent capsule for the page's main action. The disabled state is a quiet neutral glass
     * tint with muted ink, keeping the shape without the pale accent slab of legacy buttons.
     * The light neutral opacity matches the official OS4 tonal action tint so the capsule stays
     * readable on white cards without relying on a drop shadow.
     */
    @Composable
    fun primaryColors(): ButtonColors {
        val scheme = MiuixTheme.colorScheme
        val dark = scheme.background.luminance() < 0.5f
        val neutral = scheme.onBackground.copy(alpha = if (dark) 10f / 255f else 15f / 255f)
        return ButtonColors(
            color = scheme.primary,
            disabledColor = neutral,
            contentColor = scheme.onPrimary,
            disabledContentColor = scheme.onBackground.copy(alpha = 0.38f),
        )
    }

    /** Tinted accent capsule for in-flight work such as connecting: readable but not tappable. */
    @Composable
    fun pendingColors(): ButtonColors {
        val scheme = MiuixTheme.colorScheme
        val fill = scheme.primary.copy(alpha = 0.14f)
        return ButtonColors(
            color = fill,
            disabledColor = fill,
            contentColor = scheme.primary,
            disabledContentColor = scheme.primary,
        )
    }

    /**
     * Neutral tonal capsule for secondary actions such as disconnecting. Light mode uses the
     * official [top.yukonga.miuix.kmp.glass.GlassDialogButtonDefaults] tint (15/255); dark mode
     * keeps the lower white tint that lets the bloom rim define the capsule.
     */
    @Composable
    fun tonalColors(): ButtonColors {
        val scheme = MiuixTheme.colorScheme
        val dark = scheme.background.luminance() < 0.5f
        val neutral = scheme.onBackground.copy(alpha = if (dark) 12f / 255f else 15f / 255f)
        return ButtonColors(
            color = neutral,
            disabledColor = neutral.copy(alpha = neutral.alpha * 0.6f),
            contentColor = scheme.onSurface,
            disabledContentColor = scheme.onBackground.copy(alpha = 0.38f),
        )
    }
}

/**
 * OS4 flat glass capsule action for in-flow page content.
 *
 * OS4 reserves glass shadows for floating layers (top bar, navigation bars/rail, FAB, toolbars,
 * dialogs and popups) that sit above a recorded backdrop. Buttons inside normal page content are
 * flat tonal capsules: official `GlassDialogButton` paints a translucent tint with no shadow or
 * blur. Applying a glass shadow here only drew a grey halo on light backgrounds, because the
 * 5% black shadow is invisible on dark pages but obvious around white/tonal capsules.
 *
 * This keeps the capsule silhouette, official bloom rim, shared [glassPress] scale and the
 * official [glassPanel] fallback fill (no backdrop is sampled), and explicitly disables the
 * shadow in both themes.
 */
@Composable
fun GlassActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = GlassActionButtonDefaults.Height,
    colors: ButtonColors = GlassActionButtonDefaults.primaryColors(),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember(minHeight) { GlassShape(minHeight / 2) }
    val containerColor = if (enabled) colors.color else colors.disabledColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = minHeight)
                .glassPress(interactionSource, enabled = enabled)
                .glassPanel(
                    backdrop = null,
                    shape = shape,
                    stroke = if (enabled) GlassFloatingActionButtonDefaults.stroke() else null,
                    shadow = null,
                    shading = false,
                    fallback = Modifier.background(containerColor),
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Circular glass icon action, the compact sibling of [GlassActionButton]. Used for inline
 * composer controls (attach, send, stop) so they share the same glass material and press
 * feedback instead of hand-painted circles.
 */
@Composable
fun GlassIconActionButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = GlassActionButtonDefaults.IconSize,
    colors: ButtonColors = GlassActionButtonDefaults.primaryColors(),
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember(size) { GlassShape(size / 2) }
    val containerColor = if (enabled) colors.color else colors.disabledColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    Box(
        modifier = modifier
            .size(size)
            .glassPress(interactionSource, enabled = enabled)
            .glassPanel(
                backdrop = null,
                shape = shape,
                stroke = if (enabled) GlassFloatingActionButtonDefaults.stroke() else null,
                shadow = null,
                shading = false,
                fallback = Modifier.background(containerColor),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
    }
}

/**
 * Transparent inline text action for rows and section headers. Shares one color pair and
 * minimum touch height across screens instead of repeating transparent `textButtonColors`.
 */
@Composable
fun InlineTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MiuixTheme.colorScheme.primary,
    disabledColor: Color = MiuixTheme.colorScheme.disabledPrimary,
) {
    TextButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            color = Color.Transparent,
            disabledColor = Color.Transparent,
            textColor = color,
            disabledTextColor = disabledColor,
        ),
    )
}

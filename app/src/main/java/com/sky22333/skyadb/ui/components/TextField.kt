package com.sky22333.skyadb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextFieldColors
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField as MiuixGlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Keeps a [TextFieldState] in sync with a state value owned by a ViewModel.
 *
 * External changes (clear, prefill, normalization) are written into the field; user edits are
 * forwarded through [onValueChange]. The state-based Miuix text field is the single source of
 * cursor and selection state, avoiding per-keystroke value model allocations.
 */
@Composable
fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestValue by rememberUpdatedState(value)
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != latestValue) {
                latestOnValueChange(text)
            }
        }
    }
    return state
}

/** Masks typed characters for password-style fields through an [OutputTransformation]. */
@Composable
fun rememberPasswordOutputTransformation(): OutputTransformation = remember {
    OutputTransformation {
        if (length > 0) {
            replace(0, length, "•".repeat(length))
        }
    }
}

/**
 * Translucent fill for glass text fields. Mirrors the OS4 glass card tint (frosted white on
 * light surfaces, a lifted white veil on dark ones) so inputs read as glass instead of opaque
 * grey slabs on plain pages, cards and glass overlays alike. The dark fill carries a faint top
 * sheen so the field reads as lit glass rather than a flat grey box.
 */
@Composable
private fun glassFieldFillBrush(): Brush {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.20f),
            ),
        )
    } else {
        SolidColor(Color.White.copy(alpha = 0.72f))
    }
}

/**
 * Colors for text fields drawn on the glass input surface. The frosted fill is painted by
 * [GlassFieldFrame], so the field's own background stays transparent and only its animated
 * focus ring uses the accent color.
 */
@Composable
fun glassTextFieldColors(): TextFieldColors {
    val scheme = MiuixTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return remember(dark, scheme.onSurface, scheme.primary) {
        TextFieldColors(
            backgroundColor = Color.Transparent,
            labelColor = scheme.onSurface.copy(alpha = if (dark) 0.56f else 0.42f),
            borderColor = scheme.primary,
        )
    }
}

/**
 * Glass surface shared by every text input: translucent frosted fill, the same bloom rim used
 * by OS4 glass buttons, and a hairline that keeps the field readable on white cards. The inner
 * Miuix field only draws the text and its accent focus ring.
 *
 * The surface never samples a backdrop: fields sit either on plain page content (already the
 * recorded layer) or on a glass sheet, where sampling the page behind would punch a hole
 * through the sheet. Passing `backdrop = null` uses [glassPanel]'s official fallback paint.
 *
 * No outer drop shadow is drawn: full-width fields inside a scrolling sheet/column are clipped
 * to the scroll viewport, which cut the shadow into a hard grey band along the field edges.
 * Edge definition comes from the bloom rim and hairline instead, like Miuix's own glass fields.
 */
@Composable
private fun GlassFieldFrame(
    modifier: Modifier,
    cornerRadius: Dp,
    fill: Brush,
    content: @Composable () -> Unit,
) {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val shape = remember(cornerRadius) { GlassShape(cornerRadius) }
    val stroke = GlassEdgeStrokes.forTheme(
        isDark = dark,
        light = GlassEdgeStrokes.SmallLight,
        dark = GlassEdgeStrokes.SmallDark,
    )
    val hairline = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    Box(
        modifier = modifier.glassPanel(
            backdrop = null,
            shape = shape,
            stroke = stroke,
            shadow = null,
            shading = false,
            fallback = Modifier
                .background(fill)
                .squircleBorder(width = 1.dp, color = hairline, cornerRadius = cornerRadius),
        ),
    ) {
        content()
    }
}

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    textStyle: TextStyle = MiuixTheme.textStyles.main,
    colors: TextFieldColors = glassTextFieldColors(),
    insideMargin: DpSize = TextFieldDefaults.InsideMargin,
    cornerRadius: Dp = TextFieldDefaults.CornerRadius,
    cursorBrush: Brush = SolidColor(MiuixTheme.colorScheme.primary),
    obscureText: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val state = rememberSyncedTextFieldState(value, onValueChange)
    val lineLimits = if (singleLine) {
        TextFieldLineLimits.SingleLine
    } else {
        TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines)
    }
    // A caller-supplied container color (for example the translucent black field over the
    // mirror viewport) becomes the glass fill; glass-themed callers leave it transparent.
    val fill = if (colors.backgroundColor.alpha > 0f) SolidColor(colors.backgroundColor) else glassFieldFillBrush()
    val fieldColors = remember(colors) { colors.copy(backgroundColor = Color.Transparent) }
    GlassFieldFrame(modifier = modifier, cornerRadius = cornerRadius, fill = fill) {
        MiuixTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            insideMargin = insideMargin,
            colors = fieldColors,
            cornerRadius = cornerRadius,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = lineLimits,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            interactionSource = interactionSource,
            cursorBrush = cursorBrush,
            outputTransformation = if (obscureText) rememberPasswordOutputTransformation() else null,
        )
    }
}

/**
 * Glass text field for translucent [top.yukonga.miuix.kmp.glass.GlassDialog] and
 * [top.yukonga.miuix.kmp.glass.GlassBottomSheet] surfaces. Use it directly inside the overlay
 * instead of nesting a regular card/field pair.
 */
@Composable
fun GlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    obscureText: Boolean = false,
) {
    val state = rememberSyncedTextFieldState(value, onValueChange)
    val lineLimits = if (singleLine) {
        TextFieldLineLimits.SingleLine
    } else {
        TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines)
    }
    val colors = glassTextFieldColors()
    val fieldColors = remember(colors) { colors.copy(backgroundColor = Color.Transparent) }
    GlassFieldFrame(
        modifier = modifier,
        cornerRadius = GlassTextFieldDefaults.CornerRadius,
        fill = glassFieldFillBrush(),
    ) {
        MiuixGlassTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors,
            cornerRadius = GlassTextFieldDefaults.CornerRadius,
            label = label,
            enabled = enabled,
            textStyle = MiuixTheme.textStyles.main,
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits,
            outputTransformation = if (obscureText) rememberPasswordOutputTransformation() else null,
        )
    }
}

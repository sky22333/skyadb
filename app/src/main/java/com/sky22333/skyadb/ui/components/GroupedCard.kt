package com.sky22333.skyadb.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * One row of a joined lazy card, following Miuix's grouped-list guidance.
 *
 * Long lists that need per-row lazy composition cannot use a single [AppCard] around all rows.
 * Instead every row draws its own segment: the first row rounds its top corners, the last row
 * rounds its bottom corners, middle rows stay square, and every segment except the last extends
 * its fill 2px downward so anti-aliased render nodes never expose the page background as a
 * hairline. The surface uses [squircleSurface] so corners match [AppCard] exactly.
 *
 * The page's [AppListPage] already applies the 12dp horizontal padding, so segments only fill
 * the available width. Pass [contentPadding] to reproduce the row padding of the plain card
 * variant that the segment replaces.
 */
@Composable
fun CardSegment(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val color = colors.surfaceContainer
    val base = modifier
        .fillMaxWidth()
        .then(
            if (!isLast && color.alpha == 1f) {
                Modifier.drawBehind {
                    if (size.height > 0f) {
                        val y = (size.height - 2f).coerceAtLeast(0f)
                        drawRect(
                            color = color,
                            topLeft = Offset(0f, y),
                            size = Size(size.width, size.height + 2f - y),
                        )
                    }
                }
            } else {
                Modifier
            },
        )
    val top = if (isFirst) GroupCardCorner else 0.dp
    val bottom = if (isLast) GroupCardCorner else 0.dp
    // squircleSurface both fills and clips, so ripple/press feedback on a row inside the first or
    // last segment is clipped by the group's rounded silhouette instead of spilling as a square.
    val surface = base.squircleSurface(
        color = color,
        topStart = top,
        topEnd = top,
        bottomEnd = bottom,
        bottomStart = bottom,
    )
    CompositionLocalProvider(LocalContentColor provides colors.onSurfaceContainer) {
        Column(modifier = surface.padding(contentPadding), content = content)
    }
}

package com.sky22333.skyadb.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow

/**
 * In-page segmented switch built on the OS4 [GlassSegmentedTabRow]. The control sits in normal
 * page content rather than in a glass header, so it uses an unattached backdrop with zero
 * surface alpha and no shadow: the flat OS4 resting track and sliding indicator stay visible and
 * match the file manager's pane switch.
 */
@Composable
fun FlatTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberLayerBackdrop()
    GlassSegmentedTabRow(
        tabs = tabs,
        selectedIndex = selectedTabIndex,
        onSelect = onTabSelected,
        backdrop = backdrop,
        modifier = modifier,
        surfaceAlpha = 0f,
        shadow = null,
    )
}

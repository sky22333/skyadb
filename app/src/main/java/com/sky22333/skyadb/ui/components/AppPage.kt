package com.sky22333.skyadb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

/** True when the window is wide enough to prefer a navigation rail and fixed top app bars. */
val LocalWideLayout = staticCompositionLocalOf { false }

/**
 * Start-side clearance reserved for the floating wide-screen navigation rail. Pages apply it to
 * their top bar content and list content while keeping the page background and backdrop full
 * bleed, matching the official OS4 adaptive shell.
 */
val LocalPageStartPadding = staticCompositionLocalOf { 0.dp }

/** Standard corner radius of grouped cards, matching Miuix's default card shape. */
internal val GroupCardCorner = 16.dp

/**
 * Circular glass action button for top app bars. Miuix draws it with the bar's material when
 * placed in a [GlassTopAppBar] slot; disabled and loading states keep the same 44dp footprint
 * so the action row never shifts.
 */
@Composable
fun TopBarAction(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val tint = MiuixTheme.colorScheme.onSurface
    val interactive = enabled && !loading
    val actionModifier = if (interactive) {
        modifier
    } else {
        modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            disabled()
            if (contentDescription != null) this.contentDescription = contentDescription
        }
    }
    // Always render through the glass button so disabled and loading actions keep the same
    // material and footprint as enabled ones instead of switching to a flat grey disc.
    GlassIconButton(
        onClick = if (interactive) onClick else ({}),
        modifier = actionModifier,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                imageVector = icon,
                contentDescription = if (interactive) contentDescription else null,
                modifier = Modifier.size(28.dp),
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            )
        }
    }
}

@Composable
fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TopBarAction(
        icon = AppSymbols.ChevronBackward,
        contentDescription = stringResource(R.string.action_back),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

/** Safe insets shared by every page top bar, including the rail's minimum top inset. */
@Composable
internal fun rememberAppTopInset(safe: WindowInsets): WindowInsets =
    remember(safe) {
        safe.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset)).only(WindowInsetsSides.Top)
    }

/**
 * Shared OS4 top app bar for every page and sub-page. Handles the cutout-safe horizontal padding
 * and the aligned top inset so all screens place the title, back button and actions identically.
 */
@Composable
fun AppGlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    onBack: (() -> Unit)? = null,
    expandable: Boolean = false,
    scrollBehavior: ScrollBehavior? = null,
    isContentScrolled: Boolean = false,
    backdrop: LayerBackdrop? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val alignedTop = rememberAppTopInset(safe)
    val startPadding = LocalPageStartPadding.current
    GlassTopAppBar(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        expandable = expandable,
        isContentScrolled = isContentScrolled,
        scrollBehavior = scrollBehavior,
        backdrop = backdrop,
        progressiveBlur = backdrop != null && LocalBlurActive.current,
        defaultWindowInsetsPadding = false,
        contentModifier = Modifier
            .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
            .padding(start = startPadding)
            .windowInsetsPadding(alignedTop)
            .consumeWindowInsets(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
        navigationIcon = { if (onBack != null) BackButton(onBack) },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        },
    )
}

/**
 * Standard OS4 page scaffold: a collapsible glass top app bar over a scrollable list.
 *
 * Content is centered up to 840dp, padded 12dp horizontally and 12dp between groups. Groups
 * follow the inset pattern: a [SectionHeader] with a 16dp inset (so text starts at 28dp from
 * the screen edge) sits above an [AppCard] whose rows pad 16dp. The same page recording feeds
 * the top bar's progressive blur and, through [LocalPageBackdrop], glass dialogs and pickers.
 */
@Composable
fun AppListPage(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    subtitle: String = "",
    actions: @Composable RowScope.() -> Unit = {},
    bottomPadding: Dp = 0.dp,
    bottomBar: @Composable () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyListScope.() -> Unit,
) {
    val wide = LocalWideLayout.current
    val blurActive = LocalBlurActive.current
    val scroll = MiuixScrollBehavior()
    val bar = scroll.state
    val onOverscroll: (Float) -> Unit = remember(bar) { { bar.overscrollOffset = it } }
    // NavDisplay restores a sub-page's list position, but the bar state starts expanded. Pin the
    // bar collapsed once when a page opens on an already scrolled list, otherwise restored content
    // would sit behind a fully transparent large title until the next drag.
    LaunchedEffect(bar, listState) {
        val ready = withTimeoutOrNull(600) {
            snapshotFlow { bar.heightOffsetLimit != 0f && listState.layoutInfo.totalItemsCount > 0 }.first { it }
        }
        if (ready == true && listState.canScrollBackward && bar.heightOffsetLimit != 0f) {
            bar.heightOffset = bar.heightOffsetLimit
            bar.contentOffset = -1f
        }
    }
    val safe = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
    val safeBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val body = if (blurActive) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppGlassTopBar(
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                expandable = !wide,
                scrollBehavior = scroll,
                isContentScrolled = listState.canScrollBackward,
                backdrop = body,
                actions = actions,
            )
        },
        bottomBar = bottomBar,
    ) { inner ->
        // Keep the background and recording full width so the floating rail can sample the page
        // behind it; shift only the content and top bar clear of the rail.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (body != null) {
                        Modifier.layerBackdrop(body)
                    } else {
                        Modifier.background(MiuixTheme.colorScheme.surface)
                    },
                ),
        ) {
            val startPadding = LocalPageStartPadding.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
                    .padding(start = startPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                // Delegate to Scaffold's PaddingValues and resolve it during layout. Caching the
                // resolved dp values in composition left the content padding at the collapsed height
                // after the bar re-expanded, so the large title stayed over the page content; it also
                // recomposed the whole page on every frame of the collapse.
                val padding = remember(inner, bottomPadding, safeBottom) {
                    object : PaddingValues {
                        override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = AppDimens.ScreenPadding
                        override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = AppDimens.ScreenPadding
                        override fun calculateTopPadding(): Dp = inner.calculateTopPadding() + 4.dp
                        // Reserve the pinned bottom bar height too so the list can scroll its last
                        // item fully above a page footer instead of hiding it behind the footer.
                        override fun calculateBottomPadding(): Dp =
                            maxOf(bottomPadding, safeBottom) + inner.calculateBottomPadding() + 16.dp
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = AppDimens.MaxContentWidth)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom))
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .nestedScroll(scroll.nestedScrollConnection)
                        .consumeWindowInsets(padding),
                    contentPadding = padding,
                    verticalArrangement = verticalArrangement,
                    overscrollEffect = null,
                    content = content,
                )
            }
        }
    }
}

/**
 * Grouped card spanning the page content width.
 *
 * Miuix cards carry no inner padding by default: rows (preferences or custom rows) own their
 * 16dp insets so press ripples span the whole card and are clipped by its rounded silhouette
 * instead of appearing as an inset square. Pass [insideMargin] for cards holding raw content.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    showIndication: Boolean = onClick != null,
    pressFeedbackType: PressFeedbackType = if (onClick != null) PressFeedbackType.Sink else PressFeedbackType.None,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Card(
            modifier = modifier.fillMaxWidth(),
            insideMargin = insideMargin,
            onClick = onClick,
            showIndication = showIndication,
            pressFeedbackType = pressFeedbackType,
            content = content,
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            insideMargin = insideMargin,
            content = content,
        )
    }
}

/**
 * Section heading matching Miuix's inset group title: a quiet 13sp neutral label with a 16dp
 * inset inside the 12dp page margin so it starts at 28dp from the screen edge and aligns with
 * card row text. Group titles stay muted so row titles and the single primary action carry the
 * hierarchy instead of color.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            if (description != null) {
                Text(
                    text = description,
                    modifier = Modifier.padding(top = 2.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/** Section heading with its card, following Miuix's inset settings-group pattern. */
@Composable
fun AppGroup(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = title, description = description, trailing = trailing)
        AppCard(content = content)
    }
}

/**
 * Shared status line for [OperationStatus] values. Shows measured progress when available,
 * keeps the error suggestion reachable, and renders nothing for [OperationStatus.Idle].
 */
@Composable
fun OperationStatusView(
    status: OperationStatus,
    modifier: Modifier = Modifier,
    showProgress: Boolean = true,
) {
    when (status) {
        OperationStatus.Idle -> Unit
        is OperationStatus.Running -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showProgress) {
                val progress = status.progress
                if (progress != null) {
                    LinearProgressIndicator(progress = progress.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            Text(
                text = status.text,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
        is OperationStatus.Success -> Text(
            text = status.text,
            modifier = modifier,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
        )
        is OperationStatus.Failed -> Text(
            text = stringResource(R.string.device_status_error_format, status.text, status.suggestion),
            modifier = modifier,
            color = MiuixTheme.colorScheme.error,
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}

/**
 * Convenience wrapper for one-off dialogs so every screen uses the same glass dialog material
 * and page backdrop without repeating the boilerplate. Content is placed directly on the glass
 * dialog surface; avoid nesting another card inside it.
 */
@Composable
fun GlassOverlayDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    summary: String? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
        summary = summary,
        backdrop = LocalPageBackdrop.current,
        onDismissFinished = onDismissFinished,
    ) {
        Column(content = content)
    }
}

/** Standard two-action dialog built on the OS4 glass dialog. */
@Composable
fun AppDialog(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    summary: String? = null,
    confirmText: String? = null,
    dismissText: String? = null,
    confirmEnabled: Boolean = true,
    onConfirm: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    GlassDialog(
        show = show,
        title = title,
        summary = summary,
        backdrop = LocalPageBackdrop.current,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (content != null) content()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = dismissText ?: stringResource(R.string.action_cancel),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                if (onConfirm != null) {
                    GlassDialogButton(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = confirmText ?: stringResource(R.string.action_confirm),
                            style = MiuixTheme.textStyles.button,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}


/**
 * Retains a one-off dialog's last value while [GlassDialog] plays its exit animation.
 *
 * Compose-based dialog callers usually model visibility with a nullable value and previously
 * removed the dialog from composition as soon as it became `null`, so the glass dialog vanished
 * without animating out. Hold this state, keep rendering the dialog with `show = value != null`
 * and pass [DialogMountedState.finish] to the dialog's `onDismissFinished`.
 */
@Stable
class DialogMountedState<T : Any> internal constructor(initial: T?) {
    /** Last non-null value the dialog displayed. */
    var last: T? by mutableStateOf(initial)
        private set

    /** True from the first open until the exit animation has finished. */
    var mounted: Boolean by mutableStateOf(initial != null)
        private set

    internal fun sync(value: T?) {
        if (value != null) {
            last = value
            mounted = true
        }
    }

    fun finish() {
        mounted = false
    }
}

@Composable
fun <T : Any> rememberDialogMounted(value: T?): DialogMountedState<T> {
    val state = remember { DialogMountedState(value) }
    state.sync(value)
    return state
}

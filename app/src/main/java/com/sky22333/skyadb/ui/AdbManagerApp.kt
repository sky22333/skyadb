package com.sky22333.skyadb.ui

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.sky22333.skyadb.R
import com.sky22333.skyadb.ai.AiViewModel
import com.sky22333.skyadb.data.StorageReadErrors
import com.sky22333.skyadb.ui.ai.AiScreen
import com.sky22333.skyadb.ui.ai.AiSettingsScreen
import com.sky22333.skyadb.ui.apps.AppsScreen
import com.sky22333.skyadb.ui.components.AppOverlayHost
import com.sky22333.skyadb.ui.components.AppOverlayHostState
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.LocalAppOverlayHost
import com.sky22333.skyadb.ui.components.LocalPageStartPadding
import com.sky22333.skyadb.ui.components.LocalWideLayout
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.device.DeviceScreen
import com.sky22333.skyadb.ui.diagnostics.DiagnosticLogScreen
import com.sky22333.skyadb.ui.download.OnlineDownloadScreen
import com.sky22333.skyadb.ui.files.FileTransferScreen
import com.sky22333.skyadb.ui.home.HomeScreen
import com.sky22333.skyadb.ui.install.InstallApkScreen
import com.sky22333.skyadb.ui.localapps.LocalAppsScreen
import com.sky22333.skyadb.ui.logs.SystemLogScreen
import com.sky22333.skyadb.ui.mirror.MirrorScreen
import com.sky22333.skyadb.ui.remote.RemoteControlScreen
import com.sky22333.skyadb.ui.screenshot.ScreenshotScreen
import com.sky22333.skyadb.ui.settings.SettingsScreen
import com.sky22333.skyadb.ui.shell.ShellScreen
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost

@Serializable
private data class Route(val name: String) : NavKey

@Composable
private fun TabBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(state = state, isBackEnabled = enabled && !WindowInsets.isImeVisible, onBackCompleted = onBack)
}

private val RailReservedWidth = GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth

@Composable
fun AdbManagerApp(aiViewModel: AiViewModel? = null, aiListState: LazyListState = rememberLazyListState()) {
    val stack = rememberNavBackStack<Route>(Route(RootRoute))
    // Kept above the nav host so each root tab keeps its scroll and input state across tab
    // switches and sub-page visits instead of resetting when the root entry leaves composition.
    val tabStateHolder = rememberSaveableStateHolder()
    var selectedTab by rememberSaveable { mutableStateOf(AppDestination.Home.route) }
    val current = (stack.lastOrNull() as? Route)?.name ?: RootRoute
    val showBottomBar = current == RootRoute
    val aiFollowsBottom = rememberSaveable { mutableStateOf(true) }
    var aiVisited by rememberSaveable { mutableStateOf(selectedTab == AppDestination.Ai.route) }
    val sharedAiViewModel = if (aiVisited) aiViewModel ?: viewModel<AiViewModel>() else null
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val pageFocusRequester = remember { FocusRequester() }
    val activity = LocalActivity.current
    // enableEdgeToEdge() re-runs its auto style on every configuration change (rotation, resize),
    // which turns navigation bar contrast enforcement back on; key on configuration so this
    // single writer restores the transparent bars after the activity handles the change in place.
    val configuration = LocalConfiguration.current
    val blurActive = LocalBlurActive.current
    val surface = MiuixTheme.colorScheme.surface
    val systemBarBackground = if (current == MirrorRoute) Color.Black else surface
    val lightSystemBarIcons = current != MirrorRoute && surface.luminance() > 0.5f
    LaunchedEffect(systemBarBackground, lightSystemBarIcons, configuration) {
        activity?.window?.let { window ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
            window.decorView.setBackgroundColor(systemBarBackground.toArgb())
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = lightSystemBarIcons
                isAppearanceLightNavigationBars = lightSystemBarIcons
            }
        }
    }
    LaunchedEffect(current, selectedTab) {
        focusManager.clearFocus(force = true)
        pageFocusRequester.requestFocus()
        keyboard?.hide()
    }

    fun selectTab(route: String) {
        if (route == AppDestination.Ai.route) aiVisited = true
        selectedTab = route
    }
    fun navigate(route: String) {
        val key = Route(route)
        val index = stack.indexOf(key)
        if (index >= 0) {
            while (stack.lastIndex > index) stack.removeAt(stack.lastIndex)
        } else {
            stack.add(key)
        }
    }
    fun back() {
        val topRoute = (stack.lastOrNull() as? Route)?.name
        if (topRoute == RootRoute) {
            if (selectedTab == AppDestination.Home.route) activity?.finish()
            else selectTab(AppDestination.Home.route)
        } else if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        }
    }

    TabBackHandler(showBottomBar && selectedTab != AppDestination.Home.route) { selectTab(AppDestination.Home.route) }

    val safeInsets = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .union(WindowInsets.captionBar)
    val storageErrors by StorageReadErrors.state.collectAsStateWithLifecycle()
    // The full-page recording serves dialogs and the floating bottom bar; on wide layouts a
    // separate content-only recording feeds the rail so it never samples itself. Mirror owns the
    // whole window as a live video surface and needs no page recording at all.
    val pageBackdrop = if (blurActive && current != MirrorRoute) rememberLayerBackdrop(backgroundColor = surface) else null
    val railBackdrop = if (blurActive && current == RootRoute) rememberLayerBackdrop(backgroundColor = surface) else null
    val overlayHost = remember { AppOverlayHostState() }
    val alignedRailInsets = remember(safeInsets) {
        safeInsets.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(surface),
    ) {
        val direction = LocalLayoutDirection.current
        val safePadding = safeInsets.asPaddingValues()
        val usableWidth = maxWidth - safePadding.calculateLeftPadding(direction) - safePadding.calculateRightPadding(direction)
        val wide = usableWidth >= 600.dp && (usableWidth >= 840.dp || maxHeight < usableWidth * 1.2f)
        val bottomInset = safePadding.calculateBottomPadding()
        val showBottomNavigation = showBottomBar && !wide
        val showRail = showBottomBar && wide
        val recordingRail = railBackdrop?.takeIf { showRail }
        val pageStartPadding = if (showRail) RailReservedWidth else 0.dp

        val navLabels = bottomDestinations.map { stringResource(it.labelRes) }
        val navItems = remember(navLabels) {
            bottomDestinations.mapIndexed { index, destination ->
                GlassNavigationItem(
                    icon = destination.icon,
                    label = navLabels[index],
                    contentDescription = navLabels[index],
                )
            }
        }
        val selectedIndex = bottomDestinations.indexOfFirst { it.route == selectedTab }.coerceAtLeast(0)
        val railState = rememberGlassNavigationRailState(initialExpanded = true)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
            // In-place glass popups register here so they render outside the page backdrop
            // recording and can sample the page behind them; overlay dialogs draw above them.
            popupHost = {
                CompositionLocalProvider(
                    LocalWideLayout provides wide,
                    LocalPageStartPadding provides pageStartPadding,
                    LocalPageBackdrop provides pageBackdrop,
                    LocalAppOverlayHost provides overlayHost,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppOverlayHost(state = overlayHost)
                        MiuixPopupHost()
                    }
                }
            },
            bottomBar = {
                if (showBottomNavigation) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            GlassNavigationBar(
                                items = navItems,
                                selectedIndex = selectedIndex,
                                onSelect = { index -> selectTab(bottomDestinations[index].route) },
                                backdrop = pageBackdrop,
                                capsuleMaxWidth = GlassNavigationBarDefaults.maxWidth(navItems.size),
                            )
                        }
                    }
                }
            },
        ) { outer ->
            val barBottomPadding = outer.calculateBottomPadding()
            val aiBottomInset = (if (showBottomNavigation) maxOf(barBottomPadding, bottomInset) else bottomInset) + 4.dp
            CompositionLocalProvider(
                LocalWideLayout provides wide,
                LocalPageStartPadding provides pageStartPadding,
                LocalPageBackdrop provides pageBackdrop,
                LocalAppOverlayHost provides overlayHost,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier),
                ) {
                    // The content recording excludes the rail, which sits above it and samples it.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (recordingRail != null) Modifier.layerBackdrop(recordingRail) else Modifier),
                    ) {
                        if (sharedAiViewModel != null) {
                            val chatVisible = selectedTab == AppDestination.Ai.route && current == RootRoute
                            AnimatedVisibility(
                                visible = chatVisible,
                                enter = fadeIn(tween(220)),
                                exit = fadeOut(tween(200)),
                                modifier = Modifier.fillMaxSize().zIndex(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(
                                            WindowInsets.ime.union(WindowInsets(bottom = aiBottomInset)).only(WindowInsetsSides.Bottom),
                                        )
                                        .background(surface),
                                ) {
                                    AiScreen(
                                        viewModel = sharedAiViewModel,
                                        onSettingsClick = { navigate(AiSettingsRoute) },
                                        listState = aiListState,
                                        followState = aiFollowsBottom,
                                    )
                                }
                            }
                        }
                        NavDisplay(
                            backStack = stack,
                            onBack = ::back,
                            modifier = Modifier.fillMaxSize().focusRequester(pageFocusRequester).focusable(),
                            transition = PageTransition,
                            effects = NavDisplayEffects(enableCornerClip = false, dimAmount = 0f),
                        ) {
                            entry<Route> { route ->
                                val pageModifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        when (route.name) {
                                            MirrorRoute -> Color.Black
                                            RootRoute -> Color.Transparent
                                            else -> surface
                                        },
                                    )
                                Box(pageModifier) {
                                    when (route.name) {
                                        RootRoute -> {
                                            // Crossfade drops the outgoing tab subtree; keep its saveable
                                            // state so switching tabs restores scroll positions.
                                            Crossfade(
                                                targetState = selectedTab,
                                                animationSpec = tween(220),
                                                modifier = Modifier.fillMaxSize(),
                                                label = "bottom-tab",
                                            ) { tab ->
                                                tabStateHolder.SaveableStateProvider(tab) {
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .background(if (tab == AppDestination.Ai.route) Color.Transparent else surface),
                                            ) {
                                                when (tab) {
                                                    AppDestination.Home.route -> HomeScreen(
                                                        bottomPadding = barBottomPadding,
                                                        onFilesClick = { navigate(AppDestination.Files.route) },
                                                        onAppsClick = { navigate(AppDestination.Apps.route) },
                                                        onScreenshotClick = { navigate(AppDestination.Screenshot.route) },
                                                        onShellClick = { navigate(AppDestination.Shell.route) },
                                                    )
                                                    AppDestination.Device.route -> DeviceScreen(
                                                        bottomPadding = barBottomPadding,
                                                        onAppsClick = { navigate(AppDestination.Apps.route) },
                                                        onLocalAppsClick = { navigate(AppDestination.LocalApps.route) },
                                                        onInstallClick = { navigate(AppDestination.Install.route) },
                                                        onDownloadClick = { navigate(AppDestination.Download.route) },
                                                        onFilesClick = { navigate(AppDestination.Files.route) },
                                                        onScreenshotClick = { navigate(AppDestination.Screenshot.route) },
                                                        onShellClick = { navigate(AppDestination.Shell.route) },
                                                        onRemoteClick = { navigate(RemoteRoute) },
                                                        onMirrorClick = { navigate(MirrorRoute) },
                                                        onLogsClick = { navigate(LogsRoute) },
                                                    )
                                                    AppDestination.Settings.route -> SettingsScreen(
                                                        bottomPadding = barBottomPadding,
                                                        onDiagnosticsClick = { navigate(DiagnosticsRoute) },
                                                    )
                                                    AppDestination.Ai.route -> Unit
                                                }
                                            }
                                                }
                                            }
                                        }
                                        AiSettingsRoute -> AiSettingsScreen(viewModel = checkNotNull(sharedAiViewModel), onDismiss = ::back)
                                        AppDestination.Shell.route -> ShellScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        AppDestination.Apps.route -> AppsScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        AppDestination.LocalApps.route -> LocalAppsScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        AppDestination.Download.route -> OnlineDownloadScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        AppDestination.Install.route -> InstallApkScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        AppDestination.Files.route -> FileTransferScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        AppDestination.Screenshot.route -> ScreenshotScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        RemoteRoute -> RemoteControlScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        MirrorRoute -> MirrorScreen(onBackClick = ::back)
                                        LogsRoute -> SystemLogScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                        DiagnosticsRoute -> DiagnosticLogScreen(bottomPadding = 0.dp, onBackClick = ::back)
                                    }
                                }
                            }
                        }
                    }

                    // Soft strip behind the system navigation bar so scrolling rows never clash
                    // with three-button navigation. Drawn before the rail so the rail stays crisp.
                    if (bottomInset > 0.dp && current != MirrorRoute) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(bottomInset + 12.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(surface.copy(alpha = 0f), surface),
                                    ),
                                ),
                        )
                    }

                    if (showRail) {
                        GlassNavigationRail(
                            items = navItems,
                            selectedIndex = selectedIndex,
                            onSelect = { index -> selectTab(bottomDestinations[index].route) },
                            backdrop = recordingRail,
                            state = railState,
                            showToggle = false,
                            defaultWindowInsetsPadding = false,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .windowInsetsPadding(
                                    alignedRailInsets.exclude(WindowInsets(bottom = GlassNavigationRailDefaults.Margin)),
                                ),
                        )
                    }
                }
            }

            val storageDialog = rememberDialogMounted(storageErrors.takeIf { it.isNotEmpty() })
            if (storageDialog.mounted) {
                GlassDialog(
                    show = storageErrors.isNotEmpty(),
                    onDismissRequest = {},
                    onDismissFinished = storageDialog::finish,
                    title = stringResource(R.string.storage_read_failed),
                    summary = stringResource(R.string.storage_read_retry_hint),
                    backdrop = pageBackdrop,
                ) {
                    GlassDialogButton(
                        onClick = StorageReadErrors::retry,
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.action_retry), style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

private val bottomDestinations = listOf(
    BottomDestination(AppDestination.Home.route, R.string.nav_devices, AppSymbols.HomeFill),
    BottomDestination(AppDestination.Device.route, R.string.nav_details, AppSymbols.Device),
    BottomDestination(AppDestination.Ai.route, R.string.ai_nav, AppSymbols.MessagesFill),
    BottomDestination(AppDestination.Settings.route, R.string.nav_settings, AppSymbols.SettingsFill),
)

private data class BottomDestination(
    val route: String,
    @param:androidx.annotation.StringRes val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private sealed class AppDestination(val route: String) {
    data object Home : AppDestination("home")
    data object Device : AppDestination("device")
    data object Ai : AppDestination("ai")
    data object Settings : AppDestination("settings")
    data object Shell : AppDestination("shell")
    data object Apps : AppDestination("apps")
    data object LocalApps : AppDestination("local_apps")
    data object Download : AppDestination("download")
    data object Install : AppDestination("install")
    data object Files : AppDestination("files")
    data object Screenshot : AppDestination("screenshot")
}

private const val RootRoute = "root"
private val PageTransition = object : NavTransition by NavTransitions.MiuixDefault {
    override val motion = NavMotion(
        commit = NavSettleSpec.Spring(stiffness = 600f),
        cancel = NavSettleSpec.Spring(stiffness = 600f),
        programmatic = (NavMotion.Default.programmatic as NavSettleSpec.Tween).copy(durationMillis = 220),
    )
}
private const val AiSettingsRoute = "ai-settings"
private const val RemoteRoute = "remote"
private const val MirrorRoute = "mirror"
private const val LogsRoute = "logs"
private const val DiagnosticsRoute = "diagnostics"

package com.sky22333.skyadb.ui.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.components.AppGlassTopBar
import com.sky22333.skyadb.ui.components.AppIcons
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.GlassOverlayDialog
import com.sky22333.skyadb.ui.components.LocalPageStartPadding
import com.sky22333.skyadb.ui.components.rememberDialogMounted
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun RemoteControlScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: RemoteControlViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RemoteControlContent(bottomPadding, uiState, onBackClick, viewModel::sendKey)
}

@Composable
internal fun RemoteControlContent(
    bottomPadding: Dp = 0.dp,
    uiState: RemoteControlUiState,
    onBackClick: () -> Unit,
    onKeyClick: (RemoteKey) -> Unit,
) {
    val surface = MiuixTheme.colorScheme.surface
    val bodyBackdrop = if (LocalBlurActive.current) {
        rememberLayerBackdrop(backgroundColor = surface)
    } else {
        null
    }
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppGlassTopBar(
                title = stringResource(R.string.remote_title),
                onBack = onBackClick,
                expandable = false,
                backdrop = bodyBackdrop,
            )
        },
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (bodyBackdrop != null) {
                        Modifier.layerBackdrop(bodyBackdrop)
                    } else {
                        Modifier.background(surface)
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
                    .padding(start = LocalPageStartPadding.current)
                    .padding(inner)
                    .padding(bottom = maxOf(bottomPadding, bottomInset)),
            ) {
                RemoteStatus(uiState.status)
                RemotePanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    onKeyClick = onKeyClick,
                )
            }
        }
    }
}

/**
 * Measure the available space rather than the display: navigation and system insets are already
 * removed.
 */
@Composable
internal fun RemotePanel(modifier: Modifier = Modifier, onKeyClick: (RemoteKey) -> Unit) {
    BoxWithConstraints(
        modifier.padding(horizontal = AppDimens.ScreenPadding, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Two columns for landscape phones and tablets (including tall tablets where the width
        // alone is enough); otherwise keep the classic portrait remote.
        val widePanel = maxWidth >= 600.dp || (maxWidth >= 480.dp && maxWidth > maxHeight)
        val panelMaxHeight = if (widePanel) 420.dp else 760.dp
        val panelHeight = minOf(maxHeight, panelMaxHeight)
        // Short panels (small phones, split screen, landscape) use 48dp rows so the circular pad
        // keeps its 48dp keys instead of forcing the groups together.
        val compact = panelHeight < 480.dp
        val rowHeight = if (compact) 48.dp else 56.dp
        // Reserve the button rows and a minimum gap; whatever is left goes to the circular pad,
        // capped so tall screens keep balanced air between groups.
        val portraitRows = rowHeight * 4 + 16.dp
        val directionSize = if (widePanel) {
            (panelHeight - rowHeight - 8.dp - 24.dp).coerceIn(144.dp, 224.dp)
        } else {
            (panelHeight - portraitRows - 60.dp).coerceIn(144.dp, 224.dp)
        }
        val panelModifier = if (widePanel) {
            Modifier.widthIn(max = 640.dp).heightIn(max = panelMaxHeight).fillMaxSize()
        } else {
            Modifier.widthIn(max = 320.dp).heightIn(max = panelMaxHeight).fillMaxSize()
        }
        Box(
            modifier = panelModifier
                .squircleBackground(color = MiuixTheme.colorScheme.surfaceContainer, cornerRadius = AppDimens.SheetRadius)
                .squircleBorder(width = 1.dp, color = MiuixTheme.colorScheme.dividerLine, cornerRadius = AppDimens.SheetRadius),
        ) {
            if (widePanel) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        RemoteRow(powerKeys, rowHeight, onKeyClick)
                        DirectionPad(directionSize, onKeyClick)
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        RemoteRow(navigationKeys, rowHeight, onKeyClick)
                        RemoteRow(volumeKeys, rowHeight, onKeyClick)
                        RemoteRow(mediaKeys, rowHeight, onKeyClick)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RemoteRow(powerKeys, rowHeight, onKeyClick)
                    DirectionPad(directionSize, onKeyClick)
                    RemoteRow(navigationKeys, rowHeight, onKeyClick)
                    RemoteRow(volumeKeys, rowHeight, onKeyClick)
                    RemoteRow(mediaKeys, rowHeight, onKeyClick)
                }
            }
        }
    }
}

@Composable
private fun DirectionPad(diameter: Dp, onKeyClick: (RemoteKey) -> Unit) {
    // Round down so pixel rounding never makes adjacent touch targets overlap.
    val keySize = (diameter.value / 3).toInt().dp
    Box(
        Modifier.size(diameter)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh, CircleShape)
    ) {
        val keyRadius = keySize / 2
        DirectionKey(
            RemoteKey.Up,
            AppSymbols.ChevronBackward,
            Modifier.align(Alignment.TopCenter).size(keySize),
            onKeyClick,
            keyRadius,
            rotation = 90f,
        )
        DirectionKey(
            RemoteKey.Left,
            AppSymbols.ChevronBackward,
            Modifier.align(Alignment.CenterStart).size(keySize),
            onKeyClick,
            keyRadius,
        )
        DirectionKey(
            RemoteKey.Right,
            AppSymbols.ChevronForward,
            Modifier.align(Alignment.CenterEnd).size(keySize),
            onKeyClick,
            keyRadius,
        )
        DirectionKey(
            RemoteKey.Down,
            AppSymbols.ChevronBackward,
            Modifier.align(Alignment.BottomCenter).size(keySize),
            onKeyClick,
            keyRadius,
            rotation = 270f,
        )
        RemoteKeySurface(
            RemoteKey.Center,
            Modifier.align(Alignment.Center).size(keySize),
            onKeyClick,
            cornerRadius = keySize / 2,
            color = MiuixTheme.colorScheme.surface,
        ) {
            Text(
                stringResource(RemoteKey.Center.labelRes),
                style = MiuixTheme.textStyles.subtitle,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DirectionKey(
    key: RemoteKey,
    icon: ImageVector,
    modifier: Modifier,
    onKeyClick: (RemoteKey) -> Unit,
    cornerRadius: Dp,
    rotation: Float = 0f,
) {
    RemoteKeySurface(key, modifier, onKeyClick, cornerRadius = cornerRadius, color = Color.Transparent) {
        Icon(icon, null, Modifier.size(28.dp).rotate(rotation))
    }
}

@Composable
private fun RemoteRow(keys: List<KeyAction>, rowHeight: Dp, onKeyClick: (RemoteKey) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppDimens.CompactGap)) {
        keys.forEach { (key, icon) ->
            RemoteKeySurface(
                key,
                Modifier.weight(1f).height(rowHeight),
                onKeyClick,
                color = MiuixTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(icon, null, Modifier.size(22.dp))
                    Text(
                        stringResource(key.labelRes),
                        style = MiuixTheme.textStyles.footnote2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteKeySurface(
    key: RemoteKey,
    modifier: Modifier,
    onKeyClick: (RemoteKey) -> Unit,
    cornerRadius: Dp = AppDimens.CardRadius,
    color: Color,
    content: @Composable () -> Unit,
) {
    val label = stringResource(key.labelRes)
    Card(
        onClick = { onKeyClick(key) },
        modifier = modifier.semantics { contentDescription = label },
        cornerRadius = cornerRadius,
        colors = CardDefaults.defaultColors(color = color),
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

@Composable
private fun RemoteStatus(status: OperationStatus) {
    var showDetails by remember(status) { mutableStateOf(false) }
    val text =
        when (status) {
            OperationStatus.Idle -> ""
            is OperationStatus.Running -> status.text
            is OperationStatus.Success -> status.text
            is OperationStatus.Failed ->
                stringResource(R.string.device_status_error_format, status.text, status.suggestion)
        }
    val failed = status is OperationStatus.Failed
    Box(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(horizontal = AppDimens.ScreenPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            modifier = if (failed) {
                Modifier
                    .squircleClip(AppDimens.ControlRadius)
                    .clickable(role = Role.Button, onClick = { showDetails = true })
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            } else {
                Modifier
            },
            color = if (failed) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val failedStatus = status as? OperationStatus.Failed
    val detailDialog = rememberDialogMounted(failedStatus?.takeIf { showDetails })
    if (detailDialog.mounted) {
        val detail = failedStatus ?: detailDialog.last ?: return
        GlassOverlayDialog(
            show = failedStatus != null && showDetails,
            title = detail.text,
            summary = detail.suggestion,
            onDismissRequest = { showDetails = false },
            onDismissFinished = detailDialog::finish,
        ) {
            GlassDialogButton(
                onClick = { showDetails = false },
                role = GlassDialogButtonRole.Primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_confirm), style = MiuixTheme.textStyles.button)
            }
        }
    }
}

private data class KeyAction(val key: RemoteKey, val icon: ImageVector)

private val powerKeys =
    listOf(
        KeyAction(RemoteKey.Wakeup, AppIcons.Wake),
        KeyAction(RemoteKey.Power, AppSymbols.Power),
        KeyAction(RemoteKey.Sleep, AppIcons.Sleep),
    )
private val navigationKeys =
    listOf(
        KeyAction(RemoteKey.Back, AppSymbols.Back),
        KeyAction(RemoteKey.Home, AppSymbols.Home),
        KeyAction(RemoteKey.Menu, AppSymbols.More),
    )
private val volumeKeys =
    listOf(
        KeyAction(RemoteKey.VolumeDown, AppSymbols.VolumeLow),
        KeyAction(RemoteKey.Mute, AppSymbols.VolumeOff),
        KeyAction(RemoteKey.VolumeUp, AppSymbols.VolumeUp),
    )
private val mediaKeys =
    listOf(
        KeyAction(RemoteKey.Previous, AppSymbols.SkipPrevious),
        KeyAction(RemoteKey.PlayPause, AppIcons.PlayPause),
        KeyAction(RemoteKey.Next, AppSymbols.SkipNext),
    )

@Preview(name = "紧凑遥控器", showBackground = true, widthDp = 320, heightDp = 568)
@Preview(name = "遥控器", showBackground = true, widthDp = 390, heightDp = 844)
@Preview(name = "横屏遥控器", showBackground = true, widthDp = 640, heightDp = 360)
@Composable
private fun RemoteControlContentPreview() {
    AdbManagerTheme {
        RemoteControlContent(uiState = RemoteControlUiState(), onBackClick = {}, onKeyClick = {})
    }
}

package com.sky22333.skyadb.ui.mirror

import com.sky22333.skyadb.ui.components.AppSymbols


import top.yukonga.miuix.kmp.squircle.squircleBackground
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.graphics.SurfaceTexture
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sky22333.skyadb.ui.components.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.OperationStatus

@Composable
fun MirrorScreen(
    onBackClick: () -> Unit,
    viewModel: MirrorViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var surface by remember { mutableStateOf<Surface?>(null) }
    var inputText by remember { mutableStateOf("") }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var keyboardVisible by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val hideKeyboard: () -> Unit = {
        keyboardVisible = false
        focus.clearFocus()
        keyboard?.hide()
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stop() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            val surfaceModifier =
                Modifier.mirrorSurface(
                    containerWidth = maxWidth.value,
                    containerHeight = maxHeight.value,
                    videoWidth = uiState.videoWidth,
                    videoHeight = uiState.videoHeight,
                )
            AndroidView(
                modifier = surfaceModifier,
                factory = { context ->
                    object : TextureView(context) {
                            override fun performClick(): Boolean {
                                super.performClick()
                                return true
                            }
                        }
                        .apply {
                            surfaceTextureListener =
                                object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                                        val videoSurface = Surface(texture)
                                        surface = videoSurface
                                        viewModel.onSurfaceCreated(videoSurface)
                                    }

                                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

                                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                                        val oldSurface = surface
                                        surface = null
                                        viewModel.onSurfaceDestroyed()
                                        oldSurface?.release()
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                                }
                            setOnTouchListener { view, event ->
                                if (event.actionMasked == MotionEvent.ACTION_UP) view.performClick()
                                if (surface != null) {
                                    viewModel.sendTouch(event, view.width, view.height)
                                }
                                true
                            }
                        }
                },
            )
        }

        MirrorTopActions(
            controlsVisible = controlsVisible,
            onToggleControls = {
                controlsVisible = !controlsVisible
                if (!controlsVisible) hideKeyboard()
            },
            onToggleKeyboard = {
                if (keyboardVisible) hideKeyboard()
                else {
                    controlsVisible = true
                    keyboardVisible = true
                }
            },
            onClose = onBackClick,
        )

        val horizontalSafe = WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
        uiState.audioError?.let { error ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .windowInsetsPadding(horizontalSafe)
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                    .squircleBackground(Color.Black.copy(alpha = 0.72f), cornerRadius = 16.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = AppSymbols.Error,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(error, color = Color.White, style = MiuixTheme.textStyles.footnote1)
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(100)),
        ) {
            MirrorControls(
                modifier = Modifier,
                keyboardVisible = keyboardVisible,
                onHideKeyboard = hideKeyboard,
                inputText = inputText,
                onInputTextChange = { inputText = it.take(2000) },
                onSendText = {
                    viewModel.sendText(inputText)
                    inputText = ""
                },
                onKey = viewModel::sendKey,
            )
        }

        if (uiState.status is OperationStatus.Running || uiState.status is OperationStatus.Failed) {
            MirrorStatus(
                modifier = Modifier.align(Alignment.Center),
                status = uiState.status,
            )
        }
    }
}

private fun Modifier.mirrorSurface(
    containerWidth: Float,
    containerHeight: Float,
    videoWidth: Int,
    videoHeight: Int,
): Modifier {
    if (containerWidth <= 0f || containerHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) {
        return fillMaxSize()
    }
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val containerRatio = containerWidth / containerHeight
    return if (containerRatio > videoRatio) {
        fillMaxHeight().aspectRatio(videoRatio)
    } else {
        fillMaxWidth().aspectRatio(videoRatio)
    }
}

@Composable
private fun MirrorTopActions(
    controlsVisible: Boolean,
    onToggleControls: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
            )
            .padding(12.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Row(
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.62f), CircleShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MirrorIconButton(
                icon = AppSymbols.Keyboard,
                contentDescription = stringResource(R.string.mirror_toggle_keyboard),
                onClick = onToggleKeyboard,
            )
            MirrorIconButton(
                icon = AppSymbols.ChevronBackward,
                rotation = if (controlsVisible) 270f else 90f,
                contentDescription =
                    stringResource(
                        if (controlsVisible) R.string.mirror_hide_controls_desc
                        else R.string.mirror_show_controls_desc
                    ),
                onClick = onToggleControls,
            )
            MirrorIconButton(
                icon = AppSymbols.Close,
                contentDescription = stringResource(R.string.mirror_close_desc),
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun MirrorControls(
    modifier: Modifier,
    keyboardVisible: Boolean,
    onHideKeyboard: () -> Unit,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    onKey: (Int) -> Unit,
) {
    Card(
        modifier = modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
            )
            .padding(12.dp),
        cornerRadius = 24.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = Color.Black.copy(alpha = 0.62f), contentColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MirrorIconButton(
                    AppSymbols.Back,
                    stringResource(R.string.action_back),
                ) {
                    onKey(KeyEvent.KEYCODE_BACK)
                }
                MirrorIconButton(AppSymbols.Home, stringResource(R.string.remote_key_home)) { onKey(KeyEvent.KEYCODE_HOME) }
                MirrorIconButton(
                    AppSymbols.RecentTasks,
                    stringResource(R.string.mirror_recent_tasks_desc),
                ) {
                    onKey(KeyEvent.KEYCODE_APP_SWITCH)
                }
                MirrorIconButton(
                    AppSymbols.Power,
                    stringResource(R.string.remote_key_power),
                ) {
                    onKey(KeyEvent.KEYCODE_POWER)
                }
                MirrorIconButton(
                    AppSymbols.VolumeLow,
                    stringResource(R.string.mirror_volume_down_desc),
                ) {
                    onKey(KeyEvent.KEYCODE_VOLUME_DOWN)
                }
                MirrorIconButton(
                    AppSymbols.VolumeUp,
                    stringResource(R.string.mirror_volume_up_desc),
                ) {
                    onKey(KeyEvent.KEYCODE_VOLUME_UP)
                }
            }
            if (keyboardVisible)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        modifier = Modifier.weight(1f),
                        value = inputText,
                        onValueChange = onInputTextChange,
                        singleLine = true,
                        label = stringResource(R.string.mirror_send_text),
                        useLabelAsPlaceholder = true,
                        textStyle = MiuixTheme.textStyles.main.copy(color = Color.White),
                        colors = TextFieldDefaults.textFieldColors(
                            backgroundColor = Color.Black.copy(alpha = 0.45f),
                            labelColor = Color.White.copy(alpha = 0.72f),
                            borderColor = Color.White,
                        ),
                        cursorBrush = SolidColor(Color.White),
                    )
                    MirrorIconButton(
                        icon = AppSymbols.Send,
                        contentDescription = stringResource(R.string.mirror_send_text),
                        enabled = inputText.isNotBlank(),
                        onClick = onSendText,
                    )
                    MirrorIconButton(
                        AppSymbols.Close,
                        stringResource(R.string.mirror_hide_keyboard),
                        onClick = onHideKeyboard,
                    )
                }
        }
    }
}

@Composable
private fun MirrorIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    rotation: Float = 0f,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.rotate(rotation),
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
        )
    }
}

@Composable
private fun MirrorStatus(
    modifier: Modifier,
    status: OperationStatus,
) {
    Card(
        modifier = modifier.widthIn(max = 360.dp).padding(24.dp),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = Color.Black.copy(alpha = 0.72f),
            contentColor = Color.White,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (status) {
                is OperationStatus.Running -> Text(status.text, color = Color.White)
                is OperationStatus.Failed -> {
                    Text(status.text, color = Color(0xFFFF8A80))
                    Text(
                        status.suggestion,
                        color = Color.White.copy(alpha = 0.72f),
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
                else -> Unit
            }
        }
    }
}

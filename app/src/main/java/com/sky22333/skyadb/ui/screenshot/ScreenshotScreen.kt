package com.sky22333.skyadb.ui.screenshot

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.GlassActionButtonDefaults
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import top.yukonga.miuix.kmp.squircle.squircleClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ScreenshotScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: ScreenshotViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        viewModel.saveToUri(context, uri)
    }

    ScreenshotContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onCaptureClick = { viewModel.capture(context) },
        onSaveClick = { saveLauncher.launch(uiState.latestFileName ?: "screenshot.png") },
        onClearClick = viewModel::clearPreview,
    )
}

@Composable
internal fun ScreenshotContent(
    bottomPadding: Dp = 0.dp,
    uiState: ScreenshotUiState,
    onBackClick: () -> Unit,
    onCaptureClick: () -> Unit,
    onSaveClick: () -> Unit,
    onClearClick: () -> Unit,
) {
    val preview = key(uiState.latestLocalPath) {
        produceState<PreviewState>(initialValue = PreviewState.Loading) {
            val image = withContext(Dispatchers.IO) { decodePreviewImage(uiState.latestLocalPath) }
            value = if (image == null) PreviewState.Failed else PreviewState.Ready(image)
        }.value
    }

    AppListPage(
        title = stringResource(R.string.screenshot_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(icon = AppSymbols.Clear, contentDescription = stringResource(R.string.action_clear_preview), onClick = onClearClick, enabled = uiState.latestLocalPath != null)
        },
    ) {
        item(key = "screenshot") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = stringResource(R.string.screenshot_task_title))
                    AppCard(insideMargin = PaddingValues(AppDimens.CardInsidePadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.DialogGap)) {
                            Text(
                                text = uiState.latestFileName ?: stringResource(R.string.screenshot_no_screenshot_yet),
                                style = MiuixTheme.textStyles.headline1,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                            )
                            if (uiState.latestLocalPath != null) {
                                ScreenshotPreview(preview = preview)
                            }
                            OperationStatusView(status = uiState.operationStatus)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.FieldGap),
                ) {
                    GlassActionButton(
                        onClick = onCaptureClick,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = AppSymbols.ScreenCapture, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.nav_screenshot), maxLines = 1)
                    }
                    GlassActionButton(
                        onClick = onSaveClick,
                        enabled = uiState.saveEnabled,
                        colors = GlassActionButtonDefaults.tonalColors(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = AppSymbols.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenshotPreview(preview: PreviewState) {
    when (preview) {
        PreviewState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        PreviewState.Failed -> Text(
            text = stringResource(R.string.screenshot_preview_failed),
            color = MiuixTheme.colorScheme.error,
            style = MiuixTheme.textStyles.footnote1,
        )
        is PreviewState.Ready -> Image(
            bitmap = preview.image,
            contentDescription = stringResource(R.string.screenshot_preview_desc),
            modifier = Modifier.fillMaxWidth().squircleClip(12.dp),
            contentScale = ContentScale.FillWidth,
        )
    }
}

private sealed interface PreviewState {
    data object Loading : PreviewState
    data object Failed : PreviewState
    data class Ready(val image: ImageBitmap) : PreviewState
}

private fun decodePreviewImage(path: String?): ImageBitmap? {
    if (path.isNullOrBlank()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > PreviewMaxSize || bounds.outHeight / sampleSize > PreviewMaxSize) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
    return BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}

private const val PreviewMaxSize = 1600

@Preview(name = "设备截图", showBackground = true, widthDp = 390)
@Composable
private fun ScreenshotContentPreview() {
    AdbManagerTheme {
        ScreenshotContent(
            uiState = ScreenshotUiState(
                latestFileName = "screenshot.png",
                saveEnabled = true,
            ),
            onBackClick = {},
            onCaptureClick = {},
            onSaveClick = {},
            onClearClick = {},
        )
    }
}

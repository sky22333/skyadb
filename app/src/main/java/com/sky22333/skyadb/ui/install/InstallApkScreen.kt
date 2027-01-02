package com.sky22333.skyadb.ui.install

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun InstallApkScreen(
    bottomPadding: Dp = 0.dp,
    onBackClick: () -> Unit,
    viewModel: InstallApkViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        viewModel.onApkSelected(uri)
    }

    InstallApkContent(
        bottomPadding = bottomPadding,
        uiState = uiState,
        onBackClick = onBackClick,
        onPickClick = { picker.launch(arrayOf("*/*")) },
        onInstallClick = viewModel::onInstallClick,
    )
}

@Composable
internal fun InstallApkContent(
    bottomPadding: Dp = 0.dp,
    uiState: InstallApkUiState,
    onBackClick: () -> Unit,
    onPickClick: () -> Unit,
    onInstallClick: () -> Unit,
) {
    val hasApk = uiState.selectedName != null
    AppListPage(
        title = stringResource(R.string.install_apk_title),
        onBack = onBackClick,
        bottomPadding = bottomPadding,
        verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap),
    ) {
        item(key = "pick") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = stringResource(R.string.install_apk_local_title))
                    AppCard(insideMargin = PaddingValues(AppDimens.CardInsidePadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.DialogGap)) {
                            Text(
                                text = uiState.selectedName ?: stringResource(R.string.install_apk_no_file_selected),
                                style = MiuixTheme.textStyles.headline1,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                            )
                            if (uiState.selectedUriText != null) {
                                Text(
                                    text = uiState.selectedUriText,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    style = MiuixTheme.textStyles.footnote1,
                                    maxLines = 2,
                                )
                            }
                            OperationStatusView(status = uiState.operationStatus)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.FieldGap),
                ) {
                    // Highlight whichever step comes next: picking first, then installing.
                    GlassActionButton(
                        onClick = onPickClick,
                        colors = if (hasApk) {
                            GlassActionButtonDefaults.tonalColors()
                        } else {
                            GlassActionButtonDefaults.primaryColors()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_pick_apk), maxLines = 1, style = MiuixTheme.textStyles.button)
                    }
                    GlassActionButton(
                        onClick = onInstallClick,
                        enabled = uiState.installEnabled,
                        colors = if (hasApk) {
                            GlassActionButtonDefaults.primaryColors()
                        } else {
                            GlassActionButtonDefaults.tonalColors()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.nav_install), maxLines = 1, style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Preview(name = "安装 APK", showBackground = true, widthDp = 390)
@Composable
private fun InstallApkContentPreview() {
    AdbManagerTheme {
        InstallApkContent(
            uiState = InstallApkUiState(
                selectedName = "demo.apk",
                selectedUriText = "content://downloads/demo.apk",
                installEnabled = true,
            ),
            onBackClick = {},
            onPickClick = {},
            onInstallClick = {},
        )
    }
}

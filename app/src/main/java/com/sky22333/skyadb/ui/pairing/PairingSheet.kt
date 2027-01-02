package com.sky22333.skyadb.ui.pairing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.GlassInputField
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * Wireless pairing held in a glass bottom sheet over the home page. The sheet owns the pairing
 * view model while it is on screen and resets the draft once the exit animation finishes, so
 * every open starts from a clean form and in-flight pairing work is cancelled on dismissal.
 */
@Composable
fun PairingSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onContinueToConnect: (host: String, connectPort: Int?) -> Unit,
    discoveredHost: String = "",
    discoveredPort: String = "",
    onDiscoveredEndpointConsumed: () -> Unit = {},
    viewModel: PairingViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backdrop = LocalPageBackdrop.current
    val blurActive = LocalBlurActive.current

    LaunchedEffect(discoveredHost, discoveredPort) {
        val port = discoveredPort.toIntOrNull()
        if (discoveredHost.isNotBlank() && port != null) {
            viewModel.onDiscoveredEndpointSelected(discoveredHost, port)
            onDiscoveredEndpointConsumed()
        }
    }

    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.action_wireless_pairing),
        progressiveBlur = blurActive && backdrop != null,
        onDismissRequest = onDismissRequest,
        onDismissFinished = {
            viewModel.reset()
            onDismissFinished()
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .overScrollVertical()
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(innerPadding)
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom),
                )
                .padding(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PairingGuideSection()
            PairingFormSection(
                uiState = uiState,
                onIpChanged = viewModel::onIpChanged,
                onPairingPortChanged = viewModel::onPairingPortChanged,
                onPairingCodeChanged = viewModel::onPairingCodeChanged,
                onPairClick = viewModel::onPairClicked,
                onContinueToConnect = { onContinueToConnect(uiState.ip, uiState.connectPort) },
            )
        }
    }
}

@Composable
private fun PairingGuideSection() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    GlassCard(
        onClick = { expanded = !expanded },
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pairing_guide_title),
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    imageVector = AppSymbols.ChevronBackward,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (expanded) 90f else 270f),
                    contentDescription = stringResource(
                        if (expanded) R.string.action_collapse else R.string.action_expand,
                    ),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GuideStep("1", stringResource(R.string.pairing_guide_step1))
                    GuideStep("2", stringResource(R.string.pairing_guide_step2))
                    GuideStep("3", stringResource(R.string.pairing_guide_step3))
                }
            }
        }
    }
}

@Composable
private fun GuideStep(index: String, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = index,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
        Text(
            text = text,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
    }
}

@Composable
internal fun PairingFormSection(
    uiState: PairingUiState,
    onIpChanged: (String) -> Unit,
    onPairingPortChanged: (String) -> Unit,
    onPairingCodeChanged: (String) -> Unit,
    onPairClick: () -> Unit,
    onContinueToConnect: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(R.string.pairing_info_title))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppDimens.FieldGap),
        ) {
            GlassInputField(
                value = uiState.ip,
                onValueChange = onIpChanged,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.pairing_ip_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            uiState.ipError?.let { FieldError(it) }

            GlassInputField(
                value = uiState.pairingPort,
                onValueChange = onPairingPortChanged,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.pairing_port_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            uiState.portError?.let { FieldError(it) }

            GlassInputField(
                value = uiState.pairingCode,
                onValueChange = onPairingCodeChanged,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.pairing_code_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
            uiState.codeError?.let { FieldError(it) }

            OperationStatusView(status = uiState.operationStatus)
            if (uiState.readyToConnect) {
                GlassActionButton(
                    onClick = onContinueToConnect,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.action_go_connect),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            } else {
                GlassActionButton(
                    onClick = onPairClick,
                    enabled = uiState.pairEnabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.action_start_pairing),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}

@Composable
private fun FieldError(text: String) {
    Text(
        text = text,
        color = MiuixTheme.colorScheme.error,
        style = MiuixTheme.textStyles.footnote1,
        modifier = Modifier.padding(top = 2.dp),
    )
}

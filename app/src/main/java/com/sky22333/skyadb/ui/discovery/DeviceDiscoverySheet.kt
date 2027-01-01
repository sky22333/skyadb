package com.sky22333.skyadb.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.discovery.AdbMdnsEndpoint
import com.sky22333.skyadb.discovery.AdbMdnsServiceType
import com.sky22333.skyadb.discovery.AdbScanResult
import com.sky22333.skyadb.ui.components.AppIcons
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.CardSegment
import com.sky22333.skyadb.ui.components.EmptyState
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.GlassActionButtonDefaults
import com.sky22333.skyadb.ui.components.InlineTextAction
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.theme.LocalBlurActive
import com.sky22333.skyadb.ui.theme.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * LAN discovery held in a glass bottom sheet over the home page. mDNS discovery and an active
 * subnet scan are bound to the sheet's visible lifetime and stop as soon as the sheet leaves
 * composition, so dismissing it never leaves network probes running.
 */
@Composable
fun DiscoverySheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onUseEndpoint: (String, Int) -> Unit,
    onPairEndpoint: (String, Int) -> Unit,
    viewModel: DeviceDiscoveryViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backdrop = LocalPageBackdrop.current
    val blurActive = LocalBlurActive.current

    DisposableEffect(viewModel) {
        viewModel.startDiscovery()
        onDispose { viewModel.stopDiscovery() }
    }

    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.discovery_title),
        progressiveBlur = blurActive && backdrop != null,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        endAction = {
            TopBarAction(
                icon = AppSymbols.Refresh,
                contentDescription = stringResource(R.string.discovery_refresh_network_desc),
                onClick = viewModel::refreshNetwork,
                enabled = !uiState.scanning,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .overScrollVertical()
                .padding(innerPadding)
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom),
                ),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            overscrollEffect = null,
        ) {
            item(key = "mdns-header", contentType = "header") {
                SectionHeader(title = stringResource(R.string.discovery_auto_discovery_title))
            }
            if (uiState.mdnsEndpoints.isEmpty()) {
                item(key = "mdns-status", contentType = "card") {
                    GlassCard(insideMargin = PaddingValues(0.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            MdnsDiscoveryStatus(
                                running = uiState.mdnsRunning,
                                endpoints = uiState.mdnsEndpoints,
                                error = uiState.mdnsError,
                            )
                        }
                    }
                }
            } else {
                item(key = "mdns-status", contentType = "segment") {
                    CardSegment(isFirst = true, isLast = false) {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            MdnsDiscoveryStatus(
                                running = uiState.mdnsRunning,
                                endpoints = uiState.mdnsEndpoints,
                                error = uiState.mdnsError,
                            )
                        }
                    }
                }
                itemsIndexed(
                    uiState.mdnsEndpoints,
                    key = { index, endpoint -> "mdns-${endpoint.type}-${endpoint.host}:${endpoint.port}-$index" },
                    contentType = { _, _ -> "endpoint" },
                ) { index, endpoint ->
                    CardSegment(isFirst = false, isLast = index == uiState.mdnsEndpoints.lastIndex) {
                        Column {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            MdnsEndpointRow(
                                endpoint = endpoint,
                                onUseEndpoint = onUseEndpoint,
                                onPairEndpoint = onPairEndpoint,
                            )
                        }
                    }
                }
            }
            item(key = "scan-header", contentType = "header") {
                Box(Modifier.padding(top = 8.dp)) {
                    SectionHeader(title = stringResource(R.string.discovery_scan_range_title))
                }
            }
            item(key = "scan-control", contentType = "card") {
                GlassCard(insideMargin = PaddingValues(16.dp)) {
                    ScanControlSection(
                        uiState = uiState,
                        onStartScanClick = viewModel::startScan,
                        onStopScanClick = viewModel::stopScan,
                    )
                }
            }
            item(key = "results-header", contentType = "header") {
                Box(Modifier.padding(top = 8.dp)) {
                    SectionHeader(title = stringResource(R.string.discovery_results_title))
                }
            }
            if (uiState.results.isEmpty()) {
                item(key = "results-empty", contentType = "card") {
                    GlassCard(insideMargin = PaddingValues(0.dp)) {
                        EmptyState(
                            title = stringResource(
                                if (uiState.scanning) R.string.discovery_searching else R.string.discovery_no_results,
                            ),
                        )
                    }
                }
            } else {
                itemsIndexed(
                    uiState.results,
                    key = { index, result -> "result-${result.host}:${result.port}-$index" },
                    contentType = { _, _ -> "result" },
                ) { index, result ->
                    CardSegment(isFirst = index == 0, isLast = index == uiState.results.lastIndex) {
                        Column {
                            if (index > 0) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            ScanResultRow(result = result, onUseEndpoint = onUseEndpoint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MdnsDiscoveryStatus(
    running: Boolean,
    endpoints: List<AdbMdnsEndpoint>,
    error: String?,
) {
    when {
        error != null -> Text(
            text = stringResource(R.string.discovery_mdns_error_suffix_format, error),
            color = MiuixTheme.colorScheme.error,
            style = MiuixTheme.textStyles.footnote1,
        )
        endpoints.isNotEmpty() -> Text(
            text = stringResource(R.string.discovery_mdns_found_format, endpoints.size),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
        )
        running -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = stringResource(R.string.discovery_mdns_running),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
        else -> Text(
            text = stringResource(R.string.discovery_mdns_none_found),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}

@Composable
internal fun MdnsEndpointRow(
    endpoint: AdbMdnsEndpoint,
    onUseEndpoint: (String, Int) -> Unit,
    onPairEndpoint: (String, Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(MiuixTheme.colorScheme.tertiaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = endpoint.type.icon(),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onTertiaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = endpoint.name,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${stringResource(endpoint.type.labelRes)} · ${endpoint.endpoint}",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RowTextAction(
            text = stringResource(endpoint.type.actionLabelRes),
            onClick = {
                if (endpoint.type == AdbMdnsServiceType.Pairing) {
                    onPairEndpoint(endpoint.host, endpoint.port)
                } else {
                    onUseEndpoint(endpoint.host, endpoint.port)
                }
            },
        )
    }
}

/** Compact text action for list rows, matching the pairing and USB rows on the home page. */
@Composable
private fun RowTextAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    InlineTextAction(text = text, onClick = onClick, enabled = enabled)
}

private fun AdbMdnsServiceType.icon(): ImageVector {
    return when (this) {
        AdbMdnsServiceType.Pairing -> AppIcons.Wifi
        AdbMdnsServiceType.Connect -> AppSymbols.Link
        AdbMdnsServiceType.Legacy -> AppSymbols.Link
    }
}

@Composable
internal fun ScanControlSection(
    uiState: DeviceDiscoveryUiState,
    onStartScanClick: () -> Unit,
    onStopScanClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = scanRangeDescription(uiState),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
        )
        if (uiState.scanning) {
            LinearProgressIndicator(
                progress = if (uiState.totalCount == 0) 0f else uiState.scannedCount.toFloat() / uiState.totalCount,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(
                    R.string.discovery_scan_progress_format,
                    uiState.scannedCount,
                    uiState.totalCount,
                    uiState.results.size,
                ),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
        OperationStatusView(status = uiState.status, showProgress = false)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassActionButton(
                onClick = onStartScanClick,
                enabled = uiState.network != null && !uiState.scanning,
                modifier = Modifier.weight(1f),
            ) {
                Icon(AppSymbols.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_start_scan), style = MiuixTheme.textStyles.button)
            }
            GlassActionButton(
                onClick = onStopScanClick,
                enabled = uiState.scanning,
                colors = GlassActionButtonDefaults.tonalColors(),
                modifier = Modifier.weight(1f),
            ) {
                Icon(AppSymbols.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_cancel), style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
internal fun ScanResultRow(
    result: AdbScanResult,
    onUseEndpoint: (String, Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(MiuixTheme.colorScheme.tertiaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppSymbols.Link,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onTertiaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = result.endpoint,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${stringResource(result.state.labelRes)} · ${result.latencyMs}ms",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RowTextAction(
            text = stringResource(R.string.action_connect),
            onClick = { onUseEndpoint(result.host, result.port) },
        )
    }
}

@Composable
private fun scanRangeDescription(uiState: DeviceDiscoveryUiState): String {
    if (uiState.networks.isEmpty()) return stringResource(R.string.discovery_connect_wifi_first)
    val parts = ArrayList<String>(uiState.networks.size)
    for (network in uiState.networks) {
        val source = stringResource(network.sourceLabelRes)
        parts += stringResource(R.string.discovery_network_with_source, network.subnetLabel, source)
    }
    return stringResource(
        R.string.discovery_scan_range_format,
        parts.joinToString(", "),
        uiState.ports.joinToString(" / "),
    )
}

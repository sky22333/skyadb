package com.sky22333.skyadb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.sky22333.skyadb.model.ConnectionState
import com.sky22333.skyadb.ui.theme.successColor
import com.sky22333.skyadb.ui.theme.warningColor
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppStatusBadge(
    state: ConnectionState,
    modifier: Modifier = Modifier,
) {
    val color = when (state) {
        ConnectionState.Connected -> successColor()
        ConnectionState.Offline -> warningColor()
        ConnectionState.Disconnected -> MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    Row(
        modifier = modifier
            .squircleBackground(color = color.copy(alpha = 0.14f), cornerRadius = 14.dp)
            .padding(start = 8.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color = color, shape = CircleShape)
                .clearAndSetSemantics {},
        )
        Text(
            text = stringResource(state.labelRes),
            color = color,
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}

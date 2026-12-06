package com.example.ofcapp.feature.clubstats.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppDialog
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.clubstats.presentation.TopPerformerMatchStatsDialogUi
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatMetric
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatsChart
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_close
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TopPerformerMatchStatsDialog(
    state: TopPerformerMatchStatsDialogUi,
    onMetricSelected: (RecentMatchStatMetric) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismiss,
    ) { isWideLayout ->
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(
                if (isWideLayout) DimensionsImplementation.spacing.spacingS else DimensionsImplementation.spacing.spacingXS,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.playerName,
                    modifier = Modifier.weight(1f),
                    style = AppTextStyles.headlineSmall(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.button_close))
                }
            }
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                RecentMatchStatsChart(
                    modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacing3XS),
                    state = state.chartState,
                    onMetricSelected = onMetricSelected,
                )
            }
        }
    }
}

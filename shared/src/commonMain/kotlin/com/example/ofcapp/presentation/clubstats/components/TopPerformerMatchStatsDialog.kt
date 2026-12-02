package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.clubstats.TopPerformerMatchStatsDialogUi
import com.example.ofcapp.presentation.summary.components.RecentMatchStatMetric
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChart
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val isWideLayout = maxWidth >= 720.dp
            Surface(
                modifier = Modifier.fillMaxWidth(if (isWideLayout) 0.65f else 0.94f)
                    .widthIn(max = if (isWideLayout) 1_000.dp else 520.dp)
                    .heightIn(max = maxHeight * 0.88f),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(if (isWideLayout) 24.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isWideLayout) {
                            DimensionsImplementation.spacing.spacingM
                        } else {
                            DimensionsImplementation.spacing.spacingS
                        },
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
                            state = state.chartState,
                            onMetricSelected = onMetricSelected,
                        )
                    }
                }
            }
        }
    }
}

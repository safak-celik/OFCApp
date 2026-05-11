package com.example.ofcapp.screens.clubstats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.resultColor
import com.example.ofcapp.screens.clubstats.resultIcon
import com.example.ofcapp.screens.clubstats.toMatchResult
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_recent_results_empty
import ofcapp.composeapp.generated.resources.club_stats_recent_results_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecentResultsSection(results: List<String>) {
    Text(
        modifier = Modifier.fillMaxWidth().padding(start = DimensionsImplementation.spacing.spacingXS),
        textAlign = TextAlign.Start,
        text = stringResource(Res.string.club_stats_recent_results_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    if (results.isEmpty()) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            text = stringResource(Res.string.club_stats_recent_results_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Surface(
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            results.take(5).forEachIndexed { _, score ->
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = DimensionsImplementation.spacing.spacingXS,
                            vertical = DimensionsImplementation.spacing.spacingXS,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = score,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = score.toMatchResult().resultIcon(),
                        contentDescription = null,
                        tint = score.toMatchResult().resultColor(),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun RecentResultsSectionPreview() {
    RecentResultsSection(
        results = listOf("3:1", "2:2", "0:1", "4:0", "1:1"),
    )
}

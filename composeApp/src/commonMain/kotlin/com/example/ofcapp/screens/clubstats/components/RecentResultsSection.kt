package com.example.ofcapp.screens.clubstats.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.ProClubMatchType
import com.example.ofcapp.screens.clubstats.resultColor
import com.example.ofcapp.screens.clubstats.resultIcon
import com.example.ofcapp.screens.clubstats.toMatchResult
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_match_type_friendlies
import ofcapp.composeapp.generated.resources.club_stats_match_type_league
import ofcapp.composeapp.generated.resources.club_stats_match_type_playoffs
import ofcapp.composeapp.generated.resources.club_stats_recent_results_empty
import ofcapp.composeapp.generated.resources.club_stats_recent_results_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecentResultsSection(
    results: List<String>,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
) {
    var dropdownExpanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (dropdownExpanded) 180f else 0f,
        label = "recentResultsDropdownArrowRotation",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.club_stats_recent_results_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Box {
            TextButton(onClick = { dropdownExpanded = !dropdownExpanded }) {
                Text(
                    text = stringResource(selectedMatchType.labelRes()),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(arrowRotation),
                )
            }
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                shadowElevation = DimensionsImplementation.spacing.spacingXXS,
            ) {
                ProClubMatchType.entries.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(stringResource(type.labelRes())) },
                        onClick = {
                            dropdownExpanded = false
                            if (type != selectedMatchType) onMatchTypeChange(type)
                        },
                    )
                }
            }
        }
    }

    if (isLoadingResults) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
        return
    }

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
        modifier = Modifier.fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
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

@Composable
private fun ProClubMatchType.labelRes(): StringResource = when (this) {
    ProClubMatchType.LEAGUE -> Res.string.club_stats_match_type_league
    ProClubMatchType.PLAYOFFS -> Res.string.club_stats_match_type_playoffs
    ProClubMatchType.FRIENDLIES -> Res.string.club_stats_match_type_friendlies
}

@Preview
@Composable
private fun RecentResultsSectionPreview() {
    RecentResultsSection(
        results = listOf("3:1", "2:2", "0:1", "4:0", "1:1"),
        selectedMatchType = ProClubMatchType.LEAGUE,
        isLoadingResults = false,
        onMatchTypeChange = {},
    )
}

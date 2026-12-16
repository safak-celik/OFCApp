package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_loading
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
private fun skeletonColor(): Color {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(tween(1_100), RepeatMode.Reverse),
        label = "skeletonPulse",
    )
    return MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
}

@Composable
internal fun ClubStatsSkeleton() {
    val label = stringResource(Res.string.club_stats_loading)
    val color = skeletonColor()
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AppCard {
            Column(
                Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                SkeletonLine(color, Modifier.fillMaxWidth(0.7f).height(24.dp))
                SkeletonLine(color, Modifier.fillMaxWidth(0.9f).height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                    repeat(3) { SkeletonLine(color, Modifier.weight(1f).height(64.dp)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
                    Box(Modifier.size(80.dp).background(color, CircleShape))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
                        repeat(3) { SkeletonLine(color, Modifier.fillMaxWidth().height(16.dp)) }
                    }
                }
            }
        }
        repeat(2) { SkeletonClubCard(color) }
    }
}

@Composable
internal fun ClubListSkeleton(label: String) {
    val color = skeletonColor()
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        repeat(3) { SkeletonClubCard(color) }
    }
}

@Composable
private fun SkeletonClubCard(color: Color) {
    AppCard {
        Column(
            Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingM),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            SkeletonLine(color, Modifier.fillMaxWidth(0.7f).height(20.dp))
            SkeletonLine(color, Modifier.fillMaxWidth(0.9f).height(14.dp))
        }
    }
}

@Composable
private fun SkeletonLine(
    color: Color,
    modifier: Modifier,
) {
    Box(modifier.background(color, MaterialTheme.shapes.small))
}

@ComponentPreviews
@Composable
private fun ClubStatsSkeletonPreview() {
    AppPreview { ClubStatsSkeleton() }
}

@ComponentPreviews
@Composable
private fun ClubListSkeletonPreview() {
    AppPreview { ClubListSkeleton("Mannschaften werden geladen") }
}

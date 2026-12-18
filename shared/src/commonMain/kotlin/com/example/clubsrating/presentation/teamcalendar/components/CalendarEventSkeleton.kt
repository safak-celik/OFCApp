package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.calendar_loading
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.SkeletonBlock
import com.example.clubsrating.components.rememberSkeletonColor
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

/** Placeholder cards in the shape of event cards while the events load. */
@Composable
internal fun CalendarEventSkeleton(
    modifier: Modifier = Modifier,
    cardCount: Int = 3,
) {
    val spacing = DimensionsImplementation.spacing
    val color = rememberSkeletonColor()
    val description = stringResource(Res.string.calendar_loading)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
    ) {
        repeat(cardCount) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(spacing.spacingS),
                    verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.spacingS)) {
                        SkeletonBlock(color, Modifier.size(52.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS)) {
                            SkeletonBlock(color, Modifier.width(140.dp).height(18.dp))
                            SkeletonBlock(color, Modifier.width(90.dp).height(24.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.spacingXXS)) {
                        SkeletonBlock(color, Modifier.weight(1f).height(44.dp))
                        SkeletonBlock(color, Modifier.weight(1f).height(44.dp))
                    }
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun CalendarEventSkeletonPreview() {
    AppPreview { CalendarEventSkeleton() }
}

package com.example.clubsrating.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.roster_incomplete_notice
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.team.domain.membership.EaRosterSource
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

/**
 * Wraps a screen that lets a host pick players. If EA did not answer when the players were loaded, opening the screen
 * asks again, and as long as there is no roster at all the list is marked as incomplete.
 */
@Composable
internal fun WithRosterNotice(
    sessionViewModel: TeamSessionViewModel,
    content: @Composable () -> Unit,
) {
    val sourceFlow = remember { PlayerDirectory.observeCurrentClubRosterSource() }
    val source by sourceFlow.collectAsState(initial = null)
    LaunchedEffect(sessionViewModel) {
        if (sourceFlow.first() != EaRosterSource.LIVE) sessionViewModel.onEvent(TeamSessionEvent.RefreshSquad)
    }
    Column(Modifier.fillMaxSize()) {
        if (source == EaRosterSource.MISSING) {
            RosterNotice(
                isRefreshing = sessionViewModel.state.isSquadRefreshing,
                onRetry = { sessionViewModel.onEvent(TeamSessionEvent.RefreshSquad) },
            )
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun RosterNotice(
    isRefreshing: Boolean,
    onRetry: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = spacing.spacingXS)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = spacing.spacingS, end = spacing.spacingXXS),
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.roster_incomplete_notice),
                modifier = Modifier.weight(1f).padding(vertical = spacing.spacingXS),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isRefreshing) {
                CircularProgressIndicator(Modifier.padding(spacing.spacingXS).size(20.dp), strokeWidth = 2.dp)
            } else {
                TextButton(onClick = onRetry, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.common_retry)) }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun RosterNoticePreview() {
    AppPreview { RosterNotice(isRefreshing = false, onRetry = {}) }
}

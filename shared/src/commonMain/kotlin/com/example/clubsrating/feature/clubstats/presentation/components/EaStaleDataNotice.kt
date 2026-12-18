package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_cached_data_notice
import clubsrating.composeapp.generated.resources.common_retry
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.utils.formatLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun EaStaleDataNotice(
    fetchedAt: Instant,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.club_stats_cached_data_notice, formatLocalDateTime(fetchedAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        if (onRetry != null) {
            TextButton(onClick = onRetry, modifier = Modifier.focusRing(CircleShape)) {
                Text(stringResource(Res.string.common_retry))
            }
        }
    }
}

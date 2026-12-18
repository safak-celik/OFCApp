package com.example.clubsrating.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

/** Position badge; the first three are tinted like medals, the others stay neutral. */
@Composable
internal fun RankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tint = when (rank) {
        1 -> AppColors.AccentAmber.copy(alpha = 0.45f)
        2 -> AppColors.AccentAmber.copy(alpha = 0.30f)
        3 -> AppColors.AccentAmber.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.10f)
    }
    Box(
        modifier = modifier
            .size(size)
            .background(tint, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rank.toString(),
            style = if (size >= 32.dp) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@ComponentPreviews
@Composable
private fun RankBadgePreview() {
    AppPreview {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { RankBadge(it) }
            (1..5).forEach { RankBadge(it, size = 36.dp) }
        }
    }
}

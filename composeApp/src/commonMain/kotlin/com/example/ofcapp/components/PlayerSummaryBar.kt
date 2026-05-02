package com.example.ofcapp.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.firebase.PlayerSummary
import kotlin.math.roundToInt

private const val MAX_RATING = 10

@Composable
fun PlayerSummaryBar(
    summary: PlayerSummary,
    place: Int,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
) {
    var hasAnimatedOnce by rememberSaveable(summary.playerName) { mutableStateOf(false) }

    val normalizedAverage = (summary.averageRating / MAX_RATING)
        .coerceIn(0.0, 1.0)
        .toFloat()
    val animatedBarProgress by animateFloatAsState(
        targetValue = if (hasAnimatedOnce) normalizedAverage else 0f,
        animationSpec = tween(
            durationMillis = 750,
            easing = FastOutSlowInEasing
        ),
        label = "playerSummaryBarFill"
    )
    val averageLabel = ((summary.averageRating * 10.0).roundToInt() / 10.0)

    LaunchedEffect(summary.playerName) {
        if (!hasAnimatedOnce) {
            hasAnimatedOnce = true
        }
    }

    val barColor: Color = when {
        summary.averageRating < 3.0 -> Color(0xFFC62828)
        summary.averageRating < 6.0 -> Color(0xFFFF6F00)
        summary.averageRating <= 10.0 -> Color(0xFF2E7D32)
        else -> Color.Black
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 4.dp else 2.dp),
        border = if (isHighlighted) {
            BorderStroke(3.dp, Color.Black)
        } else {
            null
        }
    ) {
        Column(
            Modifier.clickable(onClick = onClick).padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$place. ${summary.playerName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Ø $averageLabel / $MAX_RATING",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Bewertungen: ${summary.ratingCount}",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0xFFE3E3E3))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedBarProgress)
                        .height(22.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(barColor)
                )
            }
        }
    }
}

@Preview
@Composable
fun PlayerSummaryBarPreview() {
    val sampleSummary = PlayerSummary(
        playerName = "Safak",
        averageRating = 7.3,
        ratingCount = 15
    )
    PlayerSummaryBar(summary = sampleSummary, isHighlighted = true, onClick = {}, place = 1)
}

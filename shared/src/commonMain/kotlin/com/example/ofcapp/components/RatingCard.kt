package com.example.ofcapp.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.user.User
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.survey_rating_unselected
import ofcapp.composeapp.generated.resources.survey_rating_value
import org.jetbrains.compose.resources.stringResource

@Composable
fun RatingCard(
    user: User,
    rating: Int,
    onRatingChange: (Int) -> Unit,
) {
    val glass = appGlassPalette()
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = user.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (rating in 1..10) {
                        stringResource(Res.string.survey_rating_value, rating)
                    } else {
                        stringResource(Res.string.survey_rating_unselected)
                    },
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(
                            when {
                                rating in 1..10 -> MaterialTheme.colorScheme.primaryContainer
                                glass.isEnabled -> glass.containerColor.copy(alpha = 0.48f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        )
                        .drawBehind {
                            if (glass.isEnabled && rating !in 1..10) drawRect(glass.glossBrush)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    color = if (rating in 1..10) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            NumberRatingBar(
                selectedRating = rating,
                onRatingSelected = onRatingChange,
            )
        }
    }
}

@Composable
fun NumberRatingBar(
    selectedRating: Int,
    onRatingSelected: (Int) -> Unit,
) {
    val glass = appGlassPalette()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availableColumns = ((maxWidth - 8.dp + 2.dp) / 50.dp).toInt().coerceIn(1, 10)
        val columns = if (availableColumns in 5..9) 5 else availableColumns
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .then(
                    if (glass.isEnabled) {
                        Modifier
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    },
                )
                .selectableGroup()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            (1..10).toList().chunked(columns).forEach { numbers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    numbers.forEach { number ->
                        val isSelected = number == selectedRating
                        val background by animateColorAsState(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else if (glass.isEnabled) glass.containerColor.copy(alpha = 0.48f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            label = "RatingBackground",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(background)
                                .drawBehind {
                                    if (glass.isEnabled) drawRect(glass.glossBrush)
                                }
                                .border(
                                    1.dp,
                                    if (glass.isEnabled) {
                                        background
                                    } else if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(
                                            alpha = 0.3f,
                                        )
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    RoundedCornerShape(8.dp),
                                )
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { onRatingSelected(number) },
                                )
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                text = number.toString(),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
fun RatingCardPreview() {
    val user =
        User(
            hostUser = false,
            name = "Alex",
            rating = 8,
        )

    AppPreview {
        RatingCard(user = user, rating = user.rating, onRatingChange = {})
    }
}

@ComponentPreviews
@Composable
private fun NumberRatingBarPreview() {
    AppPreview { NumberRatingBar(selectedRating = 7, onRatingSelected = {}) }
}

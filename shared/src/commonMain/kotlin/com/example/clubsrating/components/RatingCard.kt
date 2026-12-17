package com.example.clubsrating.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.survey_rating_clear
import clubsrating.composeapp.generated.resources.survey_rating_unselected
import clubsrating.composeapp.generated.resources.survey_rating_value
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.HorizontalSpacerXS
import com.example.clubsrating.domain.model.user.User
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun RatingCard(
    user: User,
    rating: Int,
    onRatingChange: (Int) -> Unit,
    onRatingClear: () -> Unit,
) {
    val style = appDesignStyle()
    val haptics = LocalHapticFeedback.current
    val clearRating = {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        onRatingClear()
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = user.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (rating in 1..10) {
                    ClearableRatingBadge(playerName = user.name, rating = rating, onClear = clearRating)
                } else {
                    Text(
                        text = stringResource(Res.string.survey_rating_unselected),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .background(style.ratingUnselectedColor)
                            .drawBehind { drawRect(style.glossBrush) }
                            .padding(horizontal = DimensionsImplementation.spacing.spacingXS, vertical = DimensionsImplementation.spacing.spacing3XS),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            NumberRatingBar(
                selectedRating = rating,
                onRatingSelected = onRatingChange,
                onRatingClear = clearRating,
            )
        }
    }
}

/** The given rating; tapping it takes the rating back. */
@Composable
private fun ClearableRatingBadge(
    playerName: String,
    rating: Int,
    onClear: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val clearLabel = stringResource(Res.string.survey_rating_clear, playerName)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClickLabel = clearLabel, role = Role.Button, onClick = onClear)
            .padding(horizontal = spacing.spacingXS, vertical = spacing.spacing2XS),
        horizontalArrangement = Arrangement.spacedBy(spacing.spacing3XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.survey_rating_value, rating),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        HorizontalSpacerXS()
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = clearLabel,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

/** Tapping the selected number again calls [onRatingClear]. */
@Composable
fun NumberRatingBar(
    selectedRating: Int,
    onRatingSelected: (Int) -> Unit,
    onRatingClear: () -> Unit,
) {
    val style = appDesignStyle()
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availableWidth =
            maxWidth -
                DimensionsImplementation.spacing.spacingXXS +
                DimensionsImplementation.spacing.spacing4XS
        val availableColumns = (availableWidth / 50.dp).toInt().coerceIn(1, 10)
        val columns = if (availableColumns in 5..9) 5 else availableColumns
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(style.ratingGridBackgroundColor)
                .selectableGroup()
                .padding(DimensionsImplementation.spacing.spacing3XS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
        ) {
            (1..10).toList().chunked(columns).forEach { numbers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
                ) {
                    numbers.forEach { number ->
                        val isSelected = number == selectedRating
                        val background by animateColorAsState(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                style.ratingUnselectedColor
                            },
                            label = "RatingBackground",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(background)
                                .drawBehind { drawRect(style.glossBrush) }
                                .border(
                                    1.dp,
                                    if (isSelected) style.ratingSelectedBorderColor else style.ratingUnselectedBorderColor,
                                    RoundedCornerShape(8.dp),
                                )
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (isSelected) {
                                            onRatingClear()
                                        } else {
                                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            onRatingSelected(number)
                                        }
                                    },
                                )
                                .padding(vertical = DimensionsImplementation.spacing.spacingXXS),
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
        RatingCard(user = user, rating = user.rating, onRatingChange = {}, onRatingClear = {})
    }
}

@ComponentPreviews
@Composable
private fun NumberRatingBarPreview() {
    AppPreview { NumberRatingBar(selectedRating = 7, onRatingSelected = {}, onRatingClear = {}) }
}

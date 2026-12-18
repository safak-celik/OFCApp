package com.example.clubsrating.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.survey_rating_clear
import clubsrating.composeapp.generated.resources.survey_rating_unselected
import clubsrating.composeapp.generated.resources.survey_rating_value
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.domain.model.user.User
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.ratingColor
import org.jetbrains.compose.resources.stringResource

private val INITIAL_CIRCLE_SIZE = 36.dp
private const val SELECTED_SCALE = 1.06f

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
                PlayerInitial(user.name)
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

/** The first letter of the name in a soft circle, so the cards of a long list are easier to tell apart. */
@Composable
private fun PlayerInitial(name: String) {
    Box(
        modifier = Modifier
            .size(INITIAL_CIRCLE_SIZE)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape)
            // The letter only repeats the name next to it.
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercase().orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** The given rating in the colour of its band; tapping it takes the rating back. */
@Composable
private fun ClearableRatingBadge(
    playerName: String,
    rating: Int,
    onClear: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val clearLabel = stringResource(Res.string.survey_rating_clear, playerName)
    val color = ratingColor(rating)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
            .focusRing(CircleShape).clickable(onClickLabel = clearLabel, role = Role.Button, onClick = onClear)
            .padding(start = spacing.spacingS, end = spacing.spacingXS, top = spacing.spacing3XS, bottom = spacing.spacing3XS),
        horizontalArrangement = Arrangement.spacedBy(spacing.spacing3XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.survey_rating_value, rating),
            color = color,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            // The clickable's onClickLabel already says what the badge does; a second description would read it twice.
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = color,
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
                                ratingColor(number)
                            } else {
                                style.ratingUnselectedColor
                            },
                            label = "RatingBackground",
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) SELECTED_SCALE else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "RatingScale",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(8.dp))
                                .background(background)
                                .drawBehind { drawRect(style.glossBrush) }
                                .border(
                                    1.dp,
                                    if (isSelected) style.ratingSelectedBorderColor else style.ratingUnselectedBorderColor,
                                    RoundedCornerShape(8.dp),
                                )
                                .focusRing(RoundedCornerShape(12.dp)).selectable(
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
private fun RatingCardBandsPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
            listOf("Alex" to 9, "Sam" to 6, "Jordan" to 3, "Taylor" to 0).forEach { (name, rating) ->
                RatingCard(
                    user = User(hostUser = false, name = name, rating = rating),
                    rating = rating,
                    onRatingChange = {},
                    onRatingClear = {},
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun NumberRatingBarPreview() {
    AppPreview { NumberRatingBar(selectedRating = 7, onRatingSelected = {}, onRatingClear = {}) }
}

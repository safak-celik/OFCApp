package com.example.ofcapp.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.user.User
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun RatingCard(
    user: User,
    rating: Int,
    onRatingChange: (Int) -> Unit,
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
            Text(user.name, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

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
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availableColumns = ((maxWidth + 8.dp) / 56.dp).toInt().coerceIn(1, 10)
        val columns = if (availableColumns in 5..9) 5 else availableColumns
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (1..10).toList().chunked(columns).forEach { numbers ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    numbers.forEach { number ->
                        val isSelected = number == selectedRating
                        val background by animateColorAsState(
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            label = "RatingBackground",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(background)
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    MaterialTheme.shapes.small,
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
                                style = MaterialTheme.typography.labelLarge,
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

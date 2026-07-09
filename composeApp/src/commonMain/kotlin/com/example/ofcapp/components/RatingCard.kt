package com.example.ofcapp.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.user.User
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.isAppInDarkTheme

@Composable
fun RatingCard(
    user: User,
    rating: Int,
    onRatingChange: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        Column(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
            Text(user.name, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

            // Die neue Zahlen-Leiste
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
    val isDark = isAppInDarkTheme()
    val selectedColor = if (isDark) AppColors.PrimaryDeepColor else AppColors.PrimaryColor

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        (1..10).forEach { number ->
            val isSelected = number == selectedRating

            Box(
                contentAlignment = Alignment.Center,
                modifier =
                Modifier
                    .size(DimensionsImplementation.spacing.spacingL)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            selectedColor
                        } else {
                            Color.Transparent
                        },
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSelected) selectedColor else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    )
                    .clickable { onRatingSelected(number) },
            ) {
                Text(
                    text = number.toString(),
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Preview
@Composable
fun RatingCardPreview() {
    val user =
        User(
            hostUser = false,
            name = "Safak",
            rating = 8,
        )

    RatingCard(
        user = user,
        rating = user.rating,
        onRatingChange = {},
    )
}

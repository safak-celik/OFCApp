package com.example.ofcapp.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.isAppInDarkTheme

@Composable
fun SelectableButton(
    isSelected: Boolean,
    text: String,
    onSelected: () -> Unit,
) {
    val isDark = isAppInDarkTheme()
    val selectedColor = if (isDark) AppColors.PrimaryDeepColor else AppColors.PrimaryColor
    val unselectedBackgroundColor = MaterialTheme.colorScheme.surface
    val unselectedBorderColor = MaterialTheme.colorScheme.outline
    val unselectedTextColor = MaterialTheme.colorScheme.onSurface

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .height(DimensionsImplementation.spacing.spacingL)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) {
                    selectedColor
                } else {
                    unselectedBackgroundColor
                },
            )
            .border(
                width = 1.dp,
                color = if (isSelected) selectedColor else unselectedBorderColor,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable { onSelected() },
    ) {
        Text(
            modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacingXS),
            text = text,
            color = if (isSelected) Color.White else unselectedTextColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Preview
@Composable
private fun SelectableButtonSelectedPreview() {
    SelectableButton(
        isSelected = true,
        text = "Ausgewählt",
        onSelected = {},
    )
}

@Preview
@Composable
private fun SelectableButtonUnselectedPreview() {
    SelectableButton(
        isSelected = false,
        text = "Nicht ausgewählt",
        onSelected = {},
    )
}

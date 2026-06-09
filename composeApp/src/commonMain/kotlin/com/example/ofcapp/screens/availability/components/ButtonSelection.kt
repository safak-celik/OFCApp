package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
fun ButtonSelection(
    text: String,
    isSelected: Boolean,
    onSelected: () -> Unit,
) {
    val isDark = isAppInDarkTheme()
    val selectedColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreen
    val unselectedBgColor = if (isDark) AppColors.NeutralCharcoal else Color.White
    val unselectedBorderColor = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .height(DimensionsImplementation.spacing.spacingXXL)
            .width(DimensionsImplementation.spacing.spacing4XL)
            .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingL))
            .background(if (isSelected) selectedColor else unselectedBgColor)
            .border(
                width = 1.dp,
                color = if (isSelected) selectedColor else unselectedBorderColor,
                shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingL),
            )
            .clickable { onSelected() },
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Preview
@Composable
private fun ButtonSelectionPreview() {
    Box(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS).background(MaterialTheme.colorScheme.background)) {
        ButtonSelection(
            text = "ja",
            isSelected = false,
            onSelected = {},
        )
    }
}

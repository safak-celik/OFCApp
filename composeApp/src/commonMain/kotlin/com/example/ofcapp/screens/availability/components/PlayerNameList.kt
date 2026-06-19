package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppTextStyles

@Composable
fun PlayerNameList(
    playerNames: List<String>,
    textColor: Color,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        playerNames.forEach { playerName ->
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = playerName,
                style = AppTextStyles.bodyMediumSemiBold(),
                color = textColor,
                textAlign = TextAlign.Start,
            )
        }
    }
}

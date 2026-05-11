package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.dimensions.DimensionsImplementation

@Composable
fun InfoCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Text(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun InfoCardPreview() {
    InfoCard("Hallo")
}

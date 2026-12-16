package com.example.clubsrating.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AppGlassSurface(
        modifier = modifier,
    ) { content() }
}

@ComponentPreviews
@Composable
private fun AppCardPreview() {
    AppPreview {
        AppCard {
            Text(
                "Example United",
                modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

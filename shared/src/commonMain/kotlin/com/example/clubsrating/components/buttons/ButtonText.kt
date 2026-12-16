package com.example.clubsrating.components.buttons

import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
internal fun ButtonText(
    text: String,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    NormalButtonText(
        text = text,
        contentColor = contentColor,
        modifier = modifier,
    )
}

@Composable
internal fun NormalButtonText(
    text: String,
    contentColor: Color,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    modifier: Modifier = Modifier,
) {
    BasicText(
        modifier = modifier,
        text = text,
        color = { contentColor },
        style = textStyle.copy(
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold,
        ),
    )
}

@ComponentPreviews
@Composable
private fun ButtonTextPreview() {
    AppPreview { ButtonText(text = "Bestätigen", contentColor = MaterialTheme.colorScheme.onSurface) }
}

@ComponentPreviews
@Composable
private fun NormalButtonTextPreview() {
    AppPreview { NormalButtonText(text = "Abbrechen", contentColor = MaterialTheme.colorScheme.onSurface) }
}

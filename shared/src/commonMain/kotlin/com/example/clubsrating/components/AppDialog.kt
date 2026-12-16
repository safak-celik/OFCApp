package com.example.clubsrating.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.clubsrating.dimensions.DimensionsImplementation

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    paneTitle: String? = null,
    content: @Composable ColumnScope.(isWideLayout: Boolean) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        AppDialogSurface(paneTitle = paneTitle, content = content)
    }
}

@Composable
internal fun AppDialogSurface(
    modifier: Modifier = Modifier,
    paneTitle: String? = null,
    content: @Composable ColumnScope.(isWideLayout: Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val isWideLayout = maxWidth >= 720.dp
        val surfaceModifier = Modifier
            .fillMaxWidth(if (isWideLayout) 0.65f else 0.94f)
            .widthIn(max = if (isWideLayout) 1_000.dp else 520.dp)
            .heightIn(max = maxHeight * 0.88f)
            .then(modifier)
            .then(
                if (paneTitle == null) {
                    Modifier
                } else {
                    Modifier.semantics { this.paneTitle = paneTitle }
                },
            )

        AppGlassSurface(
            modifier = surfaceModifier,
            shape = MaterialTheme.shapes.medium,
            shadowElevation = 6.dp,
            legacyContainerColor = MaterialTheme.colorScheme.surface,
            legacyTonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    if (isWideLayout) DimensionsImplementation.spacing.spacingM else DimensionsImplementation.spacing.spacingS,
                ),
                verticalArrangement = Arrangement.spacedBy(
                    if (isWideLayout) DimensionsImplementation.spacing.spacingS else DimensionsImplementation.spacing.spacingXS,
                ),
            ) {
                content(isWideLayout)
            }
        }
    }
}

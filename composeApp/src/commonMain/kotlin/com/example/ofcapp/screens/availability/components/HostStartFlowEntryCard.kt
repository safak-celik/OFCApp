package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_host_hint
import ofcapp.composeapp.generated.resources.availability_host_start_prepare
import org.jetbrains.compose.resources.stringResource

@Composable
fun HostStartFlowEntryCard(
    isStartLoading: Boolean,
    onStartSetup: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.availability_host_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.availability_host_start_prepare),
                onClick = onStartSetup,
                enabled = !isStartLoading,
            )
        }
    }
}

@Preview
@Composable
private fun HostStartFlowEntryCardPreview() {
    HostStartFlowEntryCard(
        isStartLoading = false,
        onStartSetup = {},
    )
}

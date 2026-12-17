package com.example.clubsrating.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.participant_not_registered
import clubsrating.composeapp.generated.resources.participant_registered
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun RegistrationDot(
    isRegistered: Boolean,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(if (isRegistered) Res.string.participant_registered else Res.string.participant_not_registered)
    Dot(isRegistered, modifier.semantics { contentDescription = description })
}

/** Explains the two [RegistrationDot]s; the hints say what each group can do in the round at hand. */
@Composable
fun RegistrationLegend(
    registeredHint: String,
    notRegisteredHint: String,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            LegendRow(true, stringResource(Res.string.participant_registered), registeredHint)
            LegendRow(false, stringResource(Res.string.participant_not_registered), notRegisteredHint)
        }
    }
}

@Composable
private fun LegendRow(
    isRegistered: Boolean,
    label: String,
    hint: String,
) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(isRegistered)
        Text(
            text = "$label · $hint",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Dot(
    isRegistered: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = if (isRegistered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Box(modifier = modifier.size(10.dp).background(color, CircleShape))
}

@ComponentPreviews
@Composable
private fun RegistrationLegendPreview() {
    AppPreview { RegistrationLegend("kann abstimmen", "wird nur bewertet") }
}

@ComponentPreviews
@Composable
private fun RegistrationLegendGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            RegistrationLegend("kann abstimmen", "wird nur bewertet")
        }
    }
}

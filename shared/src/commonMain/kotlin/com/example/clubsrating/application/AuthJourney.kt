package com.example.clubsrating.application

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.journey_join_account
import clubsrating.composeapp.generated.resources.journey_join_account_hint
import clubsrating.composeapp.generated.resources.journey_join_account_hint_team
import clubsrating.composeapp.generated.resources.journey_join_code
import clubsrating.composeapp.generated.resources.journey_join_code_hint
import clubsrating.composeapp.generated.resources.journey_register_account_hint
import clubsrating.composeapp.generated.resources.journey_register_club
import clubsrating.composeapp.generated.resources.journey_register_club_hint
import clubsrating.composeapp.generated.resources.journey_step
import com.example.clubsrating.dimensions.DimensionsImplementation
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the user chose on the welcome screen; it decides titles, step hints and where the flow continues. */
internal enum class AuthIntent { SIGN_IN, REGISTER_TEAM, JOIN_WITH_CODE }

internal data class JourneyStep(
    val number: Int,
    val total: Int,
    val label: StringResource,
    val hint: StringResource,
    /** Variant of [hint] that names the team once it is known (takes the team name as its only argument). */
    val hintWithTeam: StringResource? = null,
)

internal object AuthJourney {
    // The account step offers registration and sign-in, so its label names both.
    val registerAccount = JourneyStep(1, 2, Res.string.journey_join_account, Res.string.journey_register_account_hint)
    val registerClub = JourneyStep(2, 2, Res.string.journey_register_club, Res.string.journey_register_club_hint)
    val joinCode = JourneyStep(1, 2, Res.string.journey_join_code, Res.string.journey_join_code_hint)
    val joinAccount = JourneyStep(
        2,
        2,
        Res.string.journey_join_account,
        Res.string.journey_join_account_hint,
        Res.string.journey_join_account_hint_team,
    )
}

/**
 * Compact progress banner below the top bar: "Step 1 of 2 · Create account" and what comes next. This is the only
 * place that explains the journey, the screens below keep to their own task.
 */
@Composable
internal fun JourneyStepBanner(
    step: JourneyStep,
    modifier: Modifier = Modifier,
    teamName: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
            .padding(horizontal = DimensionsImplementation.spacing.spacingS, vertical = DimensionsImplementation.spacing.spacingXXS),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(step.total) { index ->
                val color = if (index < step.number) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color))
            }
        }
        Text(
            text = stringResource(Res.string.journey_step, step.number, step.total) + " · " + stringResource(step.label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        val namedHint = step.hintWithTeam
        Text(
            text = if (teamName != null && namedHint != null) stringResource(namedHint, teamName) else stringResource(step.hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

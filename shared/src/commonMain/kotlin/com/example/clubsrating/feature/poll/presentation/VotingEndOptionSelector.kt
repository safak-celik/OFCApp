package com.example.clubsrating.feature.poll.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.voting_end_after_five_minutes
import clubsrating.composeapp.generated.resources.voting_end_option_title
import clubsrating.composeapp.generated.resources.voting_end_when_all_voted
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import org.jetbrains.compose.resources.stringResource

@Composable
fun VotingEndOptionSelector(
    selected: VotingEndOption,
    enabled: Boolean,
    onSelected: (VotingEndOption) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        Text(
            text = stringResource(Res.string.voting_end_option_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        FilterButton(
            options = VotingEndOption.entries,
            selected = selected,
            label = { option ->
                stringResource(
                    when (option) {
                        VotingEndOption.AFTER_FIVE_MINUTES -> Res.string.voting_end_after_five_minutes
                        VotingEndOption.WHEN_ALL_VOTED -> Res.string.voting_end_when_all_voted
                    },
                )
            },
            onSelected = onSelected,
            enabled = enabled,
        )
    }
}

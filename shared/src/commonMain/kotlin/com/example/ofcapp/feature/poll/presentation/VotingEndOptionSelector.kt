package com.example.ofcapp.feature.poll.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ofcapp.components.buttons.FilterButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.poll.domain.model.VotingEndOption
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.voting_end_after_five_minutes
import ofcapp.composeapp.generated.resources.voting_end_option_title
import ofcapp.composeapp.generated.resources.voting_end_when_all_voted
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

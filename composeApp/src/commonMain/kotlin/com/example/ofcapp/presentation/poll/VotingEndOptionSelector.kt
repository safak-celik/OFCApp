package com.example.ofcapp.presentation.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.SelectableButton
import com.example.ofcapp.domain.model.VotingEndOption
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
        Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = stringResource(Res.string.voting_end_option_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VotingEndOption.entries.forEach { option ->
                SelectableButton(
                    isSelected = selected == option,
                    text = stringResource(
                        when (option) {
                            VotingEndOption.AFTER_FIVE_MINUTES -> Res.string.voting_end_after_five_minutes
                            VotingEndOption.WHEN_ALL_VOTED -> Res.string.voting_end_when_all_voted
                        },
                    ),
                    onSelected = { onSelected(option) },
                    enabled = enabled,
                )
            }
        }
    }
}

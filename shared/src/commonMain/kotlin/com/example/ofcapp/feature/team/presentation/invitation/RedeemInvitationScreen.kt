package com.example.ofcapp.feature.team.presentation.invitation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.team.presentation.TeamStatusText
import com.example.ofcapp.feature.team.presentation.TeamTextField
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.account_error
import ofcapp.composeapp.generated.resources.team_open_button
import ofcapp.composeapp.generated.resources.team_redeem_already_member
import ofcapp.composeapp.generated.resources.team_redeem_description
import ofcapp.composeapp.generated.resources.team_redeem_done_description
import ofcapp.composeapp.generated.resources.team_redeem_done_title
import ofcapp.composeapp.generated.resources.team_redeem_expired
import ofcapp.composeapp.generated.resources.team_redeem_invalid
import ofcapp.composeapp.generated.resources.team_redeem_invalid_format
import ofcapp.composeapp.generated.resources.team_redeem_label
import ofcapp.composeapp.generated.resources.team_redeem_submit
import ofcapp.composeapp.generated.resources.team_redeem_title
import ofcapp.composeapp.generated.resources.team_redeem_too_many
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RedeemInvitationRoot(
    viewModel: RedeemInvitationViewModel,
    onAccountRequired: (code: String, teamName: String?) -> Unit,
    onFinished: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.REDEEM_INVITATION)
    val state = viewModel.state
    val currentOnAccountRequired by rememberUpdatedState(onAccountRequired)
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(state.isFinishRequested) {
        if (!state.isFinishRequested) return@LaunchedEffect
        viewModel.onEvent(RedeemInvitationEvent.ConsumeFinish)
        currentOnFinished()
    }
    LaunchedEffect(state.accountRequiredCode) {
        val code = state.accountRequiredCode ?: return@LaunchedEffect
        val teamName = state.accountRequiredTeamName
        viewModel.onEvent(RedeemInvitationEvent.ConsumeAccountRequired)
        currentOnAccountRequired(code, teamName)
    }
    RedeemInvitationScreen(
        state = state,
        onEvent = viewModel::onEvent,
    )
}

@Composable
internal fun RedeemInvitationScreen(
    state: RedeemInvitationViewState,
    onEvent: (RedeemInvitationEvent) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        val joined = state.joinedTeam
        if (joined != null) {
            AppStateHeader(
                title = stringResource(Res.string.team_redeem_done_title),
                description = stringResource(Res.string.team_redeem_done_description, joined.displayName, joined.playerName),
                icon = Icons.Rounded.Check,
            )
            PrimaryButton(
                text = stringResource(Res.string.team_open_button),
                enabled = !state.isBusy,
                isLoading = state.isBusy,
                onClick = { onEvent(RedeemInvitationEvent.OpenTeam) },
                modifier = Modifier.fillMaxWidth(),
            )
            return@Column
        }
        AppStateHeader(
            title = stringResource(Res.string.team_redeem_title),
            description = stringResource(Res.string.team_redeem_description),
            icon = Icons.Rounded.Key,
            compact = true,
        )
        TeamTextField(
            value = state.code,
            onValueChange = { onEvent(RedeemInvitationEvent.CodeChanged(it)) },
            label = stringResource(Res.string.team_redeem_label),
            enabled = !state.isBusy,
            capitalization = KeyboardCapitalization.Characters,
        )
        state.message?.let { message ->
            TeamStatusText(
                text = stringResource(
                    when (message) {
                        RedeemMessage.INVALID_FORMAT -> Res.string.team_redeem_invalid_format
                        RedeemMessage.INVALID -> Res.string.team_redeem_invalid
                        RedeemMessage.EXPIRED -> Res.string.team_redeem_expired
                        RedeemMessage.ALREADY_MEMBER -> Res.string.team_redeem_already_member
                        RedeemMessage.TOO_MANY_ATTEMPTS -> Res.string.team_redeem_too_many
                        RedeemMessage.ERROR -> Res.string.account_error
                    },
                ),
                isError = true,
            )
        }
        if (state.isBusy) CircularProgressIndicator()
        PrimaryButton(
            text = stringResource(Res.string.team_redeem_submit),
            enabled = state.canSubmit,
            onClick = { onEvent(RedeemInvitationEvent.Submit) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

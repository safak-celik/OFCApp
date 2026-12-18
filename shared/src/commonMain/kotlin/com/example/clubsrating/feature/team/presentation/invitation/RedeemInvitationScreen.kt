package com.example.clubsrating.feature.team.presentation.invitation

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_error
import clubsrating.composeapp.generated.resources.team_open_button
import clubsrating.composeapp.generated.resources.team_redeem_already_member
import clubsrating.composeapp.generated.resources.team_redeem_description
import clubsrating.composeapp.generated.resources.team_redeem_done_description
import clubsrating.composeapp.generated.resources.team_redeem_done_title
import clubsrating.composeapp.generated.resources.team_redeem_expired
import clubsrating.composeapp.generated.resources.team_redeem_invalid
import clubsrating.composeapp.generated.resources.team_redeem_invalid_format
import clubsrating.composeapp.generated.resources.team_redeem_label
import clubsrating.composeapp.generated.resources.team_redeem_submit
import clubsrating.composeapp.generated.resources.team_redeem_title
import clubsrating.composeapp.generated.resources.team_redeem_too_many
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.team.presentation.TeamStatusText
import com.example.clubsrating.feature.team.presentation.TeamTextField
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
    ReportActionError(
        key = "team_redeem",
        error = state.failure?.takeIf { state.message == RedeemMessage.ERROR }?.let { ScreenError(it.error) },
        occurrence = state.failure?.id,
        onDismiss = { onEvent(RedeemInvitationEvent.DismissError) },
        onRetry = { onEvent(RedeemInvitationEvent.Submit) },
    )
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
            onDone = { if (state.canSubmit) onEvent(RedeemInvitationEvent.Submit) },
        )
        state.message?.takeUnless { it == RedeemMessage.ERROR }?.let { message ->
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
        if (state.isBusy) LoadingSpinner()
        PrimaryButton(
            text = stringResource(Res.string.team_redeem_submit),
            enabled = state.canSubmit,
            onClick = { onEvent(RedeemInvitationEvent.Submit) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

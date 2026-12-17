package com.example.clubsrating.presentation.home

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChartState
import com.example.clubsrating.feature.poll.presentation.PollViewState
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewState
import com.example.clubsrating.presentation.summary.details.PlayerRatingEntryUi

data class HomePlayerStatsUi(val goals: Int, val assists: Int, val passSuccessRate: Int, val tackleSuccessRate: Int? = null)

internal data class HomeVotingUiState(
    val currentPollId: String? = null,
    val isPollVotingActive: Boolean = false,
    val hasUserVotedInPoll: Boolean = false,
    val isPotdVotingActive: Boolean = false,
    val isPollVoteMissing: Boolean = false,
    val isPotdVoteMissing: Boolean = false,
) {
    val isVotingActive: Boolean
        get() = isPollVotingActive || isPotdVotingActive

    val isVoteMissing: Boolean
        get() = isPollVoteMissing || isPotdVoteMissing
}

/** A vote only counts as missing once the server has answered, otherwise the FAB would pulse briefly after every start. */
internal fun homeVotingUiState(
    poll: PollViewState,
    potd: PotdViewState,
): HomeVotingUiState = HomeVotingUiState(
    currentPollId = poll.currentPollId,
    isPollVotingActive = poll.votingStatus.isVotingActive,
    hasUserVotedInPoll = poll.votingStatus.hasUserVoted,
    isPotdVotingActive = potd.isVotingActive,
    isPollVoteMissing = poll.votingStatus.isVotingActive &&
        poll.votingStatus.isVoteStatusResolved &&
        !poll.votingStatus.hasUserVoted &&
        poll.isCurrentUserSelectedParticipant,
    isPotdVoteMissing = potd.isVotingActive &&
        potd.isVoteStatusResolved &&
        !potd.hasUserVoted &&
        potd.isCurrentUserSelectedParticipant,
)

data class HomeViewState(
    val playerName: String,
    val isHostUser: Boolean,
    val playerStats: HomePlayerStatsUi?,
    val chartEntries: List<PlayerRatingEntryUi>,
    val isLoading: Boolean,
    val error: AppError?,
    val recentMatchStats: RecentMatchStatsChartState = RecentMatchStatsChartState(),
    val isRefreshing: Boolean = false,
) : BaseViewState {
    val screenError: ScreenError?
        get() = error?.let { ScreenError(it, hasData = playerStats != null || chartEntries.isNotEmpty()) }

    companion object {
        fun empty(playerName: String = ""): HomeViewState = HomeViewState(
            playerName = playerName,
            playerStats = null,
            isHostUser = false,
            chartEntries = emptyList(),
            isLoading = true,
            error = null,
        )
    }
}

package com.example.ofcapp.presentation.poll

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.poll.playeroftheday.PotdParticipantSelectionScreenContent
import com.example.ofcapp.presentation.poll.playeroftheday.PotdScreenContent
import com.example.ofcapp.presentation.previewPollState
import com.example.ofcapp.presentation.previewPotdState
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.survey.SurveyScreenContent
import com.example.ofcapp.presentation.survey.SurveyScreenViewState
import com.example.ofcapp.utils.AppTheme
import kotlin.test.Test
import kotlin.test.assertTrue

class VotingStateRenderingTest {
    @Test
    fun stateHeadersSupportSmallScreensLargeTextAndBothThemes() {
        val poll = previewPollState().copy(isHostStatusResolved = true)
        val potd = previewPotdState().copy(isHostStatusResolved = true)
        val screens = listOf<@Composable () -> Unit>(
            {
                SurveyScreenContent(
                    SurveyScreenViewState.empty().copy(isEligibilityResolved = true, isCurrentUserEligibleForCurrentPoll = false),
                    {},
                    { _, _ -> },
                )
            },
            { PotdScreenContent(potd.copy(hasUserVoted = true), {}) },
            { PotdScreenContent(potd.copy(hasUserVoted = false, isVotingActive = true, isCurrentUserHost = true), {}) },
            {
                PotdScreenContent(
                    potd.copy(
                        hasUserVoted = false,
                        isVotingActive = true,
                        isCurrentUserHost = false,
                        isVoteStatusResolved = true,
                        selectedParticipants = emptyList(),
                    ),
                    {},
                )
            },
            { PollParticipantSelectionScreenContent(poll.copy(isCurrentUserHost = false), {}) },
            { PollParticipantSelectionScreenContent(poll.copy(hostStatusError = "Offline"), {}) },
            {
                PollParticipantSelectionScreenContent(
                    poll.copy(isCurrentUserHost = true, votingStatus = poll.votingStatus.copy(isVotingActive = true)),
                    {},
                )
            },
            { PotdParticipantSelectionScreenContent(potd.copy(isCurrentUserHost = false), {}) },
            { PotdParticipantSelectionScreenContent(potd.copy(isCurrentUserHost = true, isVotingActive = true), {}) },
        )
        for (dark in listOf(false, true)) {
            for (screen in screens) {
                val scene = ImageComposeScene(width = 640, height = 800, density = Density(2f, 1.5f)) {
                    AppTheme(ProfileThemeColorMode.GREEN, dark) { screen() }
                }
                try {
                    scene.render(0L).close()
                    scene.render(1_000_000_000L).use { image ->
                        checkNotNull(image.encodeToData()).use { assertTrue(it.bytes.isNotEmpty()) }
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }
}

package com.example.ofcapp.presentation.home

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStats
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.firebase.PollViewState
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import com.example.ofcapp.utils.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class HomeScreenRefreshTest {
    @Test
    fun pullRefreshWorksWithEmptyAndChartOnlyContentAndIgnoresPullsWhileRefreshing() {
        val emptyState = HomeViewState.empty("Alex").copy(isLoading = false)
        val chartState = emptyState.copy(
            recentMatchStats = RecentMatchStatsChartState.fromResult(
                RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(null, 3, 1, 80)), emptyList()),
            ),
        )
        listOf(emptyState, chartState, emptyState.copy(isLoading = true, isRefreshing = true)).forEach { state ->
            var refreshCount = 0
            val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f)) {
                AppTheme(ProfileThemeColorMode.GREEN, false) {
                    HomeScreenContent(
                        state = state,
                        pollState = PollViewState(),
                        potdState = PotdViewState(),
                        onPollClick = {},
                        onPotdClick = {},
                        onCalendarClick = {},
                        onDismissCalendarInvitation = {},
                        onRefresh = { refreshCount++ },
                    )
                }
            }
            try {
                var timeNanos = 0L
                fun renderFrame() {
                    timeNanos += 16_000_000L
                    scene.render(timeNanos).close()
                }
                repeat(5) { renderFrame() }
                scene.sendPointerEvent(
                    PointerEventType.Press,
                    Offset(180f, 80f),
                    timeMillis = timeNanos / 1_000_000,
                    type = PointerType.Touch,
                )
                renderFrame()
                repeat(30) { step ->
                    scene.sendPointerEvent(
                        PointerEventType.Move,
                        Offset(180f, 80f + (step + 1) * 16f),
                        timeMillis = timeNanos / 1_000_000,
                        type = PointerType.Touch,
                    )
                    renderFrame()
                }
                scene.sendPointerEvent(
                    PointerEventType.Release,
                    Offset(180f, 560f),
                    timeMillis = timeNanos / 1_000_000,
                    type = PointerType.Touch,
                )
                repeat(30) { renderFrame() }
                assertEquals(if (state.isRefreshing) 0 else 1, refreshCount, "state=$state")
            } finally {
                scene.close()
            }
        }
    }
}

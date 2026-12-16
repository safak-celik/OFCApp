package com.example.clubsrating.presentation.home

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.domain.model.home.HomeDashboard
import com.example.clubsrating.domain.model.home.HomeRatingGroup
import com.example.clubsrating.domain.usecase.home.LoadHomeDashboardUseCase
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChartState
import com.example.clubsrating.presentation.summary.details.IndividualRatingUi
import com.example.clubsrating.presentation.summary.details.PlayerRatingEntryUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class HomeViewModel(
    private val playerName: String,
    private val loadHomeDashboardUseCase: LoadHomeDashboardUseCase,
    initialState: HomeViewState = HomeViewState.empty(playerName),
) : BaseViewModel<HomeViewState, HomeScreenEvent>(initialState = initialState) {
    private var loadJob: Job? = null
    private var dashboard: HomeDashboard? = null

    init {
        loadHomeData()
    }

    override fun onEvent(event: HomeScreenEvent) {
        when (event) {
            HomeScreenEvent.Refresh -> loadHomeData(isRefresh = true)
            HomeScreenEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
            is HomeScreenEvent.SelectMatchStatMetric -> updateState {
                copy(recentMatchStats = recentMatchStats.selectMetric(event.metric))
            }
        }
    }

    private fun loadHomeData(isRefresh: Boolean = false) {
        if (loadJob?.isActive == true) return
        updateState {
            copy(
                isLoading = true,
                isRefreshing = isRefresh,
                errorMessage = null,
            )
        }

        loadJob = viewModelScope.launch {
            val result = loadHomeDashboardUseCase(
                playerName = playerName,
                isRefresh = isRefresh,
                previous = dashboard,
            )
            dashboard = result
            updateState {
                copy(
                    playerName = result.playerName,
                    isHostUser = result.isHostUser ?: isHostUser,
                    playerStats = result.playerStats?.let {
                        HomePlayerStatsUi(
                            goals = it.goals,
                            assists = it.assists,
                            passSuccessRate = it.passSuccessRate,
                            tackleSuccessRate = it.tackleSuccessRate,
                        )
                    } ?: playerStats,
                    chartEntries = result.ratingGroups?.map { it.toUi() } ?: chartEntries,
                    recentMatchStats = RecentMatchStatsChartState.fromResult(
                        result.recentMatches,
                        recentMatchStats.selectedMetric,
                    ),
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = result.errorMessage,
                )
            }
        }
    }
}

private fun HomeRatingGroup.toUi(): PlayerRatingEntryUi = PlayerRatingEntryUi(
    pollId = pollId,
    createdAtLabel = formatEuropeanDateTime(createdAtMs),
    ratingLabel = representativeRating.toString(),
    showDividerBelow = false,
    ratings = ratings.map { IndividualRatingUi(it.value, it.isValid) },
    average = average,
    isValid = isValid,
    invalidReason = null,
)

private fun formatEuropeanDateTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Unbekannt"

    return runCatching {
        val dateTime =
            Instant.fromEpochMilliseconds(epochMillis)
                .toLocalDateTime(TimeZone.of("Europe/Berlin"))

        val day = dateTime.day.toString()
        val month =
            when (dateTime.month.number) {
                1 -> "Januar"
                2 -> "Februar"
                3 -> "März"
                4 -> "April"
                5 -> "Mai"
                6 -> "Juni"
                7 -> "Juli"
                8 -> "August"
                9 -> "September"
                10 -> "Oktober"
                11 -> "November"
                12 -> "Dezember"
                else -> return@runCatching "Unbekannt"
            }
        val year = dateTime.year
        val hour = dateTime.hour.toString().padStart(2, '0')
        val minute = dateTime.minute.toString().padStart(2, '0')

        "$day $month $year, $hour:$minute"
    }.getOrElse { "Unbekannt" }
}

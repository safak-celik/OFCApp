package com.example.ofcapp.presentation.home

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.usecase.clubstats.LoadRecentPlayerMatchStatsUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.RatingOutlierPolicy
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import com.example.ofcapp.presentation.summary.details.IndividualRatingUi
import com.example.ofcapp.presentation.summary.details.PlayerRatingEntryUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class HomeViewModel(
    private val playerName: String,
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase,
    private val clubStatsRepository: ClubStatsRepository,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val loadRecentPlayerMatchStatsUseCase: LoadRecentPlayerMatchStatsUseCase,
    initialState: HomeViewState = HomeViewState.empty(playerName),
) : BaseViewModel<HomeViewState, HomeScreenEvent>(initialState = initialState) {
    private var loadJob: Job? = null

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
            val ratingsDeferred = async { loadPlayerRatingsUseCase(playerName) }
            val statsDeferred = async { clubStatsRepository.loadPlayerStats(playerName) }
            val sessionDeferred = async { restoreSessionUseCase() }
            val recentMatchesDeferred = async { loadRecentPlayerMatchStatsUseCase(playerName) }

            val ratingsResult = ratingsDeferred.await()
            val statsResult = statsDeferred.await()
            val sessionResult = sessionDeferred.await()
            val recentMatchesResult = recentMatchesDeferred.await()
            val session = sessionResult.getOrNull()

            val chartEntries = ratingsResult.getOrNull()?.toChartEntries()?.take(5)
            val playerStats = statsResult.getOrNull()?.let {
                HomePlayerStatsUi(
                    goals = it.goals,
                    assists = it.assists,
                    passSuccessRate = it.passSuccessRate,
                )
            }

            val combinedErrorMessage = listOfNotNull(
                ratingsResult.exceptionOrNull()?.message,
                statsResult.exceptionOrNull()?.message,
                sessionResult.exceptionOrNull()?.message,
                recentMatchesResult.errors.firstOrNull().takeIf { isRefresh },
            ).firstOrNull()

            updateState {
                copy(
                    playerName = session?.playerName.orEmpty().ifBlank { playerName },
                    isHostUser = if (sessionResult.isSuccess) session?.isHost == true else isHostUser,
                    playerStats = playerStats ?: this.playerStats,
                    chartEntries = chartEntries ?: this.chartEntries,
                    recentMatchStats = RecentMatchStatsChartState.fromResult(
                        if (recentMatchesResult.matches.isEmpty() && recentMatchesResult.errors.isNotEmpty()) {
                            recentMatchesResult.copy(matches = recentMatchStats.matches)
                        } else {
                            recentMatchesResult
                        },
                        recentMatchStats.selectedMetric,
                    ),
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = combinedErrorMessage,
                )
            }
        }
    }
}

private fun List<PlayerRatingEntry>.toChartEntries(): List<PlayerRatingEntryUi> {
    if (isEmpty()) return emptyList()

    val outlierEntries = this.map { it.toOutlierEntry() }
    val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(outlierEntries)

    return this
        .groupBy { entry -> entry.pollId.ifBlank { "fallback-${entry.createdAtMs}" } }
        .values
        .sortedByDescending { pollEntries -> pollEntries.maxOfOrNull { it.createdAtMs } ?: Long.MIN_VALUE }
        .map { pollEntries ->
            val sortedPollEntries = pollEntries.sortedByDescending { it.rating }
            val ratings =
                sortedPollEntries.map { entry ->
                    IndividualRatingUi(
                        value = entry.rating,
                        isValid = RatingOutlierPolicy.entryKey(entry.toOutlierEntry()) !in invalidKeys,
                    )
                }
            val validRatings =
                sortedPollEntries
                    .filter { entry -> RatingOutlierPolicy.entryKey(entry.toOutlierEntry()) !in invalidKeys }
                    .map { it.rating }
            val representativeEntry = pollEntries.maxByOrNull { it.createdAtMs } ?: pollEntries.first()

            PlayerRatingEntryUi(
                pollId = representativeEntry.pollId,
                createdAtLabel = formatEuropeanDateTime(representativeEntry.createdAtMs),
                ratingLabel = representativeEntry.rating.toString(),
                showDividerBelow = false,
                ratings = ratings,
                average = if (validRatings.isEmpty()) 0.0 else validRatings.average(),
                isValid = validRatings.isNotEmpty(),
                invalidReason = null,
            )
        }
}

private fun PlayerRatingEntry.toOutlierEntry(): com.example.ofcapp.firebase.PlayerRatingEntry = com.example.ofcapp.firebase.PlayerRatingEntry(
    playerName = playerName,
    rating = rating,
    voterId = voterId,
    pollId = pollId,
    createdAtMs = createdAtMs,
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

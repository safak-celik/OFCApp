package com.example.ofcapp.screens.home

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.firebase.PlayerRatingEntry
import com.example.ofcapp.firebase.RatingOutlierPolicy
import com.example.ofcapp.screens.clubstats.ClubStatsRepository
import com.example.ofcapp.screens.summary.details.IndividualRatingUi
import com.example.ofcapp.screens.summary.details.PlayerRatingEntryUi
import com.example.ofcapp.usecases.LoadPlayerRatingsUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class HomeViewModel(
    private val playerName: String,
    private val clubKey: String,
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase,
    private val clubStatsRepository: ClubStatsRepository,
    initialState: HomeViewState = HomeViewState.empty(playerName),
) : BaseViewModel<HomeViewState, HomeScreenEvent>(initialState = initialState) {

    init {
        loadHomeData()
    }

    override fun onEvent(event: HomeScreenEvent) {
        when (event) {
            HomeScreenEvent.Refresh -> loadHomeData()
            HomeScreenEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
        }
    }

    private fun loadHomeData() {
        updateState {
            copy(
                playerName = playerName,
                clubKey = clubKey,
                isLoading = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val ratingsDeferred = async { loadPlayerRatingsUseCase(playerName) }
            val statsDeferred = async { clubStatsRepository.loadPlayerStats(playerName) }

            val ratingsResult = ratingsDeferred.await()
            val statsResult = statsDeferred.await()

            val chartEntries = ratingsResult.getOrNull()?.toChartEntries()?.take(5).orEmpty()
            val playerStats = statsResult.getOrNull()?.let {
                HomePlayerStatsUi(
                    goals = it.goals,
                    assists = it.assists,
                )
            }

            val combinedErrorMessage = listOfNotNull(
                ratingsResult.exceptionOrNull()?.message,
                statsResult.exceptionOrNull()?.message,
            ).firstOrNull()

            updateState {
                copy(
                    playerName = playerName,
                    clubKey = clubKey,
                    playerStats = playerStats,
                    chartEntries = chartEntries,
                    isLoading = false,
                    errorMessage = combinedErrorMessage,
                )
            }
        }
    }
}

private fun List<PlayerRatingEntry>.toChartEntries(): List<PlayerRatingEntryUi> {
    if (isEmpty()) return emptyList()

    val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(this)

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
                        isValid = RatingOutlierPolicy.entryKey(entry) !in invalidKeys,
                    )
                }
            val validRatings =
                sortedPollEntries
                    .filter { entry -> RatingOutlierPolicy.entryKey(entry) !in invalidKeys }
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

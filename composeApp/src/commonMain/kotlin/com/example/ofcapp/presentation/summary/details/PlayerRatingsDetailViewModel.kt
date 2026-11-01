package com.example.ofcapp.presentation.summary.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.usecase.clubstats.LoadRecentPlayerMatchStatsUseCase
import com.example.ofcapp.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.ofcapp.domain.usecase.potd.LoadPlayerPotdTitlesCountUseCase
import com.example.ofcapp.firebase.RatingOutlierPolicy
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

class PlayerRatingsDetailViewModel(
    private val playerName: String,
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase,
    private val loadPlayerPotdTitlesCountUseCase: LoadPlayerPotdTitlesCountUseCase,
    private val loadRecentPlayerMatchStatsUseCase: LoadRecentPlayerMatchStatsUseCase,
    initialState: PlayerRatingsDetailViewState = PlayerRatingsDetailViewState.empty(playerName),
) : BaseViewModel<PlayerRatingsDetailViewState, PlayerRatingsDetailScreenEvent>(
    initialState = initialState,
) {
    private data class RatedEntry(val entry: PlayerRatingEntry, val isValid: Boolean, val invalidReason: String? = null)

    private data class PollRatingsUi(val ratings: List<IndividualRatingUi>, val average: Double)

    init {
        loadPlayerRatings()
    }

    override fun onEvent(event: PlayerRatingsDetailScreenEvent) {
        when (event) {
            PlayerRatingsDetailScreenEvent.RefreshRatingsScreen -> loadPlayerRatings()
            is PlayerRatingsDetailScreenEvent.SelectMatchStatMetric -> updateState {
                copy(recentMatchStats = recentMatchStats.selectMetric(event.metric))
            }
            PlayerRatingsDetailScreenEvent.ConsumeErrorMessage -> {
                updateState { copy(errorMessage = null) }
            }

            is PlayerRatingsDetailScreenEvent.ToggleMonthGroup -> toggleMonthGroup(event.monthKey)

            PlayerRatingsDetailScreenEvent.OnOpenInvalidRatingBottomSheet -> {
                updateState { copy(showInfoInvalidBottomSheet = true) }
            }
            PlayerRatingsDetailScreenEvent.OnCloseInvalidRatingBottomSheet -> {
                updateState { copy(showInfoInvalidBottomSheet = false) }
            }
        }
    }

    private fun loadPlayerRatings() {
        updateState {
            copy(
                playerName = playerName,
                isLoading = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val ratingsDeferred = async { loadPlayerRatingsUseCase(playerName) }
            val potdDeferred = async { loadPlayerPotdTitlesCountUseCase(playerName) }
            val recentMatchesDeferred = async { loadRecentPlayerMatchStatsUseCase(playerName) }

            val result = ratingsDeferred.await()
            val potdTitlesResult = potdDeferred.await()
            val recentMatchesResult = recentMatchesDeferred.await()
            updateState {
                copy(recentMatchStats = RecentMatchStatsChartState.fromResult(recentMatchesResult, recentMatchStats.selectedMetric))
            }
            result
                .onSuccess { entries ->
                    val expandedMonthKeys =
                        state.monthGroups
                            .filter { it.isExpanded }
                            .map { it.monthKey }
                            .toSet()
                    val ratedEntries = markInvalidOutliers(entries)
                    val validEntries = ratedEntries.filter { it.isValid }
                    val pollCount =
                        entries
                            .map { it.pollId }
                            .filter { it.isNotBlank() }
                            .distinct()
                            .size
                    val averageRatingOverall =
                        if (validEntries.isEmpty()) {
                            0.0
                        } else {
                            validEntries.map { it.entry.rating }
                                .average()
                        }
                    val potdTitleCount = potdTitlesResult.getOrDefault(0)
                    val trend = calculateTrend(
                        validEntries.map { it.entry },
                        averageRatingOverall,
                    )

                    updateState {
                        copy(
                            playerName = playerName,
                            statistics = RatingsStatistics(
                                ratingCount = entries.size,
                                validRatingCount = validEntries.size,
                                invalidRatingCount = ratedEntries.size - validEntries.size,
                                pollCount = pollCount,
                                potdTitleCount = potdTitleCount,
                                averageRatingOverall = averageRatingOverall,
                                trend = trend,
                            ),
                            monthGroups = buildMonthGroups(ratedEntries, expandedMonthKeys),
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            playerName = playerName,
                            isLoading = false,
                            monthGroups = emptyList(),
                            errorMessage =
                            throwable.message
                                ?: "Spielerbewertungen konnten nicht geladen werden.",
                        )
                    }
                }
        }
    }

    private fun toggleMonthGroup(monthKey: String) {
        updateState {
            copy(
                monthGroups =
                monthGroups.map { group ->
                    if (group.monthKey == monthKey) {
                        group.copy(isExpanded = !group.isExpanded)
                    } else {
                        group
                    }
                },
            )
        }
    }

    private fun buildMonthGroups(
        entries: List<RatedEntry>,
        expandedMonthKeys: Set<String>,
    ): List<PlayerRatingsMonthGroupUi> {
        val pollRatingsByPollId =
            entries
                .groupBy { it.entry.pollId }
                .mapValues { (_, pollEntries) ->
                    val pollRatings =
                        pollEntries
                            .map { pollEntry ->
                                IndividualRatingUi(
                                    value = pollEntry.entry.rating,
                                    isValid = pollEntry.isValid,
                                )
                            }
                            .sortedByDescending { it.value }

                    val validPollRatings =
                        pollRatings
                            .filter { it.isValid }
                            .map { it.value }

                    PollRatingsUi(
                        ratings = pollRatings,
                        average = if (validPollRatings.isEmpty()) 0.0 else validPollRatings.average(),
                    )
                }

        return entries
            .groupBy { resolveMonthKey(it.entry.createdAtMs) }
            .map { (monthKey, monthEntries) ->
                val sortedEntries = monthEntries.sortedByDescending { it.entry.createdAtMs }
                val validMonthEntries = monthEntries.filter { it.isValid }
                val avg =
                    if (validMonthEntries.isEmpty()) {
                        0.0
                    } else {
                        validMonthEntries.map { it.entry.rating }
                            .average()
                    }

                PlayerRatingsMonthGroupUi(
                    monthKey = monthKey,
                    monthLabel = monthLabelFromKey(monthKey),
                    averageLabel = formatAverageLabel(avg),
                    count = monthEntries.size,
                    isExpanded = expandedMonthKeys.contains(monthKey),
                    entries =
                    sortedEntries.mapIndexed { index, entry ->
                        val nextEntry = sortedEntries.getOrNull(index + 1)
                        val pollRatingsUi = pollRatingsByPollId[entry.entry.pollId]
                        PlayerRatingEntryUi(
                            pollId = entry.entry.pollId,
                            createdAtLabel = formatEuropeanDateTime(entry.entry.createdAtMs),
                            ratingLabel = "${entry.entry.rating}/10",
                            // Divider nur zwischen zwei unterschiedlichen Umfragen anzeigen.
                            showDividerBelow = nextEntry != null && nextEntry.entry.pollId != entry.entry.pollId,
                            ratings =
                            pollRatingsUi?.ratings
                                ?: listOf(
                                    IndividualRatingUi(
                                        value = entry.entry.rating,
                                        isValid = entry.isValid,
                                    ),
                                ),
                            average =
                            pollRatingsUi?.average
                                ?: if (entry.isValid) entry.entry.rating.toDouble() else 0.0,
                            isValid = entry.isValid,
                            invalidReason = entry.invalidReason,
                        )
                    },
                    sortOrder = monthSortOrder(monthKey),
                )
            }
            .sortedByDescending { it.sortOrder }
    }

    /**
     * Markiert Bewertungen als ungültig, ohne sie zu löschen.
     *
     * Ablauf:
     * 1) Bewertungen werden pro Umfrage (pollId) gruppiert.
     * 2) Pro Gruppe werden nur klare Low-Ausreisser bestimmt.
     * 3) Gefundene Ausreisser erhalten isValid=false und einen Hinweistext.
     *
     * Wichtig: Ungültige Bewertungen bleiben sichtbar in der Historie,
     * werden aber bei Durchschnitt/Trend nicht mitgerechnet.
     */
    private fun markInvalidOutliers(entries: List<PlayerRatingEntry>): List<RatedEntry> {
        if (entries.isEmpty()) return emptyList()

        val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(entries.map { it.toOutlierEntry() })

        return entries.map { entry ->
            val key = RatingOutlierPolicy.entryKey(entry.toOutlierEntry())
            if (key in invalidKeys) {
                RatedEntry(
                    entry = entry,
                    isValid = false,
                    invalidReason = "Ausreißer - zählt nicht zur Gesamtwertung",
                )
            } else {
                RatedEntry(entry = entry, isValid = true)
            }
        }
    }

    fun formatAverageLabel(averageRating: Double): String = ((averageRating * 10.0).roundToInt() / 10.0).toString()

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

    private fun resolveMonthKey(epochMillis: Long): String {
        if (epochMillis <= 0L) return "unknown"

        return runCatching {
            val dateTime =
                Instant.fromEpochMilliseconds(epochMillis)
                    .toLocalDateTime(TimeZone.of("Europe/Berlin"))
            "${dateTime.year}-${dateTime.month.number.toString().padStart(2, '0')}"
        }.getOrElse { "unknown" }
    }

    private fun monthLabelFromKey(monthKey: String): String {
        if (monthKey == "unknown") return "Unbekannter Monat"

        val parts = monthKey.split("-")
        if (parts.size != 2) return "Unbekannter Monat"

        val year = parts[0].toIntOrNull() ?: return "Unbekannter Monat"
        val month = parts[1].toIntOrNull() ?: return "Unbekannter Monat"

        val monthName =
            when (month) {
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
                else -> return "Unbekannter Monat"
            }

        return "$monthName $year"
    }

    private fun monthSortOrder(monthKey: String): Int {
        if (monthKey == "unknown") return Int.MIN_VALUE
        val parts = monthKey.split("-")
        if (parts.size != 2) return Int.MIN_VALUE

        val year = parts[0].toIntOrNull() ?: return Int.MIN_VALUE
        val month = parts[1].toIntOrNull() ?: return Int.MIN_VALUE
        return year * 100 + month
    }

    private fun calculateTrend(
        playerEntries: List<PlayerRatingEntry>,
        overallAverage: Double,
    ): PlayerTrendDirection? {
        if (playerEntries.size < 2) return null

        val last5Average = playerEntries.take(5).map { it.rating }.average()

        return when {
            last5Average > overallAverage + 0.1 -> PlayerTrendDirection.UP
            last5Average < overallAverage - 0.1 -> PlayerTrendDirection.DOWN
            else -> PlayerTrendDirection.FLAT
        }
    }

    private fun PlayerRatingEntry.toOutlierEntry(): com.example.ofcapp.firebase.PlayerRatingEntry = com.example.ofcapp.firebase.PlayerRatingEntry(
        playerName = playerName,
        rating = rating,
        voterId = voterId,
        pollId = pollId,
        createdAtMs = createdAtMs,
    )
}

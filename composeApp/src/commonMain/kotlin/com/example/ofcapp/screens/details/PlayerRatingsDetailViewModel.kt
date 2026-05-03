package com.example.ofcapp.screens.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.firebase.FirestorePollRepository
import com.example.ofcapp.firebase.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.PlayerRatingEntry
import com.example.ofcapp.firebase.PollRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Instant

class PlayerRatingsDetailViewModel(
    private val playerName: String,
    private val repository: PollRepository = FirestorePollRepository(),
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase = LoadPlayerRatingsUseCase(repository),
    initialState: PlayerRatingsDetailViewState = PlayerRatingsDetailViewState.empty(playerName)
) : BaseViewModel<PlayerRatingsDetailViewState, PlayerRatingsDetailScreenEvent>(
    initialState = initialState
) {

    init {
        loadPlayerRatings()
    }

    override fun onEvent(event: PlayerRatingsDetailScreenEvent) {
        when (event) {
            PlayerRatingsDetailScreenEvent.RefreshRatingsScreen -> loadPlayerRatings()
            PlayerRatingsDetailScreenEvent.ConsumeErrorMessage -> {
                updateState { copy(errorMessage = null) }
            }
            is PlayerRatingsDetailScreenEvent.ToggleMonthGroup -> toggleMonthGroup(event.monthKey)
        }
    }

    private fun loadPlayerRatings() {
        updateState {
            copy(
                playerName = playerName,
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = loadPlayerRatingsUseCase(playerName)
            result
                .onSuccess { entries ->
                    val expandedMonthKeys = state.monthGroups
                        .filter { it.isExpanded }
                        .map { it.monthKey }
                        .toSet()
                    val averageRating = if (entries.isEmpty()) 0.0 else entries.map { it.rating }.average()
                    updateState {
                        copy(
                            playerName = playerName,
                            ratingCount = entries.size,
                            averageLabel = formatAverageLabel(averageRating),
                            trend = calculateTrend(entries, averageRating),
                            monthGroups = buildMonthGroups(entries, expandedMonthKeys),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            playerName = playerName,
                            isLoading = false,
                            monthGroups = emptyList(),
                            errorMessage = throwable.message ?: "Spielerbewertungen konnten nicht geladen werden."
                        )
                    }
                }
        }
    }

    private fun toggleMonthGroup(monthKey: String) {
        updateState {
            copy(
                monthGroups = monthGroups.map { group ->
                    if (group.monthKey == monthKey) {
                        group.copy(isExpanded = !group.isExpanded)
                    } else {
                        group
                    }
                }
            )
        }
    }

    private fun buildMonthGroups(
        entries: List<PlayerRatingEntry>,
        expandedMonthKeys: Set<String>
    ): List<PlayerRatingsMonthGroupUi> {
        return entries
            .groupBy { resolveMonthKey(it.createdAtMs) }
            .map { (monthKey, monthEntries) ->
                val sortedEntries = monthEntries.sortedByDescending { it.createdAtMs }
                val avg = if (monthEntries.isEmpty()) 0.0 else monthEntries.map { it.rating }.average()

                PlayerRatingsMonthGroupUi(
                    monthKey = monthKey,
                    monthLabel = monthLabelFromKey(monthKey),
                    averageLabel = formatAverageLabel(avg),
                    count = monthEntries.size,
                    isExpanded = expandedMonthKeys.contains(monthKey),
                    entries = sortedEntries.mapIndexed { index, entry ->
                        val nextEntry = sortedEntries.getOrNull(index + 1)
                        PlayerRatingEntryUi(
                            createdAtLabel = formatEuropeanDateTime(entry.createdAtMs),
                            ratingLabel = "${entry.rating}/10",
                            // Divider nur zwischen zwei unterschiedlichen Umfragen anzeigen.
                            showDividerBelow = nextEntry != null && nextEntry.pollId != entry.pollId
                        )
                    },
                    sortOrder = monthSortOrder(monthKey)
                )
            }
            .sortedByDescending { it.sortOrder }
    }

    private fun formatAverageLabel(averageRating: Double): String {
        return ((averageRating * 10.0).roundToInt() / 10.0).toString()
    }

    private fun formatEuropeanDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Unbekannt"

        return runCatching {
            val dateTime = Instant.fromEpochMilliseconds(epochMillis)
                .toLocalDateTime(TimeZone.of("Europe/Berlin"))

            val day = dateTime.day.toString()
            val month = when (dateTime.month.number) {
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
            val dateTime = Instant.fromEpochMilliseconds(epochMillis)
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

        val monthName = when (month) {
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
        overallAverage: Double
    ): PlayerTrendDirection? {
        if (playerEntries.size < 2) return null

        val last5Average = playerEntries.take(5).map { it.rating }.average()

        return when {
            last5Average > overallAverage + 0.1 -> PlayerTrendDirection.UP
            last5Average < overallAverage - 0.1 -> PlayerTrendDirection.DOWN
            else -> PlayerTrendDirection.FLAT
        }
    }
}



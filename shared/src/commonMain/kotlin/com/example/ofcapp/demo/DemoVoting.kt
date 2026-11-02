package com.example.ofcapp.demo

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.domain.model.VotingEndOption
import com.example.ofcapp.domain.model.isVotingSessionActive
import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.domain.model.poll.PollSession
import com.example.ofcapp.domain.model.potd.PotdSession
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.domain.repository.PollRepository
import com.example.ofcapp.domain.repository.PotdRepository
import com.example.ofcapp.firebase.RatingOutlierPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.random.Random
import kotlin.time.Clock
import com.example.ofcapp.firebase.PlayerRatingEntry as OutlierEntry

class DemoPollRepository : PollRepository {
    private val now = Clock.System.now().toEpochMilliseconds()
    private val random = Random(1347)
    private val entries = DemoTeam.players.withIndex().flatMap { (playerIndex, player) ->
        val ratingRange = when (playerIndex) {
            in 0..1 -> 6..10
            in 2..3 -> 1..10
            else -> 1..8
        }
        (0 until 30).flatMap { round ->
            DemoTeam.players.filterNot { it == player }.map { voter ->
                PlayerRatingEntry(
                    player,
                    random.nextInt(ratingRange.first, ratingRange.last + 1),
                    voter,
                    "demo-$round",
                    now - (round + 1) * DAY_MS,
                )
            }
        }
    }.toMutableList()
    private val state = MutableStateFlow(PollSession(false, 0, "demo-0", DemoTeam.players, DemoTeam.HOST))
    private val voters = mutableSetOf<String>()
    private var nextRound = 0

    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = runCatching {
        requireHost()
        require(VotingEndOption.entries.any { it.durationMs == durationMs }) { "Ungültige Umfragedauer." }
        val participants = participants(selectedParticipants)
        val end = if (durationMs == 0L) 0L else Clock.System.now().toEpochMilliseconds() + durationMs
        voters.clear()
        state.value = PollSession(true, end, "new-demo-${nextRound++}", participants, currentPlayer())
        end
    }

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = runCatching {
        val poll = state.value
        val voter = currentPlayer()
        require(isVotingSessionActive(poll.isActive, poll.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
            "Keine aktive Umfrage vorhanden."
        }
        require(voter in poll.selectedParticipants && voter !in voters) { "Abstimmung nicht möglich." }
        require(
            ratingsMap.isNotEmpty() &&
                ratingsMap.all { (name, rating) ->
                    name in poll.selectedParticipants && name != voter && rating in 1..30
                },
        ) { "Ungültige Bewertungen." }
        val timestamp = Clock.System.now().toEpochMilliseconds()
        ratingsMap.forEach { (player, rating) ->
            entries += PlayerRatingEntry(player, rating, voter, poll.pollId, timestamp)
        }
        voters += voter
        if (voters.containsAll(poll.selectedParticipants)) state.value = poll.copy(isActive = false)
    }

    override suspend fun endPoll(): Result<Unit> = runCatching {
        requireHost()
        state.value = state.value.copy(isActive = false)
    }

    override suspend fun resetAllRatingsAsHost(): Result<Unit> = runCatching {
        requireHost()
        entries.clear()
        voters.clear()
        state.value = state.value.copy(isActive = false, endTimeMs = 0)
    }

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching { state.value.isActive && currentPlayer() in voters }

    override suspend fun isCurrentUserHost(): Result<Boolean> = Result.success(LoginSessionStore.isCurrentUserHost)

    override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = runCatching {
        entries.groupBy { it.playerName }.mapNotNull { (name, playerEntries) ->
            val invalid = RatingOutlierPolicy.detectInvalidEntryKeys(playerEntries.map { it.outlier() })
            val valid = playerEntries.filter { RatingOutlierPolicy.entryKey(it.outlier()) !in invalid }
            if (valid.isEmpty()) null else PlayerSummary(name, ratingCount = valid.size, averageRating = valid.map { it.rating }.average())
        }.sortedWith(
            compareByDescending<PlayerSummary> { it.averageRating }
                .thenByDescending { it.ratingCount }
                .thenBy { it.playerName },
        )
    }

    override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = runCatching {
        require(playerName.isNotBlank()) { "Spielername darf nicht leer sein." }
        entries.filter { it.playerName.equals(playerName, ignoreCase = true) }.sortedByDescending { it.createdAtMs }
    }

    override fun observePollState(): Flow<Result<PollSession>> = state.map { Result.success(it) }
}

class DemoPotdRepository : PotdRepository {
    private val now = Clock.System.now().toEpochMilliseconds()
    private val state = MutableStateFlow(PotdSession(false, 0, "potd-demo", DemoTeam.players, DemoTeam.HOST))
    private val votes = mutableMapOf<String, String>()
    private val winners = mutableListOf(PotdWinner(DemoTeam.players[1], "potd-demo", 4, now - DAY_MS))
    private var nextRound = 0

    override suspend fun startPotdAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = runCatching {
        requireHost()
        require(VotingEndOption.entries.any { it.durationMs == durationMs }) { "Ungültige Umfragedauer." }
        val selected = participants(selectedParticipants)
        val end = if (durationMs == 0L) 0L else Clock.System.now().toEpochMilliseconds() + durationMs
        finish()
        votes.clear()
        state.value = PotdSession(true, end, "new-potd-${nextRound++}", selected, currentPlayer())
        end
    }

    override suspend fun submitVote(selectedPlayerName: String): Result<Unit> = runCatching {
        val poll = state.value
        val voter = currentPlayer()
        require(isVotingSessionActive(poll.isActive, poll.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
            "Keine aktive Player-of-the-Day-Umfrage vorhanden."
        }
        require(voter in poll.selectedParticipants && voter !in votes) { "Abstimmung nicht möglich." }
        require(selectedPlayerName in poll.selectedParticipants && selectedPlayerName != voter) { "Ungültiger Spieler." }
        votes[voter] = selectedPlayerName
        if (votes.keys.containsAll(poll.selectedParticipants)) finish()
    }

    override suspend fun endPotdAsHost(): Result<Unit> = runCatching {
        requireHost()
        finish()
    }

    private fun finish() {
        val poll = state.value
        if (!poll.isActive) return
        val winner = votes.values.groupingBy { it }.eachCount().entries.sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key },
        ).firstOrNull()
        if (winner != null) winners += PotdWinner(winner.key, poll.potdId, winner.value, Clock.System.now().toEpochMilliseconds())
        state.value = poll.copy(isActive = false, endTimeMs = 0)
    }

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching { state.value.isActive && currentPlayer() in votes }
    override suspend fun isCurrentUserHost(): Result<Boolean> = Result.success(LoginSessionStore.isCurrentUserHost)
    override suspend fun loadCurrentWinner(): Result<PotdWinner?> = Result.success(winners.lastOrNull())
    override suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int> =
        Result.success(winners.count { it.playerName.equals(playerName.trim(), ignoreCase = true) })
    override fun observePotdState(): Flow<Result<PotdSession>> = state.map { Result.success(it) }
}

private const val DAY_MS = 86_400_000L

private fun currentPlayer(): String = LoginSessionStore.currentSession?.takeIf { DemoTeam.isSession }?.playerName
    ?: error("Keine aktive Session vorhanden.")

internal fun requireHost() {
    require(DemoTeam.isSession && LoginSessionStore.isCurrentUserHost) { "Nur der Host darf diese Aktion ausführen." }
}

private fun participants(selected: List<String>): List<String> = selected.map { it.trim() }.distinct().also {
    require(it.isNotEmpty() && it.all { name -> name in DemoTeam.players }) { "Bitte wähle gültige Teilnehmer aus." }
}

private fun PlayerRatingEntry.outlier() = OutlierEntry(playerName, rating, voterId, pollId, createdAtMs)

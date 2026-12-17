package com.example.clubsrating.auth

import androidx.compose.runtime.snapshotFlow
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.feature.team.domain.membership.EaRosterSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Player and host names of the active team, read by the voting screens. Filled from the team's server data
 * when a personal team is opened (see PersonalTeamSessions).
 */
object PlayerDirectory {
    private val playersByClub = mutableMapOf<String, List<String>>()
    private val hostsByClub = mutableMapOf<String, Set<String>>()
    private val registeredByClub = mutableMapOf<String, List<String>>()
    private val rosterSourceByClub = mutableMapOf<String, EaRosterSource>()
    private val rosterRevision = MutableStateFlow(0L)

    fun syncRosterSource(
        clubKey: String,
        source: EaRosterSource,
    ) {
        rosterSourceByClub[normalizeKey(clubKey)] = source
        notifyClubContextChanged()
    }

    /** Where the EA part of the current team's player list comes from; null before it was loaded. */
    fun observeCurrentClubRosterSource(): Flow<EaRosterSource?> = combine(
        snapshotFlow { LoginSessionStore.currentClubKey },
        rosterRevision,
    ) { clubKey, _ -> rosterSourceByClub[normalizeKey(clubKey)] }
        .distinctUntilChanged()

    val players: List<String>
        get() = playersForClub(ActiveClub.current.key)

    fun syncPlayersFromServer(
        clubKey: String,
        playerNames: List<String>,
    ) {
        val names = playerNames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { normalize(it) }
        playersByClub[normalizeKey(clubKey)] = names
        notifyClubContextChanged()
    }

    /** Names of the players with an active account; the others can be rated but never vote. */
    fun syncRegisteredPlayers(
        clubKey: String,
        playerNames: List<String>,
    ) {
        registeredByClub[normalizeKey(clubKey)] = playerNames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { normalize(it) }
        notifyClubContextChanged()
    }

    fun registeredPlayersForClub(clubKey: String = ActiveClub.current.key): List<String> = registeredByClub[normalizeKey(clubKey)].orEmpty()

    fun registerHostPlayersForClub(
        clubKey: String,
        players: List<String>,
    ) {
        hostsByClub[normalizeKey(clubKey)] = players.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        notifyClubContextChanged()
    }

    fun playersForClub(clubKey: String): List<String> = playersByClub[normalizeKey(clubKey)].orEmpty()

    fun observeCurrentClubPlayers(): Flow<List<String>> = combine(
        snapshotFlow { LoginSessionStore.currentClubKey },
        rosterRevision,
    ) { clubKey, _ -> if (clubKey.isBlank()) emptyList() else playersForClub(clubKey) }
        .distinctUntilChanged()

    fun observeCurrentClubRegisteredPlayers(): Flow<List<String>> = combine(
        snapshotFlow { LoginSessionStore.currentClubKey },
        rosterRevision,
    ) { clubKey, _ -> if (clubKey.isBlank()) emptyList() else registeredPlayersForClub(clubKey) }
        .distinctUntilChanged()

    fun observeCurrentClubHosts(): Flow<List<String>> = combine(
        snapshotFlow { LoginSessionStore.currentClubKey },
        rosterRevision,
    ) { clubKey, _ -> if (clubKey.isBlank()) emptyList() else hostContactsForClub(clubKey) }
        .distinctUntilChanged()

    fun notifyClubContextChanged() {
        rosterRevision.value += 1L
    }

    fun hostContactsForClub(clubKey: String = ActiveClub.current.key): List<String> = (hostsByClub[normalizeKey(clubKey)].orEmpty())
        .sortedBy { it.lowercase() }

    fun isPlayerKnown(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean = normalize(playerName).isNotBlank() && playersForClub(clubKey).any { normalize(it) == normalize(playerName) }

    fun isHost(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean = normalize(playerName).isNotBlank() && hostContactsForClub(clubKey).any { normalize(it) == normalize(playerName) }

    private fun normalizeKey(clubKey: String): String = clubKey.trim().lowercase()

    private fun normalize(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), "")
}

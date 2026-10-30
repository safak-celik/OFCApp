package com.example.ofcapp.auth

import androidx.compose.runtime.snapshotFlow
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.demo.DemoTeam
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlin.time.Clock

object PlayerDirectory {
    data class PlayerSyncResult(val mappedPlayers: List<String>, val missingPasswordPlayers: List<String>)

    private const val PASSWORD_MODULO = 1_000_000

    val players: List<String>
        get() = playersForClub(ActiveClub.current.key)

    // Optionaler Laufzeit-Override aus EA-Serverdaten (pro Club).
    private val serverPlayersByClub = mutableMapOf<String, List<String>>()
    private val lastPlayerSyncAtByClub = mutableMapOf<String, Long>()
    private val runtimeHostPlayersByClub = mutableMapOf<String, Set<String>>()
    private val runtimePasswordOverridesByClub = mutableMapOf<String, Map<String, String>>()
    private val rosterRevision = MutableStateFlow(0L)

    private fun passwordMapForClub(clubKey: String): Map<String, String> {
        val remotePasswords = runtimePasswordOverridesByClub[clubKey.trim().lowercase()].orEmpty()
        return remotePasswords
    }

    private fun hostPlayersForClub(clubKey: String): Set<String> {
        val remoteHosts = runtimeHostPlayersByClub[clubKey.trim().lowercase()].orEmpty()
        return remoteHosts
    }

    /**
     * Setzt Host-Overrides aus Firebase: key=clubKey, value=Host-Spielerliste.
     */
    fun applyHostOverrides(hostPlayersByClub: Map<String, List<String>>) {
        runtimeHostPlayersByClub.clear()
        hostPlayersByClub.forEach { (clubKey, players) ->
            val normalizedClubKey = clubKey.trim().lowercase()
            if (normalizedClubKey.isEmpty()) return@forEach
            val normalizedPlayers =
                players
                    .asSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            if (normalizedPlayers.isNotEmpty()) {
                runtimeHostPlayersByClub[normalizedClubKey] = normalizedPlayers
            }
        }
        notifyRosterChanged()
    }

    fun registerHostPlayersForClub(
        clubKey: String,
        players: List<String>,
    ) {
        val normalizedClubKey = clubKey.trim().lowercase()
        if (normalizedClubKey.isEmpty()) return

        val normalizedPlayers =
            players
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        if (normalizedPlayers.isEmpty()) return

        runtimeHostPlayersByClub[normalizedClubKey] = normalizedPlayers
        notifyRosterChanged()
    }

    /**
     * Setzt manuelle Passwort-Overrides aus Firebase: key=clubKey, value=(playerName -> password).
     */
    fun applyPasswordOverrides(passwordsByClub: Map<String, Map<String, String>>) {
        runtimePasswordOverridesByClub.clear()
        passwordsByClub.forEach { (clubKey, playerPasswords) ->
            val normalizedClubKey = clubKey.trim().lowercase()
            if (normalizedClubKey.isEmpty()) return@forEach

            val sanitized =
                playerPasswords
                    .mapNotNull { (playerName, password) ->
                        val normalizedPlayer = playerName.trim()
                        val normalizedPassword = password.trim()
                        if (normalizedPlayer.isEmpty() || normalizedPassword.isEmpty()) {
                            null
                        } else {
                            normalizedPlayer to normalizedPassword
                        }
                    }
                    .toMap()

            if (sanitized.isNotEmpty()) {
                runtimePasswordOverridesByClub[normalizedClubKey] = sanitized
            }
        }
        notifyRosterChanged()
    }

    /**
     * Uebernimmt Namen vom EA-Endpoint und mappt sie auf bekannte Login-Accounts.
     * Spieler ohne hinterlegtes Passwort werden als missingPasswordPlayers zurueckgegeben.
     */
    fun syncPlayersFromServer(
        clubKey: String,
        playerNames: List<String>,
    ): PlayerSyncResult {
        val uniqueServerNames = normalizeServerNames(playerNames)

        if (uniqueServerNames.isNotEmpty()) {
            serverPlayersByClub[clubKey] = uniqueServerNames
            lastPlayerSyncAtByClub[clubKey] = Clock.System.now().toEpochMilliseconds()
            notifyRosterChanged()
        }

        return PlayerSyncResult(
            mappedPlayers = uniqueServerNames,
            // Fuer Server-Spieler steht ein auto-generiertes Passwort zur Verfuegung.
            missingPasswordPlayers = emptyList(),
        )
    }

    fun restoreCachedPlayers(
        clubKey: String,
        playerNames: List<String>,
    ) {
        val names = normalizeServerNames(playerNames)
        if (names.isNotEmpty() && serverPlayersByClub[clubKey].isNullOrEmpty()) {
            serverPlayersByClub[clubKey] = names
            notifyRosterChanged()
        }
    }

    private fun normalizeServerNames(playerNames: List<String>): List<String> = playerNames
        .asSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .toList()

    fun playersForClub(clubKey: String): List<String> {
        if (DemoTeam.isClub(clubKey)) return DemoTeam.players
        val merged = linkedSetOf<String>()
        merged += passwordMapForClub(clubKey).keys
        merged += hostPlayersForClub(clubKey)
        merged += serverPlayersByClub[clubKey].orEmpty()
        return merged.toList()
    }

    fun observeCurrentClubPlayers(): Flow<List<String>> = combine(
        snapshotFlow { LoginSessionStore.currentClubKey },
        rosterRevision,
    ) { clubKey, _ -> if (clubKey.isBlank()) emptyList() else playersForClub(clubKey) }
        .distinctUntilChanged()

    fun observeCurrentClubHosts(): Flow<List<String>> = combine(
        snapshotFlow { LoginSessionStore.currentClubKey },
        rosterRevision,
    ) { clubKey, _ -> if (clubKey.isBlank()) emptyList() else hostContactsForClub(clubKey) }
        .distinctUntilChanged()

    fun observePlayersForClub(clubKey: String): Flow<List<String>> = rosterRevision
        .map { playersForClub(clubKey) }
        .onStart { emit(playersForClub(clubKey)) }
        .distinctUntilChanged()

    fun notifyClubContextChanged() {
        notifyRosterChanged()
    }

    fun hostContactsForClub(clubKey: String = ActiveClub.current.key): List<String> =
        (if (DemoTeam.isClub(clubKey)) setOf(DemoTeam.HOST) else hostPlayersForClub(clubKey))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sortedBy { it.lowercase() }

    @Suppress("unused")
    fun lastPlayerSyncAt(clubKey: String): Long? = lastPlayerSyncAtByClub[clubKey]

    fun clubsForPlayer(playerName: String): List<ClubDefinition> {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return emptyList()

        return ClubCatalog.all.filter { club ->
            normalizedName in normalizedPasswordMapForClub(club.key)
        }
    }

    fun findClubForPlayer(playerName: String): ClubDefinition? {
        val matchingClubs = clubsForPlayer(playerName)
        return matchingClubs.singleOrNull()
    }

    fun isPlayerKnown(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        if (DemoTeam.isClub(clubKey)) return DemoTeam.players.any { normalizePlayerName(it) == normalizePlayerName(playerName) }
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName in normalizedPasswordMapForClub(clubKey) ||
            normalizedName in normalizedServerPlayerSetForClub(clubKey)
    }

    fun isHost(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        if (DemoTeam.isClub(clubKey)) return normalizePlayerName(playerName) == normalizePlayerName(DemoTeam.HOST)
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName in normalizedHostSetForClub(clubKey)
    }

    fun passwordFor(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): String? {
        if (DemoTeam.isClub(clubKey)) return DemoTeam.PIN.takeIf { isPlayerKnown(playerName, clubKey) }
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return null

        val manualPassword = normalizedPasswordMapForClub(clubKey)[normalizedName]
        if (manualPassword != null) return manualPassword

        // Fallback: deterministisches Passwort fuer bekannte Server-Spieler.
        return generatePasswordFor(playerName = playerName, clubKey = clubKey)
    }

    /**
     * Gibt true zurueck, wenn das Passwort automatisch generiert wurde (kein manueller Eintrag).
     */
    fun isAutoGeneratedPassword(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        if (DemoTeam.isClub(clubKey)) return false
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName !in normalizedPasswordMapForClub(clubKey)
    }

    private fun normalizedPasswordMapForClub(clubKey: String): Map<String, String> = passwordMapForClub(clubKey)
        .mapKeys { (playerName, _) -> normalizePlayerName(playerName) }

    private fun normalizedServerPlayerSetForClub(clubKey: String): Set<String> = serverPlayersByClub[clubKey]
        .orEmpty()
        .mapTo(mutableSetOf()) { normalizePlayerName(it) }

    private fun normalizedHostSetForClub(clubKey: String): Set<String> = hostPlayersForClub(clubKey)
        .mapTo(mutableSetOf()) { normalizePlayerName(it) }

    private fun normalizePlayerName(name: String): String = name
        .trim()
        .lowercase()
        .replace(Regex("\\s+"), "")

    private fun generatePasswordFor(
        playerName: String,
        clubKey: String,
    ): String? {
        val normalizedName = normalizePlayerName(playerName)
        val isKnownServerPlayer = normalizedName in normalizedServerPlayerSetForClub(clubKey)
        val isKnownHost = normalizedName in normalizedHostSetForClub(clubKey)
        if (!isKnownServerPlayer && !isKnownHost) {
            return null
        }

        val seed = normalizedName
        val raw =
            seed.fold(7) { acc, char ->
                ((acc * 31) + char.code) and Int.MAX_VALUE
            }

        return (raw % PASSWORD_MODULO).toString().padStart(6, '0')
    }

    private fun notifyRosterChanged() {
        rosterRevision.value += 1L
    }
}

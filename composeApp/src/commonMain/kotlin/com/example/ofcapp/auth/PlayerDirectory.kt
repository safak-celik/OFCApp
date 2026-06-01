package com.example.ofcapp.auth

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import kotlin.time.Clock

object PlayerDirectory {
    data class PlayerSyncResult(val mappedPlayers: List<String>, val missingPasswordPlayers: List<String>)

    private const val PASSWORD_MODULO = 1_000_000

    val players: List<String>
        get() = playersForClub(ActiveClub.current.key)

    // Optionaler Laufzeit-Override aus EA-Serverdaten (pro Club).
    private val serverPlayersByClub = mutableMapOf<String, List<String>>()
    private val lastPlayerSyncAtByClub = mutableMapOf<String, Long>()

    /* Set Host Users */
    private val fcSchalke24CLubHostPlayers = setOf("Hawk354", "Devynonfire")
    private val otisProClubHostPlayers = setOf("malatya1992", "Otis-Airlines")
    private val sayaSquadClubHostPlayers = setOf("SayaDin777", "DarkPoisen611")
    private val ascMalocherClubHostPlayers = setOf("snepone2", "Buenyamin_Bilgin")
    private val lksEliteHostPlayers = setOf("TTV-Hxmudi313")
    /* End Set Host Users */

    /* TODO Set Host Users for Clubs */
    private val fcSayaClubHostPlayers = setOf("SayaDin777", "DarkPoisen611")
    private val fcSambaClubHostPlayers = setOf("acorovic", "Galobub")
    private val fcKataloniaClubHostPlayers = setOf("A2zZ-38", "AlbinShqiptar07")
    private val fcJackson4LifeClubHostPlayers = setOf("Admiri_LP", "ajdinjuve")
    private val danubeUnitedHostPlayers = setOf("Arda1142", "Azzlack_scorpien")
    private val tipicoEliteHostPlayers = setOf("Arda1142", "daddy_samantha69")
    private val realLegendsXiHostPlayers = setOf("Aiham-king-11", "Alex_Geilo11")

    private val otisProClubPasswordByPlayer =
        mapOf(
            "malatya1992" to "199244",
            "Otis-Airlines" to "284105",
            "Tughan92" to "739482",
            "Bugrah05" to "105627",
            "levoli" to "941038",
            "Furricane2K" to "526114",
            "GreyHeadOzi" to "380759",
            "Akan4343" to "612893",
            "Toggal2006" to "457201",
            "sucuktoast67" to "893564",
            "ari596mu" to "168347",
            "Chief_EA75" to "924015",
        )

    private fun passwordMapForClub(clubKey: String): Map<String, String> = when (clubKey) {
        ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubPasswordByPlayer
        else -> emptyMap()
    }

    private fun hostPlayersForClub(clubKey: String): Set<String> = when (clubKey) {
        ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24CLubHostPlayers
        ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubHostPlayers
        ClubCatalog.SAYA_SQUAD.key -> sayaSquadClubHostPlayers
        ClubCatalog.FC_SAMBA.key -> fcSambaClubHostPlayers
        ClubCatalog.FC_JACKSON4LIFE.key -> fcJackson4LifeClubHostPlayers
        ClubCatalog.FC_KATALONIA.key -> fcKataloniaClubHostPlayers
        ClubCatalog.FC_SAYA.key -> fcSayaClubHostPlayers
        ClubCatalog.ASC_MALOCHER.key -> ascMalocherClubHostPlayers
        ClubCatalog.DANUBE_UNITED.key -> danubeUnitedHostPlayers
        ClubCatalog.TIPICO_ELITE.key -> tipicoEliteHostPlayers
        ClubCatalog.REAL_LEGENDS_XI.key -> realLegendsXiHostPlayers
        ClubCatalog.LKS_ELITE.key -> lksEliteHostPlayers
        else -> emptySet()
    }

    /**
     * Uebernimmt Namen vom EA-Endpoint und mappt sie auf bekannte Login-Accounts.
     * Spieler ohne hinterlegtes Passwort werden als missingPasswordPlayers zurueckgegeben.
     */
    fun syncPlayersFromServer(
        clubKey: String,
        playerNames: List<String>,
    ): PlayerSyncResult {
        val uniqueServerNames =
            playerNames
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()

        if (uniqueServerNames.isNotEmpty()) {
            // Fuer die UI alle geladenen Spieler bereitstellen, auch ohne Passwort.
            serverPlayersByClub[clubKey] = uniqueServerNames
            lastPlayerSyncAtByClub[clubKey] = Clock.System.now().toEpochMilliseconds()
        }

        return PlayerSyncResult(
            mappedPlayers = uniqueServerNames,
            // Fuer Server-Spieler steht ein auto-generiertes Passwort zur Verfuegung.
            missingPasswordPlayers = emptyList(),
        )
    }

    fun playersForClub(clubKey: String): List<String> = serverPlayersByClub[clubKey]
        ?: passwordMapForClub(clubKey).keys.toList()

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
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName in normalizedPasswordMapForClub(clubKey) ||
            normalizedName in normalizedServerPlayerSetForClub(clubKey)
    }

    fun isHost(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName in normalizedHostSetForClub(clubKey)
    }

    fun passwordFor(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): String? {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return null

        val manualPassword = normalizedPasswordMapForClub(clubKey)[normalizedName]
        if (manualPassword != null) return manualPassword

        // Fallback: deterministisches Passwort fuer bekannte Server-Spieler.
        return generatePasswordFor(playerName = playerName, clubKey = clubKey)
    }

    fun hasPasswordFor(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean = passwordFor(playerName, clubKey) != null

    /**
     * Gibt true zurueck, wenn das Passwort automatisch generiert wurde (kein manueller Eintrag).
     */
    fun isAutoGeneratedPassword(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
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
        if (normalizedName !in normalizedServerPlayerSetForClub(clubKey)) {
            return null
        }

        val seed = "$clubKey|$normalizedName"
        val raw =
            seed.fold(7) { acc, char ->
                ((acc * 31) + char.code) and Int.MAX_VALUE
            }

        return (raw % PASSWORD_MODULO).toString().padStart(6, '0')
    }
}

package com.example.ofcapp.auth

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog

object PlayerDirectory {
    val players: List<String>
        get() = playersForClub(ActiveClub.current.key)

    private val fcSchalke24HostPlayers = setOf("Hawk354", "Devynonfire")
    private val otisProClubHostPlayers = setOf("malatya1992", "Otis-Airlines")

    private val fcSchalke24PasswordByPlayer = mapOf(
        "Hawk354" to "000000",
        "Devynonfire" to "111111",
        "Benny3185" to "222222",
        "edisalo232010" to "333333",
        "ehrenvoll_Lachse" to "444444",
        "Liquid Bulle" to "555555",
        "MurkyIsland9036" to "666666",
        "NoTRelex" to "777777",
        "temp-61304098447" to "888888",
    )
    private val otisProClubPasswordByPlayer = mapOf(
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
        "Chief_EA75" to "924015"
    )

    private fun passwordMapForClub(clubKey: String): Map<String, String> {
        return when (clubKey) {
            ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24PasswordByPlayer
            ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubPasswordByPlayer
            else -> emptyMap()
        }
    }

    private fun hostPlayersForClub(clubKey: String): Set<String> {
        return when (clubKey) {
            ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24HostPlayers
            ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubHostPlayers
            else -> emptySet()
        }
    }

    fun playersForClub(clubKey: String): List<String> {
        return passwordMapForClub(clubKey).keys.toList()
    }

    fun isHost(playerName: String): Boolean {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return false
        return normalizedName in hostPlayersForClub(ActiveClub.current.key)
    }

    fun passwordFor(playerName: String): String? {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return null

        return passwordMapForClub(ActiveClub.current.key)[normalizedName]
    }

}



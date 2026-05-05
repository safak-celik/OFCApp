package com.example.ofcapp.auth

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition

object PlayerDirectory {
    val players: List<String>
        get() = playersForClub(ActiveClub.current.key)

    private val fcSchalke24HostPlayers = setOf("Hawk354", "Devynonfire")
    private val otisProClubHostPlayers = setOf("malatya1992", "Otis-Airlines")
    private val sayaSquadClubHostPlayers = setOf("altin45875", "awaVe_lenny")
    private val fcSambaClubHostPlayers = setOf("acorovic", "Galobub")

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

    private val sayaSquadClubPasswordByPlayer = mapOf(
        "altin45875" to "482930",
        "awaVe_lenny" to "103948",
        "Bubi2509" to "772104",
        "bvbgamer1909__" to "339482",
        "cyphertemple" to "510293",
        "Dark-_-Fabi04" to "882910",
        "DarkGhostzZ3936" to "120495",
        "DarkPoisen611" to "663728",
        "Drenica02_" to "405921",
        "Emir-moin" to "992834",
        "FG11_FCB_2011" to "210394",
        "Ghost-_-Stivan" to "554832",
        "Grazie-_-88" to "702931",
        "H-Ibrahimovic89" to "384756",
        "Hannesman1" to "619203",
        "hassanhzb313" to "827310",
        "keremeymen2010" to "449201",
        "Leon Xbox s9463" to "152637",
        "LIRI_BABA" to "903847",
        "luca-pooper" to "228374",
        "M10PARISBARCA16" to "736452",
        "MengerBube" to "501928",
        "mi-gufi" to "883746",
        "niedlich_Scampi2" to "129304",
        "Norik-Fifa10" to "674839",
        "Nukle4r7urk" to "310294",
        "ol3_09-" to "559203",
        "Opi_kenobi" to "827364",
        "pantherchef2407" to "491023",
        "Paulfgs07" to "773842",
        "Pizza-_-lecker" to "203948",
        "Rambo_Roman3" to "661029",
        "SayaDin777" to "384751",
        "Sayang9240" to "920314",
        "schlomo1117" to "516273",
        "secret_calmar129" to "884729",
        "Suatcan_junior" to "102938",
        "Toxic-lukinho" to "774829",
        "troll_XfVoX" to "330492",
        "Tutu-032" to "615243"
    )

    private val fcSambaClubPasswordByPlayer = mapOf(
        "acorovic" to "000000",
        "Galobub" to "111111",
        "I NiRo I" to "222222",
        "Maxiiix305" to "333333",
        "Mythic_Jxke" to "444444",
        "sweaty_zyroxx" to "555555",
        "Tony_Montana_33" to "666666",
        "trblth" to "777777",
        "twitch_rrmollos" to "888888",
        "zRagnarXl" to "999999",
    )


    private fun passwordMapForClub(clubKey: String): Map<String, String> {
        return when (clubKey) {
            ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24PasswordByPlayer
            ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubPasswordByPlayer
            ClubCatalog.SAYA_SQUAD.key -> sayaSquadClubPasswordByPlayer
            ClubCatalog.FC_SAMBA.key -> fcSambaClubPasswordByPlayer
            else -> emptyMap()
        }
    }

    private fun hostPlayersForClub(clubKey: String): Set<String> {
        return when (clubKey) {
            ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24HostPlayers
            ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubHostPlayers
            ClubCatalog.SAYA_SQUAD.key -> sayaSquadClubHostPlayers
            ClubCatalog.FC_SAMBA.key -> fcSambaClubHostPlayers
            else -> emptySet()
        }
    }

    fun playersForClub(clubKey: String): List<String> {
        return passwordMapForClub(clubKey).keys.toList()
    }

    fun clubsForPlayer(playerName: String): List<ClubDefinition> {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return emptyList()

        return ClubCatalog.all.filter { club ->
            normalizedName in passwordMapForClub(club.key)
        }
    }

    fun findClubForPlayer(playerName: String): ClubDefinition? {
        val matchingClubs = clubsForPlayer(playerName)
        return matchingClubs.singleOrNull()
    }

    fun isPlayerKnown(playerName: String, clubKey: String = ActiveClub.current.key): Boolean {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return false
        return normalizedName in passwordMapForClub(clubKey)
    }

    fun isHost(playerName: String, clubKey: String = ActiveClub.current.key): Boolean {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return false
        return normalizedName in hostPlayersForClub(clubKey)
    }

    fun passwordFor(playerName: String, clubKey: String = ActiveClub.current.key): String? {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return null

        return passwordMapForClub(clubKey)[normalizedName]
    }

}



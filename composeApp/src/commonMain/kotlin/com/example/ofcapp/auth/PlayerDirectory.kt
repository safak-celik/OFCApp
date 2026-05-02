package com.example.ofcapp.auth

object PlayerDirectory {
    val players: List<String>
        get() = passwordsByPlayer.keys.toList()

    private val hostPlayers = setOf("malatya1992", "Otis-Airlines")

    private val passwordsByPlayer = mapOf(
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

    fun isHost(playerName: String): Boolean = playerName in hostPlayers

    fun passwordFor(playerName: String): String? {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return null

        return passwordsByPlayer[normalizedName]
    }

}



package com.example.ofcapp.auth

object PlayerDirectory {
    val players: List<String>
        get() = passwordsByPlayer.keys.toList()

    private val hostPlayers = setOf("malatya1992", "Otis-Airlines")

    private val passwordsByPlayer = mapOf(
        "malatya1992" to "199244",
        "Otis-Airlines" to "313131",
        "Tughan92" to "199231",
        "Bugrah05" to "101010",
        "levoli" to "606060",
        "Furricane2K" to "202020",
        "GreyHeadOzi" to "505050",
        "Akan4343" to "123456",
        "Toggal2006" to "654321",
        "sucuktoast67" to "987654",
        "ari596mu" to "456789",
        "Chief_EA75" to "121212"
    )

    fun isHost(playerName: String): Boolean = playerName in hostPlayers

    fun passwordFor(playerName: String): String? {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return null

        return passwordsByPlayer[normalizedName]
    }

}



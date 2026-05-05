package com.example.ofcapp.auth

object PlayerDirectory {
    val players: List<String>
        get() = passwordsByPlayer.keys.toList()

    private val hostPlayers = setOf("Hawk354", "Devynonfire")

    private val passwordsByPlayer = mapOf(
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

    fun isHost(playerName: String): Boolean = playerName in hostPlayers

    fun passwordFor(playerName: String): String? {
        val normalizedName = playerName.trim()
        if (normalizedName.isBlank()) return null

        return passwordsByPlayer[normalizedName]
    }

}



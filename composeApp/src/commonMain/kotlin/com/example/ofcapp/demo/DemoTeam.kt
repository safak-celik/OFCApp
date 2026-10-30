package com.example.ofcapp.demo

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ClubDefinition

object DemoTeam {
    var enabled: Boolean = false

    val club = ClubDefinition("screenshot_demo_team", "", "common-gen5", "Pro Clubs United")
    val players = listOf("Alex", "Sam", "Jamie", "Robin", "Lucas", "Kim")
    const val HOST = "Alex"
    const val PIN = "123456"

    fun isClub(key: String): Boolean = enabled && key.equals(club.key, ignoreCase = true)

    val isSession: Boolean
        get() = isClub(LoginSessionStore.currentClubKey)
}

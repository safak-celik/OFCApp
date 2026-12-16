package com.example.clubsrating.demo

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.config.ClubDefinition

data class DemoClubFixture(val club: ClubDefinition, val players: List<String>)

object DemoTeam {
    var enabled: Boolean = false

    val club = ClubDefinition("screenshot_demo_team", "990000100", "common-gen5", "Pro Clubs United")
    val players = listOf("Alex", "Sam", "Jamie", "Robin", "Lucas", "Kim")
    val opponents = listOf(
        DemoClubFixture(
            ClubDefinition("demo_riverside_fc", "990000101", "common-gen5", "Riverside FC"),
            listOf("Mason", "Noah", "Ethan", "Leo", "Owen", "Mia", "Ava", "Liam", "Zoe", "Ezra", "Isla"),
        ),
        DemoClubFixture(
            ClubDefinition("demo_city_athletic", "990000102", "common-gen5", "City Athletic"),
            listOf("Aiden", "Mila", "Carter", "Nora", "Jude", "Ella", "Arlo", "Ivy", "Finn", "Ruby", "Theo"),
        ),
        DemoClubFixture(
            ClubDefinition("demo_northside_united", "990000103", "common-gen5", "Northside United"),
            listOf("Luca", "Luna", "Kai", "Iris", "Felix", "Ada", "Otto", "Maya", "Hugo", "Cleo", "Remy"),
        ),
    )
    val fixtures: List<DemoClubFixture>
        get() = listOf(DemoClubFixture(club, players)) + opponents
    val clubs: List<ClubDefinition>
        get() = fixtures.map(DemoClubFixture::club)

    const val HOST = "Alex"
    const val PIN = "123456"

    fun isClub(key: String): Boolean = enabled && key.equals(club.key, ignoreCase = true)

    fun findFixture(key: String): DemoClubFixture? = if (enabled) {
        fixtures.firstOrNull { it.club.key.equals(key, ignoreCase = true) }
    } else {
        null
    }

    fun isDemoClub(key: String): Boolean = findFixture(key) != null

    val isSession: Boolean
        get() = isClub(LoginSessionStore.currentClubKey)
}

package com.example.clubsrating.feature.team.domain.membership

import com.example.clubsrating.feature.team.data.SettingsEaRosterCache
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LoadEaRosterUseCaseTest {
    private val club = EaClub("111", "common-gen5", "Pro Clubs United")
    private val team = "pt_common-gen5_111"
    private val squad = listOf("Alex", "Sam", "Kim")
    private val settings = MapSettings()
    private var answer: suspend () -> Result<List<String>> = { Result.success(squad) }

    private val loadRoster = LoadEaRosterUseCase(
        directory = object : EaClubDirectory {
            override suspend fun search(query: String): Result<List<EaClub>> = error("not used")

            override suspend fun playerNames(club: EaClub): Result<List<String>> = answer()
        },
        cache = SettingsEaRosterCache(settings),
    )

    @Test
    fun anAnswerFromEaIsUsed() = runTest {
        assertEquals(EaRoster(squad, EaRosterSource.LIVE), loadRoster(team, club))
    }

    @Test
    fun aRefusedRequestKeepsTheLastRoster() = runTest {
        loadRoster(team, club)
        answer = { Result.failure(IllegalStateException("HTTP 403")) }

        assertEquals(EaRoster(squad, EaRosterSource.CACHED), loadRoster(team, club))
    }

    @Test
    fun anEmptyAnswerKeepsTheLastRoster() = runTest {
        loadRoster(team, club)
        answer = { Result.success(emptyList()) }

        assertEquals(EaRoster(squad, EaRosterSource.CACHED), loadRoster(team, club))
    }

    @Test
    fun anAnswerThatTakesTooLongKeepsTheLastRoster() = runTest {
        loadRoster(team, club)
        answer = { awaitCancellation() }

        assertEquals(EaRoster(squad, EaRosterSource.CACHED), loadRoster(team, club))
    }

    @Test
    fun anExceptionKeepsTheLastRoster() = runTest {
        loadRoster(team, club)
        answer = { error("broken") }

        assertEquals(EaRoster(squad, EaRosterSource.CACHED), loadRoster(team, club))
    }

    @Test
    fun withoutAnyEarlierAnswerTheRosterIsMissing() = runTest {
        answer = { Result.failure(IllegalStateException("HTTP 403")) }

        assertEquals(EaRoster(emptyList(), EaRosterSource.MISSING), loadRoster(team, club))
    }

    @Test
    fun aLaterAnswerReplacesTheStoredRoster() = runTest {
        loadRoster(team, club)
        answer = { Result.success(listOf("Alex", "Robin")) }
        loadRoster(team, club)
        answer = { Result.failure(IllegalStateException("HTTP 403")) }

        assertEquals(listOf("Alex", "Robin"), loadRoster(team, club).names)
    }

    @Test
    fun theRosterOfAnotherTeamIsNotUsed() = runTest {
        loadRoster(team, club)
        answer = { Result.failure(IllegalStateException("HTTP 403")) }

        assertEquals(EaRosterSource.MISSING, loadRoster("pt_common-gen5_222", club).source)
    }

    @Test
    fun anUnreadableStoredRosterCountsAsNone() = runTest {
        settings.putString("ea_roster_$team", "not json")
        answer = { Result.failure(IllegalStateException("HTTP 403")) }

        assertEquals(EaRosterSource.MISSING, loadRoster(team, club).source)
    }
}

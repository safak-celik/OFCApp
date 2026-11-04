package com.example.ofcapp.domain.usecase.registerteam

import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.repository.TeamRegistrationRepository
import com.example.ofcapp.domain.repository.TeamRegistrationSuccessHandler
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class RegisterTeamUseCaseTest {
    private val club = DomainClubDefinition("club", "123", "common-gen5", "Example FC")

    @Test
    fun registersBeforeRunningSuccessSideEffectsAndPassesDomainValues() = runTest {
        val calls = mutableListOf<String>()
        val repository = object : TeamRegistrationRepository {
            override suspend fun registerTeam(
                club: DomainClubDefinition,
                players: List<String>,
                hostPlayers: Set<String>,
                email: String,
            ): Result<Unit> {
                calls += "register"
                assertEquals(this@RegisterTeamUseCaseTest.club, club)
                assertEquals(listOf("Alex", "Sam"), players)
                assertEquals(setOf("Sam", "Alex"), hostPlayers)
                assertEquals("admin@example.invalid", email)
                return Result.success(Unit)
            }
        }
        val successHandler = object : TeamRegistrationSuccessHandler {
            override fun onRegistrationSucceeded(
                club: DomainClubDefinition,
                hostPlayers: List<String>,
            ) {
                calls += "activate"
                assertEquals(this@RegisterTeamUseCaseTest.club, club)
                assertEquals(listOf("Sam", "Alex"), hostPlayers)
            }
        }

        val result = RegisterTeamUseCase(repository, successHandler)(
            club = club,
            players = listOf("Alex", "Sam"),
            hostPlayers = linkedSetOf("Sam", "Alex"),
            email = "admin@example.invalid",
        )

        assertEquals(Result.success(Unit), result)
        assertEquals(listOf("register", "activate"), calls)
    }

    @Test
    fun doesNotRunSuccessSideEffectsWhenRegistrationFails() = runTest {
        val failure = IllegalStateException("server rejected registration")
        var successHandlerCalled = false
        val repository = object : TeamRegistrationRepository {
            override suspend fun registerTeam(
                club: DomainClubDefinition,
                players: List<String>,
                hostPlayers: Set<String>,
                email: String,
            ): Result<Unit> = Result.failure(failure)
        }
        val successHandler = object : TeamRegistrationSuccessHandler {
            override fun onRegistrationSucceeded(
                club: DomainClubDefinition,
                hostPlayers: List<String>,
            ) {
                successHandlerCalled = true
            }
        }

        val result = RegisterTeamUseCase(repository, successHandler)(
            club = club,
            players = listOf("Alex"),
            hostPlayers = setOf("Alex"),
            email = "admin@example.invalid",
        )

        assertSame(failure, result.exceptionOrNull())
        assertEquals(false, successHandlerCalled)
    }
}

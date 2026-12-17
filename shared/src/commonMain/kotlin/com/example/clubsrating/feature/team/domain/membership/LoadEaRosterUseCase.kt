package com.example.clubsrating.feature.team.domain.membership

import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Loads the names on a team's EA roster. EA often refuses or takes too long, so a failure falls back to the last
 * roster that was loaded instead of looking like a club without players.
 */
class LoadEaRosterUseCase(private val directory: EaClubDirectory, private val cache: EaRosterCache) {
    suspend operator fun invoke(
        teamId: String,
        club: EaClub,
    ): EaRoster {
        val names = askEa(club)
        // A club has at least one player, so an empty answer is no answer either.
        if (!names.isNullOrEmpty()) {
            cache.save(teamId, names)
            return EaRoster(names, EaRosterSource.LIVE)
        }
        val cached = cache.load(teamId)
        return EaRoster(cached, if (cached.isEmpty()) EaRosterSource.MISSING else EaRosterSource.CACHED)
    }

    private suspend fun askEa(club: EaClub): List<String>? = try {
        withTimeoutOrNull(TIMEOUT) { directory.playerNames(club).getOrNull() }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private companion object {
        val TIMEOUT = 6.seconds
    }
}

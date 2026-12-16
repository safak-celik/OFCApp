package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.config.ActiveClub
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException

/**
 * Names of the active team members read fresh from the server, so a player who registered after this device
 * opened the team still counts as a voter. Falls back to the names cached in [PlayerDirectory] when offline.
 */
internal suspend fun loadRegisteredPlayerNames(): List<String> {
    val clubKey = ActiveClub.current.key
    return try {
        Firebase.firestore.collection("team_registry").document(clubKey)
            .collection("members").where { "status" equalTo "active" }.get().documents
            .mapNotNull { runCatching { it.get<String>("playerName") }.getOrNull()?.trim()?.takeIf(String::isNotEmpty) }
            .also { PlayerDirectory.syncRegisteredPlayers(clubKey, it) }
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        PlayerDirectory.registeredPlayersForClub(clubKey)
    }
}

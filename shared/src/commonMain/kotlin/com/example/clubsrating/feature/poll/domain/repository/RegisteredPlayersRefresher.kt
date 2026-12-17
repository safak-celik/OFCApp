package com.example.clubsrating.feature.poll.domain.repository

/** Fetches who of the active team has an account. The names are published through `PlayerDirectory`. */
fun interface RegisteredPlayersRefresher {
    suspend fun refresh()
}

package com.example.clubsrating.auth

/** Re-reads the player and host names of the active personal team into [PlayerDirectory]. */
fun interface PersonalSquadRefresher {
    suspend fun refreshSquad()
}

package com.example.ofcapp.auth

/** Leaves the active personal team context (the personal account stays signed in). */
fun interface PersonalTeamExit {
    suspend fun exit()
}

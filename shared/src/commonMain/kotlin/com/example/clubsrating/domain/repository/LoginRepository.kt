package com.example.clubsrating.domain.repository

import com.example.clubsrating.domain.model.auth.LoginSession

/** Read access to the active team session (personal membership or demo). */
interface LoginRepository {
    suspend fun restoreSession(): Result<LoginSession?>
}

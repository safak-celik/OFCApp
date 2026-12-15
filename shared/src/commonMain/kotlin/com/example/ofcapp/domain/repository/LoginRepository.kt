package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.auth.LoginSession

/** Read access to the active team session (personal membership or demo). */
interface LoginRepository {
    suspend fun restoreSession(): Result<LoginSession?>
}

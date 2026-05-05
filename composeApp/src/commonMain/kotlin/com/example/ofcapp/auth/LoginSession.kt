package com.example.ofcapp.auth

data class LoginSession(
    val playerName: String,
    val isHost: Boolean,
    val clubKey: String
)

object LoginSessionStore {
    var currentSession: LoginSession? = null
}


package com.example.ofcapp.domain.model.auth

data class LoginSession(
    val playerName: String,
    val isHost: Boolean,
    val clubKey: String,
)

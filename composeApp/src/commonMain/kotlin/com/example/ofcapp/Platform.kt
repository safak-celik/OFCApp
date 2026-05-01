package com.example.ofcapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
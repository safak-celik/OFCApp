package com.example.clubsrating

interface Platform {
    val type: PlatformType
    val name: String

    enum class PlatformType {
        ANDROID,
        IOS,
    }
}

expect fun getPlatform(): Platform

fun isAndroid() = getPlatform().type == Platform.PlatformType.ANDROID

fun isIos() = getPlatform().type == Platform.PlatformType.IOS

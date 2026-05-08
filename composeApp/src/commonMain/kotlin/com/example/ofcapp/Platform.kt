package com.example.ofcapp

interface Platform {
    val type: PlatformType
    val name: String

    enum class PlatformType {
        ANDROID,
        IOS,
        DESKTOP,
    }
}

expect fun getPlatform(): Platform

fun isAndroid() = getPlatform().type == Platform.PlatformType.ANDROID

fun isIos() = getPlatform().type == Platform.PlatformType.IOS

fun isDesktop() = getPlatform().type == Platform.PlatformType.DESKTOP


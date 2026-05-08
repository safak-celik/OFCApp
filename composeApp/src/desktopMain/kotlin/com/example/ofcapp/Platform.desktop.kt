package com.example.ofcapp

class DesktopPlatform : Platform {
    override val type = Platform.PlatformType.DESKTOP
    override val name: String = "Desktop"
}

actual fun getPlatform(): Platform = DesktopPlatform()


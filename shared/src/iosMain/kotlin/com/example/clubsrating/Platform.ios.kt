package com.example.clubsrating

import platform.UIKit.UIDevice

class IOSPlatform : Platform {
    override val type = Platform.PlatformType.IOS
    override val name: String =
        UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

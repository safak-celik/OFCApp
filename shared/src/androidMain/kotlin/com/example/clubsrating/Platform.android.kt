package com.example.clubsrating

import android.os.Build

class AndroidPlatform : Platform {
    override val type = Platform.PlatformType.ANDROID
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

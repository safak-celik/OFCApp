package com.example.ofcapp.config

import com.example.ofcapp.Platform.PlatformType
import com.example.ofcapp.getPlatform

fun getDisplayAppVersionName(): String = when (getPlatform().type) {
    PlatformType.ANDROID -> ANDROID_APP_VERSION_NAME
    PlatformType.IOS -> IOS_APP_VERSION_NAME
}

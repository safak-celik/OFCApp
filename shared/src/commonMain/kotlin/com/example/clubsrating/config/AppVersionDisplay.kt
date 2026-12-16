package com.example.clubsrating.config

import com.example.clubsrating.Platform.PlatformType
import com.example.clubsrating.getPlatform

fun getDisplayAppVersionName(): String = when (getPlatform().type) {
    PlatformType.ANDROID -> ANDROID_APP_VERSION_NAME
    PlatformType.IOS -> IOS_APP_VERSION_NAME
}

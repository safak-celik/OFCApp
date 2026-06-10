package com.example.ofcapp.config

import com.example.ofcapp.isAndroid
import com.example.ofcapp.isDesktop
import com.example.ofcapp.isIos

fun getDisplayAppVersionName(): String = when {
    isAndroid() -> ANDROID_APP_VERSION_NAME
    isIos() -> IOS_APP_VERSION_NAME
    isDesktop() -> DESKTOP_APP_VERSION_NAME
    else -> "-"
}

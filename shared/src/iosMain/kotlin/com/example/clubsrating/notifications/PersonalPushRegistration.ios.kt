package com.example.clubsrating.notifications

import platform.UIKit.UIDevice

// The FCM token is only available to the native Swift code, which writes the device document.
internal actual suspend fun platformPushToken(): String? = null

internal actual fun platformDeviceId(): String? = UIDevice.currentDevice.identifierForVendor?.UUIDString

internal actual val pushPlatformName: String = "ios"

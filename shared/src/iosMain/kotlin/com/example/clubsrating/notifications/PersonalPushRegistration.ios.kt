package com.example.clubsrating.notifications

import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIDevice

// The FCM token is only available to the native Swift code, which writes the device document.
internal actual suspend fun platformPushToken(): String? = null

internal actual fun platformDeviceId(): String? {
    val settings = NSUserDefaults.standardUserDefaults
    settings.stringForKey(DEVICE_ID_KEY)?.let { return it }
    val id = UIDevice.currentDevice.identifierForVendor?.UUIDString ?: NSUUID().UUIDString
    settings.setObject(id, DEVICE_ID_KEY)
    return id
}

internal actual fun rotatePlatformDeviceId() {
    NSUserDefaults.standardUserDefaults.setObject(NSUUID().UUIDString, DEVICE_ID_KEY)
}

internal actual val pushPlatformName: String = "ios"

private const val DEVICE_ID_KEY = "push_device_id"

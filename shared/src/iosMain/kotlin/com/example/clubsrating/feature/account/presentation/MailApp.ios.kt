package com.example.clubsrating.feature.account.presentation

import androidx.compose.runtime.Composable
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
internal actual fun rememberMailAppOpener(): (() -> Unit)? = {
    // "message://" opens the inbox of the built-in Mail app; if Mail was removed nothing happens.
    NSURL.URLWithString("message://")?.let { url ->
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

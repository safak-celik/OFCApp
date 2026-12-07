package com.example.ofcapp.presentation.login.register

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
internal actual fun rememberEmailAppLauncher(onFailure: () -> Unit): () -> Unit = remember(onFailure) {
    {
        val url = NSURL.URLWithString("message://")
        if (url == null) {
            onFailure()
        } else {
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>()) { opened ->
                if (!opened) onFailure()
            }
        }
    }
}

package com.example.clubsrating.feature.account.presentation

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberMailAppOpener(): (() -> Unit)? {
    val context = LocalContext.current
    return remember(context) {
        {
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // No mail app installed: nothing to open, the user continues in the browser or on another device.
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
            }
        }
    }
}

package com.example.ofcapp.presentation.login.register

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberEmailAppLauncher(onFailure: () -> Unit): () -> Unit {
    val context = LocalContext.current
    return remember(context, onFailure) {
        {
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                onFailure()
            }
        }
    }
}

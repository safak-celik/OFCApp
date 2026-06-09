package com.example.ofcapp.utils

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView

@Composable
actual fun SyncSystemBarAppearance(darkTheme: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return

    SideEffect {
        val activity = view.context.findComponentActivity() ?: return@SideEffect
        val backgroundColor = if (darkTheme) Color(0xFF111414) else Color(0xFFF7F9F8)
        val backgroundColorArgb = backgroundColor.toArgb()

        activity.enableEdgeToEdge(
            statusBarStyle =
                if (darkTheme) {
                    SystemBarStyle.dark(backgroundColorArgb)
                } else {
                    SystemBarStyle.light(backgroundColorArgb, backgroundColorArgb)
                },
            navigationBarStyle =
                if (darkTheme) {
                    SystemBarStyle.dark(backgroundColorArgb)
                } else {
                    SystemBarStyle.light(backgroundColorArgb, backgroundColorArgb)
                },
        )
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}




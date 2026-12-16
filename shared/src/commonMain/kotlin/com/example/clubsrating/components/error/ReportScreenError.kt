package com.example.clubsrating.components.error

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppErrorSheet = staticCompositionLocalOf { AppErrorSheetController() }

/**
 * Connects a screen to the app-wide error sheet. [key] identifies the screen; [isSuppressed] holds the error back while
 * the screen shows a sheet or dialog of its own.
 */
@Composable
fun ReportScreenError(
    key: String,
    error: ScreenError?,
    isLoading: Boolean,
    isSuppressed: Boolean = false,
    onRetry: () -> Unit,
) {
    val controller = LocalAppErrorSheet.current
    val currentOnRetry by rememberUpdatedState(onRetry)
    LaunchedEffect(controller, key, error, isLoading, isSuppressed) {
        when {
            isLoading || isSuppressed -> controller.withdraw(key)
            error == null -> controller.resolved(key)
            else -> controller.report(key, error) { currentOnRetry() }
        }
    }
    DisposableEffect(controller, key) {
        onDispose { controller.withdraw(key) }
    }
}

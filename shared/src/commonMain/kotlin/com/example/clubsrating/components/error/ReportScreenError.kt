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

/**
 * Shows a failed action in the app-wide error sheet until the user closes it. [onDismiss] has to clear the failure
 * that led to [error]. Without [onRetry] the sheet only offers to close.
 */
@Composable
fun ReportActionError(
    key: String,
    error: ScreenError?,
    occurrence: Any? = error,
    isSuppressed: Boolean = false,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    val controller = LocalAppErrorSheet.current
    val currentOnRetry by rememberUpdatedState(onRetry)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(controller, key, error, occurrence, isSuppressed, onRetry == null) {
        if (error == null || isSuppressed) {
            controller.withdraw(key)
        } else {
            controller.reportAction(
                key = key,
                error = error,
                onRetry = if (onRetry == null) null else ({ currentOnRetry?.invoke() }),
                onDismiss = { currentOnDismiss() },
            )
        }
    }
    DisposableEffect(controller, key) {
        onDispose { controller.withdraw(key) }
    }
}

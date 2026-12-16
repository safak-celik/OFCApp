package com.example.clubsrating.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.app_session_loading
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.not_loaded_desc
import clubsrating.composeapp.generated.resources.startup_slow_desc
import clubsrating.composeapp.generated.resources.startup_slow_title
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

private const val ERROR_SHEET_KEY = "startup"
private val SLOW_AFTER = 10.seconds

/**
 * Shown while the stored team is opened. After [SLOW_AFTER] it tells the user and offers to try again; [onRetry] has to
 * restart the work, and [attempt] has to change with it so that the wait starts over.
 */
@Composable
internal fun StartupLoading(
    attempt: Int,
    onRetry: () -> Unit,
) {
    var isSlow by remember(attempt) { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        delay(SLOW_AFTER)
        isSlow = true
    }
    val errorSheet = LocalAppErrorSheet.current
    val retry = {
        errorSheet.onUserRetry(ERROR_SHEET_KEY)
        onRetry()
    }
    ReportScreenError(
        key = ERROR_SHEET_KEY,
        error = if (isSlow) ScreenError(AppError.TIMEOUT, description = Res.string.startup_slow_desc) else null,
        isLoading = !isSlow,
        onRetry = retry,
    )
    // A dismissed sheet belongs to this start; the next slow start is news again.
    DisposableEffect(errorSheet) {
        onDispose { errorSheet.resolved(ERROR_SHEET_KEY) }
    }
    StartupLoadingContent(isSlow = isSlow, onRetry = retry)
}

@Composable
private fun StartupLoadingContent(
    isSlow: Boolean,
    onRetry: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (!isSlow) {
                Text(stringResource(Res.string.app_session_loading))
            } else {
                Column(
                    modifier = Modifier.padding(spacing.spacingM),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
                ) {
                    AppStateHeader(
                        title = stringResource(Res.string.startup_slow_title),
                        description = stringResource(Res.string.not_loaded_desc),
                        icon = Icons.Outlined.Refresh,
                        compact = true,
                    )
                    PrimaryButton(
                        text = stringResource(Res.string.common_retry),
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun StartupLoadingPreview() {
    AppPreview { StartupLoadingContent(isSlow = false, onRetry = {}) }
}

@ScreenPreviews
@Composable
private fun StartupSlowPreview() {
    AppPreview { StartupLoadingContent(isSlow = true, onRetry = {}) }
}

@ScreenPreviews
@Composable
private fun StartupSlowGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            StartupLoadingContent(isSlow = true, onRetry = {})
        }
    }
}

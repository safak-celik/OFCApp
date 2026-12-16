package com.example.clubsrating.components.error

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.error_sheet_action_desc
import clubsrating.composeapp.generated.resources.error_sheet_action_permission_desc
import clubsrating.composeapp.generated.resources.error_sheet_action_title
import clubsrating.composeapp.generated.resources.error_sheet_continue
import clubsrating.composeapp.generated.resources.error_sheet_ea_desc
import clubsrating.composeapp.generated.resources.error_sheet_ea_title
import clubsrating.composeapp.generated.resources.error_sheet_no_internet_desc
import clubsrating.composeapp.generated.resources.error_sheet_no_internet_title
import clubsrating.composeapp.generated.resources.error_sheet_not_found_desc
import clubsrating.composeapp.generated.resources.error_sheet_not_found_title
import clubsrating.composeapp.generated.resources.error_sheet_permission_desc
import clubsrating.composeapp.generated.resources.error_sheet_permission_title
import clubsrating.composeapp.generated.resources.error_sheet_send_pending_desc
import clubsrating.composeapp.generated.resources.error_sheet_server_desc
import clubsrating.composeapp.generated.resources.error_sheet_server_title
import clubsrating.composeapp.generated.resources.error_sheet_stale_desc
import clubsrating.composeapp.generated.resources.error_sheet_timeout_desc
import clubsrating.composeapp.generated.resources.error_sheet_timeout_title
import clubsrating.composeapp.generated.resources.error_sheet_unknown_desc
import clubsrating.composeapp.generated.resources.error_sheet_unknown_title
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerL
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.formatLocalDateTime
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The app-wide error sheet. Placed once, above all screens; screens report to it with [ReportScreenError]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppErrorSheetHost(controller: AppErrorSheetController) {
    val report = controller.current ?: return
    AppModalBottomSheet(
        onDismissRequest = controller::dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        AppErrorSheetContent(
            error = report.error,
            onRetry = if (report.onRetry != null) controller::retry else null,
            onDismiss = controller::dismiss,
        )
    }
}

@Composable
internal fun AppErrorSheetContent(
    error: ScreenError,
    onRetry: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val staleSince = error.staleSince.takeIf { error.hasData }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = spacing.spacingS, end = spacing.spacingS, bottom = spacing.spacingS),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
    ) {
        AppStateHeader(
            title = stringResource(error.title),
            description = if (staleSince != null) {
                stringResource(Res.string.error_sheet_stale_desc, formatLocalDateTime(staleSince))
            } else {
                stringResource(error.text)
            },
            iconBackgroundColor = MaterialTheme.colorScheme.errorContainer,
            iconColor = MaterialTheme.colorScheme.onErrorContainer,
            titleColor = MaterialTheme.colorScheme.error,
            icon = if (staleSince != null) Icons.Outlined.History else error.error.icon,
        )
        VerticalSpacerL()
        if (onRetry != null) {
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.common_retry),
                onClick = onRetry,
            )
        }
        SecondaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(if (error.hasData) Res.string.error_sheet_continue else Res.string.button_close),
            onClick = onDismiss,
        )
    }
}

private val ScreenError.title: StringResource
    get() = if (isAction && error == AppError.UNKNOWN) Res.string.error_sheet_action_title else error.title

private val ScreenError.text: StringResource
    get() = description ?: when {
        isAction && error == AppError.UNKNOWN -> Res.string.error_sheet_action_desc
        isAction && error == AppError.NO_PERMISSION -> Res.string.error_sheet_action_permission_desc
        else -> error.description
    }

private val AppError.title: StringResource
    get() = when (this) {
        AppError.NO_INTERNET -> Res.string.error_sheet_no_internet_title
        AppError.TIMEOUT -> Res.string.error_sheet_timeout_title
        AppError.EA_UNAVAILABLE -> Res.string.error_sheet_ea_title
        AppError.SERVER_UNAVAILABLE -> Res.string.error_sheet_server_title
        AppError.NO_PERMISSION -> Res.string.error_sheet_permission_title
        AppError.NOT_FOUND -> Res.string.error_sheet_not_found_title
        AppError.SEND_PENDING -> Res.string.error_sheet_no_internet_title
        AppError.UNKNOWN -> Res.string.error_sheet_unknown_title
    }

internal val AppError.description: StringResource
    get() = when (this) {
        AppError.NO_INTERNET -> Res.string.error_sheet_no_internet_desc
        AppError.TIMEOUT -> Res.string.error_sheet_timeout_desc
        AppError.EA_UNAVAILABLE -> Res.string.error_sheet_ea_desc
        AppError.SERVER_UNAVAILABLE -> Res.string.error_sheet_server_desc
        AppError.NO_PERMISSION -> Res.string.error_sheet_permission_desc
        AppError.NOT_FOUND -> Res.string.error_sheet_not_found_desc
        AppError.SEND_PENDING -> Res.string.error_sheet_send_pending_desc
        AppError.UNKNOWN -> Res.string.error_sheet_unknown_desc
    }

private val AppError.icon: ImageVector
    get() = when (this) {
        AppError.NO_INTERNET, AppError.SEND_PENDING -> Icons.Outlined.WifiOff
        AppError.TIMEOUT -> Icons.Outlined.HourglassEmpty
        AppError.EA_UNAVAILABLE, AppError.SERVER_UNAVAILABLE -> Icons.Outlined.CloudOff
        AppError.NO_PERMISSION -> Icons.Outlined.Lock
        AppError.NOT_FOUND -> Icons.Outlined.SearchOff
        AppError.UNKNOWN -> Icons.Outlined.ErrorOutline
    }

@ComponentPreviews
@Composable
private fun NoInternetErrorSheetPreview() {
    AppPreview { AppErrorSheetContent(ScreenError(AppError.NO_INTERNET), {}, {}) }
}

@ComponentPreviews
@Composable
private fun StaleDataErrorSheetPreview() {
    AppPreview {
        AppErrorSheetContent(ScreenError(AppError.EA_UNAVAILABLE, hasData = true, staleSince = Instant.parse("2026-12-16T13:32:00Z")), {}, {})
    }
}

@ComponentPreviews
@Composable
private fun UnknownErrorSheetGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            AppErrorSheetContent(ScreenError(AppError.UNKNOWN), {}, {})
        }
    }
}

package com.example.clubsrating.components.error

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.example.clubsrating.core.error.AppError

/**
 * Decides which error the app-wide sheet shows:
 * - there is one sheet, however many failures are reported,
 * - a load error the user dismissed stays away until the user tries again or the screen loaded successfully,
 * - a failed action is answered every time, and before any load error,
 * - a screen that is gone or loading has nothing to show.
 */
@Stable
class AppErrorSheetController {
    /** [onDismiss] is set for failed actions: dismissing them clears the failure at its source. */
    data class Report(val key: String, val error: ScreenError, val onRetry: (() -> Unit)?, val onDismiss: (() -> Unit)? = null) {
        val isAction: Boolean get() = onDismiss != null
    }

    private val reports = mutableStateListOf<Report>()
    private val dismissed = mutableStateMapOf<String, AppError>()

    val current: Report?
        get() = reports.lastOrNull { it.isAction }
            ?: reports.lastOrNull { dismissed[it.key] != it.error.error }

    fun report(
        key: String,
        error: ScreenError,
        onRetry: () -> Unit,
    ) {
        add(Report(key, error, onRetry))
    }

    fun reportAction(
        key: String,
        error: ScreenError,
        onRetry: (() -> Unit)?,
        onDismiss: () -> Unit,
    ) {
        add(Report(key, error.copy(isAction = true), onRetry, onDismiss))
    }

    private fun add(report: Report) {
        reports.removeAll { it.key == report.key }
        reports.add(report)
    }

    /** The screen is loading, covered or gone. What the user dismissed is remembered. */
    fun withdraw(key: String) {
        reports.removeAll { it.key == key }
    }

    /** The screen loaded without a problem: its next failure is news again. */
    fun resolved(key: String) {
        withdraw(key)
        dismissed.remove(key)
    }

    /** The user asked for new data, e.g. by pulling to refresh. */
    fun onUserRetry(key: String) {
        dismissed.remove(key)
    }

    fun retry() {
        val report = current ?: return
        if (report.isAction) {
            withdraw(report.key)
            report.onDismiss?.invoke()
        } else {
            dismissed.remove(report.key)
        }
        report.onRetry?.invoke()
    }

    /** Closes the sheet for everything that is currently reported, so that no second sheet follows the first. */
    fun dismiss() {
        val closing = reports.toList()
        closing.forEach { report ->
            if (report.isAction) withdraw(report.key) else dismissed[report.key] = report.error.error
        }
        closing.forEach { it.onDismiss?.invoke() }
    }
}

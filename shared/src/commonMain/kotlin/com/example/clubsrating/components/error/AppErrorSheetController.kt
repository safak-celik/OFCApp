package com.example.clubsrating.components.error

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.example.clubsrating.core.error.AppError

/**
 * Decides which error the app-wide sheet shows:
 * - there is one sheet, however many failures are reported,
 * - an error the user dismissed stays away until the user tries again or the screen loaded successfully,
 * - a screen that is gone or loading has nothing to show.
 */
@Stable
class AppErrorSheetController {
    data class Report(val key: String, val error: ScreenError, val onRetry: () -> Unit)

    private val reports = mutableStateListOf<Report>()
    private val dismissed = mutableStateMapOf<String, AppError>()

    val current: Report?
        get() = reports.lastOrNull { dismissed[it.key] != it.error.error }

    fun report(
        key: String,
        error: ScreenError,
        onRetry: () -> Unit,
    ) {
        reports.removeAll { it.key == key }
        reports.add(Report(key, error, onRetry))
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
        dismissed.remove(report.key)
        report.onRetry()
    }

    /** Closes the sheet for everything that is currently reported, so that no second sheet follows the first. */
    fun dismiss() {
        reports.forEach { dismissed[it.key] = it.error.error }
    }
}

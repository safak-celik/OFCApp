package com.example.clubsrating.presentation.teamcalendar

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberCalendarExporter(): ((CalendarExportEvent) -> Unit)? {
    val context = LocalContext.current
    return remember(context) {
        { event ->
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, event.title)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
                putExtra(CalendarContract.Events.EVENT_TIMEZONE, event.timeZoneId)
            }
            context.startActivity(intent)
        }
    }
}

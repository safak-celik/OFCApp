package com.example.clubsrating.presentation.teamcalendar

import androidx.compose.runtime.Composable
import com.example.clubsrating.domain.model.teamcalendar.CalendarExportData

internal typealias CalendarExportEvent = CalendarExportData

@Composable
internal expect fun rememberCalendarExporter(): ((CalendarExportEvent) -> Unit)?

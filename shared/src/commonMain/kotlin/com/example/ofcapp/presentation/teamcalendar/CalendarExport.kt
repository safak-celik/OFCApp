package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.runtime.Composable
import com.example.ofcapp.domain.model.teamcalendar.CalendarExportData

internal typealias CalendarExportEvent = CalendarExportData

@Composable
internal expect fun rememberCalendarExporter(): ((CalendarExportEvent) -> Unit)?

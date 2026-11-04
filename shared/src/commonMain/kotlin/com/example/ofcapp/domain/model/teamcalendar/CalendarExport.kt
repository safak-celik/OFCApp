package com.example.ofcapp.domain.model.teamcalendar

data class CalendarExportData(
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val timeZoneId: String,
)

sealed interface CalendarExportPreparation {
    data class Ready(val export: CalendarExportData) : CalendarExportPreparation
    data object Unavailable : CalendarExportPreparation
    data object InvalidLocalTime : CalendarExportPreparation
}

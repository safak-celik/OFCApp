package com.example.ofcapp.presentation.teamcalendar.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ofcapp.presentation.teamcalendar.CalendarEventType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.plus
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.calendar_date
import ofcapp.composeapp.generated.resources.calendar_day_friday
import ofcapp.composeapp.generated.resources.calendar_day_monday
import ofcapp.composeapp.generated.resources.calendar_day_saturday
import ofcapp.composeapp.generated.resources.calendar_day_sunday
import ofcapp.composeapp.generated.resources.calendar_day_thursday
import ofcapp.composeapp.generated.resources.calendar_day_tuesday
import ofcapp.composeapp.generated.resources.calendar_day_wednesday
import ofcapp.composeapp.generated.resources.calendar_today
import ofcapp.composeapp.generated.resources.calendar_tomorrow
import ofcapp.composeapp.generated.resources.event_type_friendly_match
import ofcapp.composeapp.generated.resources.event_type_league_match
import ofcapp.composeapp.generated.resources.event_type_play_offs
import ofcapp.composeapp.generated.resources.event_type_stream
import ofcapp.composeapp.generated.resources.event_type_tournament
import ofcapp.composeapp.generated.resources.event_type_training
import ofcapp.composeapp.generated.resources.month_april
import ofcapp.composeapp.generated.resources.month_august
import ofcapp.composeapp.generated.resources.month_december
import ofcapp.composeapp.generated.resources.month_february
import ofcapp.composeapp.generated.resources.month_january
import ofcapp.composeapp.generated.resources.month_july
import ofcapp.composeapp.generated.resources.month_june
import ofcapp.composeapp.generated.resources.month_march
import ofcapp.composeapp.generated.resources.month_may
import ofcapp.composeapp.generated.resources.month_november
import ofcapp.composeapp.generated.resources.month_october
import ofcapp.composeapp.generated.resources.month_september
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun calendarEventTypeLabel(type: CalendarEventType): String = stringResource(
    when (type) {
        CalendarEventType.STREAM -> Res.string.event_type_stream
        CalendarEventType.FRIENDLY_MATCH -> Res.string.event_type_friendly_match
        CalendarEventType.TRAINING -> Res.string.event_type_training
        CalendarEventType.LEAGUE_MATCH -> Res.string.event_type_league_match
        CalendarEventType.PLAY_OFFS -> Res.string.event_type_play_offs
        CalendarEventType.TOURNAMENT -> Res.string.event_type_tournament
    },
)

internal fun CalendarEventType.icon(): ImageVector = when (this) {
    CalendarEventType.STREAM -> Icons.Outlined.LiveTv
    CalendarEventType.FRIENDLY_MATCH -> Icons.Outlined.Handshake
    CalendarEventType.TRAINING -> Icons.Outlined.FitnessCenter
    CalendarEventType.LEAGUE_MATCH -> Icons.Outlined.EmojiEvents
    CalendarEventType.PLAY_OFFS -> Icons.Outlined.Timer
    CalendarEventType.TOURNAMENT -> Icons.Outlined.Groups
}

@Composable
internal fun calendarDateLabel(date: LocalDate): String =
    stringResource(Res.string.calendar_date, date.day, calendarMonthLabel(date.month), date.year)

internal enum class CalendarDateRelation {
    TODAY,
    TOMORROW,
    OTHER,
}

internal fun calendarDateRelation(
    date: LocalDate,
    today: LocalDate,
): CalendarDateRelation = when (date) {
    today -> CalendarDateRelation.TODAY
    today.plus(DatePeriod(days = 1)) -> CalendarDateRelation.TOMORROW
    else -> CalendarDateRelation.OTHER
}

@Composable
internal fun calendarEventDateLabel(
    date: LocalDate,
    today: LocalDate,
): String = when (calendarDateRelation(date, today)) {
    CalendarDateRelation.TODAY -> stringResource(Res.string.calendar_today)
    CalendarDateRelation.TOMORROW -> stringResource(Res.string.calendar_tomorrow)
    CalendarDateRelation.OTHER -> calendarDateLabel(date)
}

@Composable
internal fun calendarMonthLabel(month: Month): String = stringResource(
    when (month) {
        Month.JANUARY -> Res.string.month_january
        Month.FEBRUARY -> Res.string.month_february
        Month.MARCH -> Res.string.month_march
        Month.APRIL -> Res.string.month_april
        Month.MAY -> Res.string.month_may
        Month.JUNE -> Res.string.month_june
        Month.JULY -> Res.string.month_july
        Month.AUGUST -> Res.string.month_august
        Month.SEPTEMBER -> Res.string.month_september
        Month.OCTOBER -> Res.string.month_october
        Month.NOVEMBER -> Res.string.month_november
        Month.DECEMBER -> Res.string.month_december
    },
)

@Composable
internal fun calendarDayLabel(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> Res.string.calendar_day_monday
        DayOfWeek.TUESDAY -> Res.string.calendar_day_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.calendar_day_wednesday
        DayOfWeek.THURSDAY -> Res.string.calendar_day_thursday
        DayOfWeek.FRIDAY -> Res.string.calendar_day_friday
        DayOfWeek.SATURDAY -> Res.string.calendar_day_saturday
        DayOfWeek.SUNDAY -> Res.string.calendar_day_sunday
    },
)

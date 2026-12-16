package com.example.clubsrating.utils

import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

fun formatLocalDateTime(
    instant: Instant,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val dateTime = instant.toLocalDateTime(timeZone)
    val day = dateTime.day.toString().padStart(2, '0')
    val month = dateTime.month.number.toString().padStart(2, '0')
    val hour = dateTime.hour.toString().padStart(2, '0')
    val minute = dateTime.minute.toString().padStart(2, '0')
    return "$day.$month.${dateTime.year} $hour:$minute"
}

/**
 * Formatiert einen Unix-Timestamp (in Millisekunden) in deutsches Datumsformat.
 *
 * Format: dd.MM.yyyy HH:mm:ss
 * Beispiel: 05.06.2026 09:50:19
 *
 * Nutzen: Bessere Lesbarkeit von Timestamps in der Firebase Console.
 */
fun formatTimestampForFirebase(epochMillis: Long): String = runCatching {
    if (epochMillis <= 0L) return "N/A"

    val instant = Instant.fromEpochMilliseconds(epochMillis)
    val localDateTime = instant.toLocalDateTime(TimeZone.of("Europe/Berlin"))
    val day = localDateTime.day.toString().padStart(2, '0')
    val month = localDateTime.month.number.toString().padStart(2, '0')
    val year = localDateTime.year
    val hour = localDateTime.hour.toString().padStart(2, '0')
    val minute = localDateTime.minute.toString().padStart(2, '0')
    val second = localDateTime.second.toString().padStart(2, '0')
    "$day.$month.$year $hour:$minute:$second"
}.getOrElse { "N/A" }

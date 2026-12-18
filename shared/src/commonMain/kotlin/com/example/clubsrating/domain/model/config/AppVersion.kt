package com.example.clubsrating.domain.model.config

/**
 * True when [installed] is lower than [minimum]. Both are compared per dot-separated number ("2.10.0" > "2.9.9"),
 * missing parts count as 0 and suffixes like "-beta" are ignored.
 * A blank or unreadable [minimum] or [installed] never counts as outdated, so a wrong value cannot lock users out.
 */
fun isAppVersionBelow(
    installed: String,
    minimum: String,
): Boolean {
    val installedParts = parseVersionParts(installed) ?: return false
    val minimumParts = parseVersionParts(minimum) ?: return false
    for (index in 0 until maxOf(installedParts.size, minimumParts.size)) {
        val installedPart = installedParts.getOrElse(index) { 0 }
        val minimumPart = minimumParts.getOrElse(index) { 0 }
        if (installedPart != minimumPart) return installedPart < minimumPart
    }
    return false
}

private fun parseVersionParts(version: String): List<Int>? {
    val parts = version.trim().split('.').map { part -> part.takeWhile { it.isDigit() } }
    if (parts.isEmpty() || parts.any { it.isEmpty() }) return null
    return parts.map { it.toIntOrNull() ?: return null }
}

package com.example.ofcapp.screens.whatsnew

import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.v2_1_1_themes

/**
 * Hardcoded Release-Notes pro App-Version.
 *
 * Hier trägst du für jede neue Version eine Liste von [NewFeaturePageUiModel] ein.
 * Gibt es für eine Version keinen Eintrag, wird der "What's New"-Screen **nicht** angezeigt.
 *
 * Konvention:
 *  - Key = exakter Versions-String aus [com.example.ofcapp.config.getDisplayAppVersionName]
 *  - Letzte Seite = wird automatisch mit "Los geht's!"-Button gerendert (in der UI)
 *
 * Beispiel-Einträge für Version 2.0.6 – vor dem Release durch echte Inhalte ersetzen.
 */
object WhatsNewReleaseNotes {

    /**
     * Gibt die Release-Notes-Seiten für eine bestimmte [version] zurück
     * oder `null`, wenn für diese Version keine Notes definiert sind.
     */

    fun getPagesForVersion(version: String): List<NewFeaturePageUiModel>? = when (version) {
        // ----------------------------------------------------------------
        // Version 2.1.1
        // ----------------------------------------------------------------
        "2.1.1" ->
            listOf(
                NewFeaturePageUiModel(
                    title = "Version 2.1.1 ist da! 🎉",
                    description = "Wir haben fleißig an deiner App geschraubt und das Erlebnis für dein Team massiv verbessert.",
                ),
                NewFeaturePageUiModel(
                    title = "Nichts mehr verpassen",
                    description = "Sei immer als Erstes informiert. " +
                            "Mit unseren Benachrichtigungen bleibst du stets auf dem aktuellen Stand, sobald neue Events für euch geplant werden."
                ),
                NewFeaturePageUiModel(
                    images = listOf(Res.drawable.v2_1_1_themes),
                    title = "Gestalte die App nach deinen Wünschen!",
                    description = "Dein Style, deine App! Wähle in den Einstellungen aus 5 stylischen Farbpaletten und " +
                            "verpasse der kompletten App im Handumdrehen einen frischen neuen Look.",
                ),
            )

        // ----------------------------------------------------------------
        // Zukünftige Versionen hier ergänzen:
        // "2.1.2" -> listOf(...)
        // ----------------------------------------------------------------

        else -> null
    }
}

/**
 * Vergleicht zwei Versions-Strings im Format "MAJOR.MINOR.PATCH".
 *
 * @return < 0 wenn [v1] kleiner als [v2]
 *          = 0 wenn gleich
 *          > 0 wenn [v1] größer als [v2]
 */
fun compareVersions(
    v1: String,
    v2: String,
): Int {
    val parts1 = v1.split(".").map { it.toIntOrNull() ?: 0 }
    val parts2 = v2.split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(parts1.size, parts2.size)
    for (i in 0 until maxLen) {
        val a = parts1.getOrElse(i) { 0 }
        val b = parts2.getOrElse(i) { 0 }
        if (a != b) return a - b
    }
    return 0
}

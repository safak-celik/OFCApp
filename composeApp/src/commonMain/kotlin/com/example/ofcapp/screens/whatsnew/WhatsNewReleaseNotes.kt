package com.example.ofcapp.screens.whatsnew

import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.v2_1_team_calender_1
import ofcapp.composeapp.generated.resources.v2_1_team_calender_2
import ofcapp.composeapp.generated.resources.v2_1_team_calender_3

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
        // Version 2.1.0
        // ----------------------------------------------------------------
        "2.1.0" ->
            listOf(
                NewFeaturePageUiModel(
                    title = "Version 2.1.0 ist da! 🎉",
                    description = "Wir haben fleißig an deiner App geschraubt und das Erlebnis für dein Team massiv verbessert.",
                ),
                NewFeaturePageUiModel(
                    images = listOf(Res.drawable.v2_1_team_calender_1),
                    title = "Alles im Blick: Team-Kalender",
                    description = "Nie wieder den Überblick verlieren! Finde alle Trainings, " +
                        "Matches und Turniere deines Teams übersichtlich in einem neuen Kalender-Tab.",
                ),
                NewFeaturePageUiModel(
                    images = listOf(Res.drawable.v2_1_team_calender_2),
                    title = "Events spielend leicht erstellen",
                    description = "Ob Training oder großes Match: Erstelle neue Team-Events mit nur wenigen Klicks und" +
                        " warte bis deine Team Kollegen abgestimmt haben.",
                ),
                NewFeaturePageUiModel(
                    images = listOf(Res.drawable.v2_1_team_calender_3),
                    title = "Mit einem Klick dabei",
                    description = "Zeige deinem Team sofort, ob du am Start bist! Mit dem neuen Daumen-hoch/Daumen-runter System ist " +
                        "deine Zu- oder Absage in Sekunden erledigt.",
                ),
            )

        // ----------------------------------------------------------------
        // Zukünftige Versionen hier ergänzen:
        // "2.1.0" -> listOf(...)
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

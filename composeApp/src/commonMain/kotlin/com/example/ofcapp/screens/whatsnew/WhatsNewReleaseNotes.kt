package com.example.ofcapp.screens.whatsnew

import androidx.compose.runtime.Composable
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.onboarding_1_0
import ofcapp.composeapp.generated.resources.onboarding_1_1
import ofcapp.composeapp.generated.resources.onboarding_2_0
import org.jetbrains.compose.resources.painterResource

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

    fun getPagesForVersion(version: String): List<NewFeaturePageUiModel>? =
        when (version) {
            // ----------------------------------------------------------------
            // Version 2.0.6
            // ----------------------------------------------------------------
            "2.0.6" ->
                listOf(
                    NewFeaturePageUiModel(
                        images = listOf(
                            Res.drawable.onboarding_2_0,
                        ),
                        title = "Willkommen bei Version 2.0.6 🎉",
                        description =
                            "Wir haben fleißig gearbeitet und einige coole neue Funktionen für dich.",
                    ),
                    NewFeaturePageUiModel(
                        images = listOf(
                            Res.drawable.onboarding_1_0,
                        ),
                        title = "Verbesserte Statistiken",
                        description =
                            "Deine Spieler-Statistiken sind jetzt noch detaillierter – " +
                                    "verfolge Trends und Entwicklungen auf einen Blick.",
                    ),
                    NewFeaturePageUiModel(
                        images = listOf(
                            Res.drawable.onboarding_1_0,
                        ),

                        title = "Schnellere Push-Benachrichtigungen",
                        description =
                            "Availability-Benachrichtigungen kommen jetzt noch schneller an " +
                                    "und öffnen direkt den richtigen Tab.",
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
 * @return  < 0 wenn [v1] kleiner als [v2]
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


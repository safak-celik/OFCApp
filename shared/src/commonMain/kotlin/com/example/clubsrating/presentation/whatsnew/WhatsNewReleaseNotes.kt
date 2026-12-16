package com.example.clubsrating.presentation.whatsnew

import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.v2_2_0_lineup

/**
 * Hardcoded Release-Notes pro App-Version.
 *
 * Hier trägst du für jede neue Version eine Liste von [NewFeaturePageUiModel] ein.
 * Gibt es für eine Version keinen Eintrag, wird der "What's New"-Screen **nicht** angezeigt.
 *
 * Konvention:
 *  - Key = exakter Versions-String aus [com.example.clubsrating.config.getDisplayAppVersionName]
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
        // Version 2.2.0
        // ----------------------------------------------------------------
        "2.2.0" ->
            listOf(
                NewFeaturePageUiModel(
                    title = "Version 2.2.0 ist da! 🎉",
                    description = "Wir haben fleißig an deiner App geschraubt und das Erlebnis für dein Team massiv verbessert.",
                ),
                NewFeaturePageUiModel(
                    images = listOf(Res.drawable.v2_2_0_lineup),
                    title = "Deine Startelf. Dein Matchplan. ⚽",
                    description =
                    "Das neue Kader-Feature unter ClubStats ist live. Ab sofort orchestriert euer Host den perfekten Kader direkt in der App: " +
                        "Positionen clever besetzen, Spieler nahtlos einteilen und schon vor dem Anpfiff den absoluten Überblick genießen. " +
                        "So smart sieht moderne Spielvorbereitung aus.",
                ),
            )

        // ----------------------------------------------------------------
        // Version 3.0.0 – persönliche Konten
        // ----------------------------------------------------------------
        "3.0.0" ->
            listOf(
                NewFeaturePageUiModel(
                    title = "Version 3.0 – dein eigenes Konto 🎉",
                    description =
                    "Schluss mit Team-Passwörtern: Du meldest dich jetzt mit deinem persönlichen Konto an – per E-Mail, Google oder Apple. " +
                        "Sicherer für dein Team und auf all deinen Geräten gleich.",
                ),
                NewFeaturePageUiModel(
                    title = "Einladungscode statt Passwort 🔑",
                    description =
                    "Hosts laden Mitspieler jetzt per Einladungscode ein – auf Wunsch direkt aus dem EA-Kader. " +
                        "Code eingeben, Konto anlegen, und du bist automatisch in deiner Mannschaft.",
                ),
                NewFeaturePageUiModel(
                    title = "Mehrere Mannschaften, ein Konto 🔄",
                    description =
                    "Du spielst in mehreren Teams? Wechsle oben auf der Startseite mit einem Tipp zwischen deinen Mannschaften. " +
                        "Hosts verwalten Rollen und Mitglieder unter „Meine Mannschaften“.",
                ),
                NewFeaturePageUiModel(
                    title = "Deine Daten, deine Kontrolle 🛡️",
                    description =
                    "Dein Konto verwaltest du selbst: E-Mail-Adresse ändern (bei Anmeldung per E-Mail) oder das Konto vollständig löschen – " +
                        "jederzeit und direkt in der App.",
                ),
            )

        // ----------------------------------------------------------------
        // Zukünftige Versionen hier ergänzen:
        // "2.1.3" -> listOf(...)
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

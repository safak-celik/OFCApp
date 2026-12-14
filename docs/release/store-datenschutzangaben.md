# Store-Datenschutzangaben (Version 3.0.0)

Abgeleitet aus dem Code am 2026-12-15. Vor dem Ausfüllen prüfen, ob sich seitdem etwas an Datenflüssen geändert hat.
Rechtlich nicht geprüft – die Angaben müssen zur Datenschutzerklärung (`privacy-site/datenschutz`) passen.

## Welche Daten die App verarbeitet

| Daten | Wo / Wofür | Pflicht? | Mit Konto verknüpft |
|---|---|---|---|
| E-Mail-Adresse | Firebase Auth (Anmeldung, Bestätigung, Passwort zurücksetzen); bei Team-Registrierung als Hash in `team_registration_emails`; bei Konfliktmeldungen in `team_disputes` | Ja | Ja |
| Konto-ID (Firebase UID) | Auth, Mitgliedschaften (`team_registry/*/members`, `account_teams`), Feedback | Ja | Ja |
| Name (vom Nutzer gewählter Spielername; bei Google/Apple ggf. Profilname in Firebase Auth) | Mannschaftskader, Abstimmungen, Feedback | Ja | Ja |
| Nutzerinhalte | Bewertungen/Abstimmungen (Poll, Spieler des Tages), Verfügbarkeit, Kalendertermine, Aufstellungen, App-Feedback (Freitext), Konfliktmeldungen (Freitext) | Ja (Funktion der App) | Ja |
| Push-Token + Geräte-ID | `account_push/{uid}/devices/{deviceId}` für Benachrichtigungen | Nein (nur mit Mitteilungs-Erlaubnis) | Ja |
| Nutzungsdaten (Analytics) | Firebase/Google Analytics: Screens, eigene Events (ohne Inhalte, s. `AnalyticsSchema.kt`), automatische Events (erster Start, Sitzungen) | Nein – **nur nach Einwilligung** im Consent-Sheet | Nein (App-Instanz-ID) |
| Geräte-/Instanz-IDs | Analytics-App-Instanz-ID, Firebase Installations (Remote Config), App Check (Play Integrity / App Attest) | Teilweise | Nein |
| Werbe-ID (Android) | Wird von Firebase Analytics angefordert (`AD_ID`-Berechtigung im Manifest) – siehe Entscheidung unten | Nein | Nein |

Nicht vorhanden: Werbung, Werbenetzwerke, Crash-Reporting, Standort-Abfrage, Kontakte, Fotos, Zahlungsdaten, Tracking über Apps hinweg (kein ATT-Dialog).

Externe Abrufe: Club-Statistiken werden direkt von EA-Servern (`proclubs.ea.com`) geladen. Dabei sieht EA die IP-Adresse des Geräts und die gesuchten Clubs – in der Datenschutzerklärung erwähnen. Kein Datenteilen im Sinne der Stores (keine Weitergabe gespeicherter Nutzerdaten an EA).

Alle Übertragungen sind verschlüsselt (HTTPS/TLS). Löschung: in der App (Konto → „Konto löschen“, auch in den Einstellungen) und über die Web-Seite `privacy-site/konto-loeschen`.

## Google Play – Datensicherheit

- **Werden Daten erhoben oder geteilt?** Ja, erhoben. Geteilt: Nein (Firebase/Google ist Auftragsverarbeiter, zählt laut Play nicht als „Teilen“).
- **Verschlüsselung bei der Übertragung:** Ja.
- **Löschung anfordern möglich:** Ja – In-App und Web-URL der Seite „Konto löschen“ (nach Hosting-Deploy eintragen).

| Play-Kategorie | Datentyp | Zweck | Optional? |
|---|---|---|---|
| Persönliche Daten | E-Mail-Adresse | App-Funktionalität, Kontoverwaltung | Nein |
| Persönliche Daten | Nutzer-IDs | App-Funktionalität, Kontoverwaltung | Nein |
| Persönliche Daten | Name | App-Funktionalität | Nein |
| App-Aktivitäten | Sonstige nutzergenerierte Inhalte | App-Funktionalität | Nein |
| App-Aktivitäten | App-Interaktionen | Analysen | Ja (Einwilligung) |
| Geräte- oder andere IDs | Geräte- oder andere IDs | App-Funktionalität (Push), Analysen, Betrugsprävention/Sicherheit (App Check) | Teilweise |

Abgleich mit der offiziellen Firebase-Offenlegung: <https://firebase.google.com/docs/android/play-data-disclosure>
(dort steht je SDK, welche Datentypen Analytics, Messaging, Installations und App Check erheben).

**Werbe-ID (Play Console → „Werbe-ID“):** Die App deklariert derzeit `com.google.android.gms.permission.AD_ID`.
Entscheidung nötig:
1. Behalten → in der Play Console „Ja, für Analysen“ angeben, Datentyp „Geräte- oder andere IDs“ inkl. Werbe-ID.
2. Entfernen (empfohlen, da keine Werbung) → im `AndroidManifest.xml`
   `<uses-permission android:name="com.google.android.gms.permission.AD_ID" tools:node="remove" />` (ebenso `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`)
   und `<meta-data android:name="google_analytics_adid_collection_enabled" android:value="false" />`; danach „Nein“ angeben.
   Folge: Analytics liefert keine demografischen/Interessen-Daten.

**App-Zugriff:** „Alle oder einige Funktionen sind eingeschränkt“ → Prüf-Konto (E-Mail + Passwort, verifiziert, Mitglied einer Test-Mannschaft) mit kurzer Anleitung hinterlegen.

## Apple App Store – App-Datenschutz

Tracking: **Nein** (keine Daten zum Tracking über Apps/Websites anderer Unternehmen, kein IDFA-Zugriff).

| Apple-Kategorie | Datentyp | Zwecke | Mit Identität verknüpft | Tracking |
|---|---|---|---|---|
| Kontaktinformationen | E-Mail-Adresse | App-Funktionalität | Ja | Nein |
| Kontaktinformationen | Name | App-Funktionalität | Ja | Nein |
| Benutzerinhalte | Andere Benutzerinhalte | App-Funktionalität | Ja | Nein |
| Benutzerinhalte | Kundensupport (Feedback, Konfliktmeldungen) | App-Funktionalität | Ja | Nein |
| Kennungen | Benutzer-ID | App-Funktionalität | Ja | Nein |
| Kennungen | Geräte-ID | App-Funktionalität (Push), Analysen | Nein | Nein |
| Nutzungsdaten | Produktinteraktion | Analysen | Nein | Nein |

**App Review Information:** Prüf-Konto (Benutzername/Passwort) eintragen; Hinweis in den Notizen:
„Anmeldung per E-Mail, Google oder Sign in with Apple. Konto löschen: Konto → Konto löschen (auch unter Einstellungen).
Das Prüf-Konto ist Mitglied der Mannschaft ‚…‘, damit alle Funktionen sichtbar sind.“

## Was sich in 3.0.0 gegenüber 2.x geändert hat (für die Angaben relevant)

- Neu: persönliche Konten (E-Mail, Name, Konto-ID), Einladungen, Konto- und E-Mail-Verwaltung, Kontolöschung.
- Entfallen: Team-Passwörter, anonyme Firebase-Sitzungen.
- Analytics: automatische Erfassung erst nach Einwilligung (vorher sammelte das SDK schon vor der Zustimmung).
- Neu: App Check (Play Integrity / App Attest) – Gerätebestätigung, keine Nutzerinhalte.

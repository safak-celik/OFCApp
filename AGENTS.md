# AGENTS.md

## Projekt-Schnellbild
- Kotlin Multiplatform + Compose Multiplatform; Kernlogik liegt fast komplett in `shared/src/commonMain/kotlin`.
- Gradle-Module: `:shared` (KMP library) und `:androidApp` (Android app).
- In `:shared` werden Poll/POTD und ClubStats schrittweise feature-first unter `feature/<name>/{data,domain,presentation}` organisiert. Neue Änderungen an diesen Bereichen gehören in `feature/poll` bzw. `feature/clubstats`; andere Bereiche werden noch aus den bisherigen globalen Paketen migriert.
- Die Feature-Struktur besteht derzeit aus Kotlin-Paketen innerhalb von `:shared`, nicht aus eigenen Gradle-Modulen. Gemeinsamer Code gehört in `core` oder die passenden globalen Pakete; aus der Paketmigration entstehen keine neuen Gradle-Module.
- Repository-Verträge und fachliche Regeln gehören in `domain`; Firebase-/Firestore- und andere externe Implementierungen gehören in `data`. Konkrete Implementierungen werden nach ihrer Technologie benannt (z. B. `FirestorePollRepository`), nicht mit `Domain` präfixiert. `presentation` und UI dürfen keine Typen aus `data` importieren, sondern verwenden Domain-Verträge und UseCases.
- Plattform-Entrypoints liegen in:
  - Android: `clubsrating`
  - iOS: `clubsrating` + Swift Host-App unter `iosApp/iosApp/`.
- DI läuft über Koin (`clubsrating`). Koin wird pro Plattform genau einmal gestartet: Android in `clubsrating`, iOS in `clubsrating`.

## Abhängigkeitsregeln
Die Regeln gelten auf Paketebene innerhalb der aktuellen `:shared`-Struktur; Gradle kann sie noch nicht pro Feature erzwingen.
- `feature/<name>/presentation` darf das eigene `domain` sowie gemeinsame UI-/Anwendungsbausteine verwenden. Es darf keine Typen aus `feature/<name>/data` importieren; wenn nötig, wird die Abhängigkeit über Domain-Verträge oder UseCases hergestellt.
- `feature/<name>/data` darf vom eigenen `domain` und externen SDKs abhängen, aber nicht von `presentation`.
- `feature/<name>/domain` enthält Modelle, Repository-Verträge, UseCases und fachliche Regeln. Es darf nicht von `data`, `presentation`, Firebase, Compose oder anderen Infrastrukturdetails abhängen.
- Neue direkte Abhängigkeiten zwischen Features vermeiden. Bestehende Querabhängigkeiten auf Domain-Typen werden schrittweise in gemeinsame Pakete wie `core` oder passende globale Bereiche verschoben; Querabhängigkeiten auf Data- oder Presentation-Schichten sind nicht zulässig.
- `di/KoinModules.kt` und die Plattform-Entrypoints sind Composition Roots: Dort werden Domain-Verträge mit konkreten Data-Implementierungen verbunden. Plattformabhängiger Code gehört in `androidMain`/`iosMain`, nicht in `commonMain`.
- `:androidApp` hängt von `:shared` ab; gemeinsame App- und Fachlogik bleibt in `:shared`.
- `./gradlew :shared:check` führt den Layer-Grenzcheck für die Feature-Pakete automatisch mit aus.

## Domänen- und Datenfluss (wichtig vor Änderungen)
- Club-Kontext ist global über `ActiveClub`/`ClubCatalog` (`clubsrating`); viele Repositories lesen Firestore-Pfade dynamisch via `ActiveClub.current.firestoreId`.
- Login über persönliche Firebase-Konten (E-Mail/Passwort, Google, Apple; `feature/account`). Mannschaften, Mitgliedschaften, Rollen und Spielerprofile liegen serverseitig in `team_registry/{teamId}` (+ `members/{uid}`, `players/{id}`, `invitations/{id}`) mit Index `account_teams/{uid}/memberships/{teamId}`; schreiben dürfen nur Cloud Functions (`functions/team-registry.js`). Team-IDs: `pt_<platform>_<eaClubId>`.
- Wird eine Mannschaft geöffnet, setzt `application/PersonalTeamSessions` die gemeinsamen Sitzungsobjekte (`LoginSessionStore`, `ActiveClub`, Kader/Hosts in `PlayerDirectory`); `application/TeamSessionViewModel` steuert Hauptbereich, Demo-Einstieg und „Mannschaft wechseln“.
- Poll/POTD sind club-namespaced unter `clubs/{clubId}/...`. Poll/POTD-UseCases liegen unter `clubsrating`.
- Firestore Rules erzwingen dieses Modell (`firestore.rules`): Zugriff auf `clubs/{clubId}/...` nur für aktive Mitglieder aus `team_registry/{clubId}/members`, Host-Rechte und Spielername kommen von dort. Das frühere anonyme `app_sessions` ist gesperrt.
- Registrierung neuer Mannschaften ist über `team_registration_control/state` gesteuert (`enabled`, `legacyResetComplete`, `legacyAccessDisabled`; vorher nur `testAccountIds`).
- App-Disable/Club-Blocking kommt aus Firebase Remote Config (`clubsrating`, Keys `is_app_active`, `blocked_clubs_json`).

## Push-Architektur
- Jedes Gerät eines Kontos schreibt sein FCM-Token nach `account_push/{uid}/devices/{deviceId}` (`notifications/PersonalPushRegistration.kt`; Android in Kotlin, iOS im `AppDelegate`). Beim Abmelden wird das Gerät entfernt.
- Cloud Functions senden Team-Pushs gezielt an registrierte Geräte aktiver Teammitglieder; der Favoriten-Collector stellt an registrierte Geräte des Kontos zu. Die reguläre Abmeldung widerruft das Gerät serverseitig, bevor Firebase Auth abgemeldet wird.
- Ein neues Kalender-Event (`clubs/{clubId}/team_events/{eventId}`) triggert Push; der Push öffnet das Event im Kalender-Tab.

## Externe Integrationen
- EA Pro Clubs Daten kommen direkt vom EA-API über Ktor (`clubsrating`) mit Browser-ähnlichen Headers.
- 403 von EA ist erwartbar; Code enthält dafür Fallback-Verhalten (teilweise leere Listen statt Hard-Fail).
- Firebase Functions sind ein separates Node-22-Paket unter `functions/`.

## Arbeitsabläufe, die hier wirklich genutzt werden
- Android Debug-Build: `./gradlew :androidApp:assembleDebug`
- Checks/Lint: `./gradlew :shared:check :androidApp:check`
- Functions lokal prüfen: `cd functions && npm run lint`
- Functions deployen: `cd functions && npm run deploy`
- Migrations-Skripte (Root-Node-Projekt): `npm run check`, `npm run migrate`, `npm run cleanup`

## Branches und Releases
- Neue Features: Branch `feature/<name>` von `develop`, PR nach `develop`.
- Bugfixes: Branch `bugfix/<name>` von `develop`, PR nach `develop`.
- Release: Branch `release/x.x.x` (z. B. `release/2.9.6`) von `develop`, darin `ANDROID_VERSION_NAME` auf `x.x.x` setzen und `ANDROID_VERSION_CODE` in `version.properties` erhöhen, dann PR nach `main`. Der Merge baut die signierte App und legt Tag `v<version>` samt GitHub Release an (`.github/workflows/release.yml`).
- Signierte Testbuilds ohne Veröffentlichung entstehen bei jedem Push auf `release/**` (`.github/workflows/release-build.yml`).
- Korrekturen während eines Releases: `bugfix/<name>` per PR in den Release-Branch; danach den Release-Branch per PR zurück nach `develop`.
- `main` nimmt nur PRs von `release/x.x.x`; die Prüfungen stehen in `.github/workflows/ci.yml`.

## Projektkonventionen und Stolperfallen
- Neue Navigationsroute immer an **zwei Stellen** ergänzen: sealed Route und Serializer-Registration in `clubsrating`.
- Neue ViewModels/UseCases/Repos immer im Koin-Modul registrieren, sonst Laufzeitfehler bei `rememberKoinGet()`.
- Host-Rechte: Die App nutzt die Rolle aus der Session für die UI; durchgesetzt werden sie serverseitig über die Rules und die Callable Functions.
- `PlayerDirectory` ist nur noch der Kader-/Host-Speicher der aktiven Mannschaft (keine Passwörter mehr).
- Der Demo-Modus (`DemoTeam`, nur Debug-Builds) startet ohne Konto über den Willkommens-Screen; Demo-Repositories greifen nie auf Firebase zu.

## Migration-Kontext (Otis)
- Legacy-Migration von globalen Collections zu `clubs/otis_pro_clubs/*` ist dokumentiert in `MIGRATION_QUICKSTART.md` und `MIGRATION_GUIDE.md`.
- Beim Arbeiten an Poll/POTD/Rules immer prüfen, ob Legacy-Pfade noch bewusst unterstützt werden sollen oder bereits bereinigt sind.

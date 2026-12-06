# AGENTS.md

## Projekt-Schnellbild
- Kotlin Multiplatform + Compose Multiplatform; Kernlogik liegt fast komplett in `shared/src/commonMain/kotlin`.
- Gradle-Module: `:shared` (KMP library) und `:androidApp` (Android app).
- In `:shared` werden Poll/POTD und ClubStats schrittweise feature-first unter `feature/<name>/{data,domain,presentation}` organisiert. Neue Änderungen an diesen Bereichen gehören in `feature/poll` bzw. `feature/clubstats`; andere Bereiche werden noch aus den bisherigen globalen Paketen migriert.
- Code, der von mehreren Features benötigt wird, gehört nach `core`; die Paketmigration erzeugt keine neuen Gradle-Module.
- Repository-Verträge und fachliche Regeln gehören in `domain`; Firebase-/Firestore- und andere externe Implementierungen gehören in `data`. Konkrete Implementierungen werden nach ihrer Technologie benannt (z. B. `FirestorePollRepository`), nicht mit `Domain` präfixiert. `presentation` und UI dürfen keine Typen aus `data` importieren, sondern verwenden Domain-Verträge und UseCases.
- Plattform-Entrypoints liegen in:
  - Android: `androidApp/src/main/kotlin/com/safakcelik/ctrapp/MainActivity.kt`
  - iOS: `shared/src/iosMain/kotlin/com/example/ofcapp/MainViewController.kt` + Swift Host-App in `iosApp/iosApp/*`.
- DI läuft über Koin (`shared/src/commonMain/kotlin/com/example/ofcapp/di/KoinModules.kt`), Start pro Plattform genau einmal (`ClubsTeamRatingApplication.kt`, `MainViewController.kt`).

## Domänen- und Datenfluss (wichtig vor Änderungen)
- Club-Kontext ist global über `ActiveClub`/`ClubCatalog` (`config/ClubConfig.kt`); viele Repositories lesen Firestore-Pfade dynamisch via `ActiveClub.current.firestoreId`.
- Login ist anonymes Firebase Auth + Session-Dokument in `app_sessions/{uid}` (`auth/LoginRepository.kt`); dort hängen `playerName`, `clubId`, `isHost`, FCM-Token.
- Poll/POTD/Availability sind club-namespaced unter `clubs/{clubId}/...` (Poll/POTD: `feature/poll/domain/usecase/poll/PollUseCases.kt` und `feature/poll/domain/usecase/potd/PotdUseCases.kt`).
- Firestore Rules erzwingen dieses Modell stark (`firestore.rules`), inkl. `app_sessions` als Quelle für Club-Mitgliedschaft und Host-Rechte.
- App-Disable/Club-Blocking kommt aus Firebase Remote Config (`config/AppConfigService.kt`, Keys `is_app_active`, `blocked_clubs_json`).

## Push-Architektur
- Client schreibt Token in `app_sessions` via `PushNotificationsBridge` (Android/iOS actuals).
- Cloud Functions (`functions/index.js`) reagieren auf `app_sessions/{uid}` und pflegen Topic-Subscriptions `team_<clubId>`.
- Availability-Start (`clubs/{clubId}/sessions/current_availability`) triggert Push; Android öffnet per Intent-Extra direkt den Availability-Tab (`androidApp/src/main/kotlin/com/safakcelik/ctrapp/notifications/NotificationNavigation.kt`).

## Externe Integrationen
- EA Pro Clubs Daten kommen direkt vom EA-API über Ktor (`shared/src/commonMain/kotlin/com/example/ofcapp/feature/clubstats/data/repository/EaClubStatsRepository.kt`) mit Browser-ähnlichen Headers.
- 403 von EA ist erwartbar; Code enthält dafür Fallback-Verhalten (teilweise leere Listen statt Hard-Fail).
- Firebase Functions sind separates Node-20-Paket unter `functions/`.

## Arbeitsabläufe, die hier wirklich genutzt werden
- Android Debug-Build: `./gradlew :androidApp:assembleDebug`
- Checks/Lint: `./gradlew :shared:check :androidApp:check`
- Functions lokal prüfen: `cd functions && npm run lint`
- Functions deployen: `cd functions && npm run deploy`
- Migrations-Skripte (Root-Node-Projekt): `npm run check`, `npm run migrate`, `npm run cleanup`

## Projektkonventionen und Stolperfallen
- Neue Navigationsroute immer an **zwei Stellen** ergänzen: sealed Route in `application/AppNavigation.kt` + `appNav3Config` Serializer-Registration.
- Neue ViewModels/UseCases/Repos immer im Koin-Modul registrieren, sonst Laufzeitfehler bei `rememberKoinGet()`.
- Host-Rechte sind absichtlich doppelt abgesichert (SessionStore + Firestore `app_sessions` Fallback in Repositories).
- Spieler/Passwörter leben bewusst in `auth/PlayerDirectory.kt`; zusätzliche Dev-Snapshots werden per `scripts/generate-dev-passwords.mjs` und `scripts/generate-club-rosters.mjs` erzeugt.
- Root-`package.json` enthält derzeit `dev:players` mit Verweis auf eine nicht vorhandene Datei (`scripts/fetch-club-player-lists.mjs`) – vor Nutzung erst prüfen/anpassen.

## Migration-Kontext (Otis)
- Legacy-Migration von globalen Collections zu `clubs/otis_pro_clubs/*` ist dokumentiert in `MIGRATION_QUICKSTART.md` und `MIGRATION_GUIDE.md`.
- Beim Arbeiten an Poll/POTD/Rules immer prüfen, ob Legacy-Pfade noch bewusst unterstützt werden sollen oder bereits bereinigt sind.

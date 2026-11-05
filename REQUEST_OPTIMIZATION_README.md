# Request-Optimierung

Dieses Dokument ist ein Umsetzungsplan, um unnötige EA-, Firestore-, Firebase- und
Cloud-Function-Aufrufe der App zu reduzieren. Es beschreibt geplante Arbeit, keine
bereits umgesetzten Änderungen.

## Ziele und Grenzen

- Wiederholte Datenabrufe vermeiden, ohne die sichtbaren Funktionen unbeabsichtigt zu entfernen.
- Aktuelle Daten bei Bedarf weiterhin explizit aktualisieren können.
- Vorhandene Fehler sichtbar halten; insbesondere EA-HTTP-403 nicht automatisch wiederholen.
- Firestore-Regeln und die doppelte Host-Prüfung nicht abschwächen.
- Vor und nach Änderungen tatsächliche Aufrufzahlen messen. Eine Reduktion der Requests
  garantiert nicht, dass EA-Zugriffsschutz keine 403 mehr liefert.

## Befund: wichtigste Aufrufstellen

| Bereich | Aktuelles Verhalten | Relevante Stellen |
|---|---|---|
| EA-Suche | Zwei Such-Endpunkte werden für drei Plattformen aufgerufen: sechs Requests je ausgeführter Suche. Die UI wartet bereits 400 ms und verlangt mindestens drei Zeichen. | `ClubStatsRepository.kt`, `ClubSearchViewModel.kt`, `ClubSearchScreen.kt` |
| Suchkarten-Zusammenfassungen | Beim Anzeigen einer Clubkarte wird eine Zusammenfassung geladen: `overallStats`, zwei Liga-Endpunkte und Matchdaten für vier Matchtypen. Das sind bis zu sieben Requests je Club ohne Cache. Die Karten werden in einer Lazy-Grid angezeigt; nicht alle Suchtreffer müssen sofort geladen werden. | `ClubStatsRepository.kt`, `ClubSearchScreen.kt`, `ClubSearchViewModel.kt` |
| Clubstatistik | `loadStats` ruft `overallStats`, Spielerwerte, Matchdaten für den ausgewählten Typ und zwei Liga-Endpunkte ab: fünf Requests. Filterwechsel laden Matchdaten erneut. | `ClubStatsRepository.kt`, `ClubStatsViewModel.kt`, `ClubDetailsViewModel.kt` |
| Persönliche Matchcharts | Für bis zu zehn Spielerauftritte werden vier Matchtypen abgefragt. Das kann dieselben Matchdaten erneut laden, die bereits auf der Clubseite vorliegen. | `EaPlayerMatchHistoryRepository.kt`, `LoadHomeDashboardUseCase.kt`, `ClubStatsViewModel.kt`, `ClubDetailsViewModel.kt` |
| Startseite | Jeder Home-Ladevorgang startet parallel Rating-Historie, EA-Spielerwerte, Session-Wiederherstellung und persönliche Match-Historie. `isRefresh` steuert derzeit nicht, ob die Daten erneut geladen werden. | `LoadHomeDashboardUseCase.kt`, `HomeScreenViewModel.kt` |
| Kaderliste | Beim Wechsel zu einem Club wird ein lokaler Cache angezeigt, danach wird trotzdem immer `members/stats` geladen. Ein expliziter Refresh der Host-Passwortübersicht lädt dieselbe Quelle ebenfalls. | `LoginViewModel.kt`, `PlayerRosterCache.kt`, `HostPasswordOverviewViewModel.kt` |
| Poll-Historie | Poll-Zusammenfassung und Spieler-Ratingverlauf laden alle Runden und anschließend die Rating-Subcollections. Der Umfang wächst mit der Historie. | `DomainPollRepository.kt` |
| POTD-Zähler | Für die Anzahl gewonnener POTD-Titel wird die gesamte `potd_winners`-Collection geladen und lokal gezählt. | `DomainPotdRepository.kt` |
| Teamkalender | Der Listener liest die Event-Collection; alte Events werden beim Verarbeiten eines Snapshots gesucht und vom Host einzeln gelöscht. Dafür wird bei Bedarf auch die Session wiederhergestellt. | `DomainTeamCalendarRepository.kt`, `TeamCalendarScreenViewModel.kt` |
| Session und Push | Jede Session-Wiederherstellung liest `app_sessions` und ruft die Push-Synchronisierung auf. Android liest dabei den Token und die Session erneut und schreibt Token-Metadaten; iOS löst ebenfalls eine Token-Synchronisierung aus. | `LoginRepository.kt`, `PushNotificationsBridge.android.kt`, `PushNotificationsBridge.ios.kt`, `iosApp/iosApp/AppDelegate.swift` |
| Remote Config | Der App-Status wird alle zehn Minuten geprüft; Remote Config hat normalerweise ein Mindestintervall von 30 Minuten. Beim Laden der dynamischen Konfiguration wird `forceRefresh = true` verwendet und das Mindestintervall auf null gesetzt. | `AppConfigViewModel.kt`, `AppConfigService.kt`, `LoginViewModel.kt` |

Explizite Einzelaktionen wie Teamregistrierung oder das Absenden von Feedback haben keine
erkennbare automatische Wiederholung und sind zunächst keine Optimierungspriorität.

## Umsetzungsplan

### 1. Ausgangswerte und Schutz gegen Regressionen

- Pro EA-Route und wichtiger Firebase-Funktion Aufrufe, Dauer, HTTP-Status bzw. Fehlerart
  und Cache-Treffer zählen.
- Nur technische Metadaten erfassen: keine Spieler-, Club-, Session- oder Tokenwerte in
  Logs aufnehmen.
- Die Abläufe App-Start, Home-Refresh, Clubstatistik, Filterwechsel, Clubsuche,
  Suchkarten-Anzeige und Öffnen eines Spielercharts getrennt messen.
- Für HTTP-Aufrufe `MockEngine`-Tests ergänzen, die Zahl und Parameter der Requests
  festhalten. Für Firestore nach Möglichkeit vorhandene Emulator-/Repository-Testmuster
  nutzen.

**Abnahmekriterium:** Es gibt reproduzierbare Vorher-Werte pro Ablauf, und Tests erkennen
unerwartete zusätzliche EA-Requests.

### 2. EA-Aufrufe gemeinsam zwischenspeichern

- Eine gemeinsam genutzte Cache-/Request-Deduplizierung für `EaClubStatsRepository`
  einführen. Cache-Schlüssel müssen mindestens Plattform, Club-ID, Endpunkt, Matchtyp
  und weitere Request-Parameter enthalten.
- Gleichzeitige identische Requests zusammenfassen (Single-Flight), damit mehrere
  Screens oder ViewModels nicht denselben EA-Abruf parallel starten.
- Ablaufzeiten nach Datentyp festlegen: Kader ändern sich selten, Matchdaten häufiger.
  Konkrete Zeiten als Produktentscheidung anhand der gewünschten Aktualität festlegen.
- Bei manuellem Pull-to-Refresh den Cache gezielt umgehen oder aktualisieren. Bei einem
  temporären Fehler die zuletzt geladenen Daten weiter anzeigen, sofern vorhanden.
- 403 nicht erneut versuchen. Für transiente Netzwerkfehler oder 5xx höchstens eine
  begrenzte Retry-Strategie mit Verzögerung erwägen; 403 und andere Zugriffsfehler
  bleiben davon ausgenommen.

**Abnahmekriterium:** Ein frischer Cache-Treffer verursacht keinen EA-Aufruf; parallele
gleiche Anfragen führen zu höchstens einem Request; bewusstes Refresh aktualisiert die
Daten; 403 löst keine Retry-Schleife aus.

### 3. EA-Ladevorgänge konsolidieren und unnötige Aufrufe vermeiden

- Home-, Clubstatistik-, Suchkarten- und Chart-Daten über denselben Cache teilen.
  Insbesondere die vier Matchtyp-Abfragen der persönlichen Charts sollen bereits
  geladene Matchdaten wiederverwenden.
- Bei `ClubStatsViewModel` einen Filterwechsel auf denselben Matchtyp als No-op behandeln,
  laufende überholte Requests abbrechen und schnelle Mehrfachwechsel deduplizieren.
- Beim Clubwechsel in `LoginViewModel` den Kader-Cache nicht nur anzeigen, sondern bei
  ausreichend frischen Daten auch den erneuten EA-Aufruf überspringen. Ein expliziter
  Aktualisieren-/Retry-Aktionsweg bleibt erhalten.
- Suchanfragen anhand normalisierter Eingabe deduplizieren und abgebrochene Eingaben
  nicht nachträglich in den State übernehmen. Die bestehende 400-ms-Verzögerung und
  Mindestlänge beibehalten, bis Messwerte eine Änderung rechtfertigen.
- Club-Summaries nur für tatsächlich sichtbare Karten abrufen und Ergebnisse je Club
  wiederverwenden. Der Aufruf wird bereits durch Lazy-Grid-Karten ausgelöst; das soll
  nicht durch einen vorzeitigen Bulk-Abruf aller Treffer ersetzt werden.
- Produktentscheidung festhalten: Die Aktivitätsanzeige benötigt derzeit Matchdaten aus
  allen vier Matchtypen. Soll sie ohne diese Vollständigkeit günstiger werden, müsste
  sie optional später geladen oder aus der Karte entfernt werden. Bis dahin ist Cache
  die verlustfreie Optimierung.
- Den unnötigen Doppelabruf beim Home-Refresh vermeiden: `isRefresh` unterscheidet in
  `LoadHomeDashboardUseCase` derzeit nur die Fehlerdarstellung, nicht die geladenen
  Daten. Refresh soll gezielt Cache umgehen; normale erneute Screen-Aufrufe sollen
  frische Cache-Daten verwenden.

**Abnahmekriterium:** Wiederholtes Öffnen und Refreshen desselben Clubs laden keine
identischen Daten mehrfach innerhalb der festgelegten Cache-Zeit; Filterwechsel und
Suchabbruch erzeugen keine überholten UI-Ergebnisse.

### 4. Historische Firestore-Lesezugriffe reduzieren

- `loadCurrentPollSummary` prüfen und, wo die bestehende Ergebnislogik identisch bleibt,
  die bereits gespeicherten `poll_summaries` statt aller Rating-Dokumente verwenden.
  Vorhandene Polls ohne Summary benötigen eine geplante Backfill-/Fallback-Strategie.
- Für `loadPlayerRatings` ein gezieltes, begrenztes Datenmodell untersuchen. Die aktuelle
  Struktur speichert Ratings in Dokumenten pro Abstimmung; der Client liest alle Runden
  und Ratings, um anschließend einen Spieler herauszufiltern. Eine per Spieler
  abfragbare Historie könnte nur benötigte Daten laden.
- Bei einer Materialisierung der Spielerhistorie Schreibpfade, Lösch-/Resetpfade,
  Firestore Rules, bestehende Daten und Outlier-Berechnung gemeinsam planen. Erst
  migrieren, wenn alte und neue Resultate mit Tests verglichen wurden.
- POTD-Titel nicht mehr über vollständiges Laden aller Gewinner zählen. Eine gezielte
  Abfrage nach Spielername mit passendem Index prüfen; falls nötig, einen sicheren
  Zähler materialisieren.

**Abnahmekriterium:** Home-/Summary-Aufrufe lesen nicht mehr alle Rating-Subcollections;
Spielerhistorien liefern dieselben fachlichen Ergebnisse; POTD-Zählung lädt nicht die
gesamte Gewinner-Collection.

### 5. Kalender und Realtime-Listener begrenzen

- Den Kalender-Listener auf relevante zukünftige Events begrenzen. Dafür ist gegebenenfalls
  ein gut abfragbares Datumsfeld samt Migration und Firestore-Index nötig.
- Alte Events nicht innerhalb jeder Snapshot-Verarbeitung bereinigen. Bereinigung als
  dedizierte, kontrollierte Wartungsaktion oder serverseitigen Prozess planen.
- Wenn mehrere alte Dokumente gelöscht werden, Batching für weniger Round-Trips prüfen.
  Wichtig: Batch-Löschungen senken nicht automatisch die pro Dokument anfallenden
  Firestore-Schreibkosten.
- Poll-, POTD-, Kalender- und Lineup-Listener auf doppelte Sammler und tatsächliche
  Screen-Lebensdauer prüfen. Realtime-Listener nur so lange halten, wie die Funktion
  sichtbar bzw. fachlich erforderlich ist; nicht benötigte Listener beim Verlassen
  abbrechen.
- Poll-/POTD-Vote-Status nicht bei jeder beliebigen Session-Snapshot-Änderung erneut
  abfragen. Status an Poll-/POTD-ID und Aktivitätswechsel koppeln und manuelles
  Aktualisieren weiterhin ermöglichen.

**Abnahmekriterium:** Kalender-Snapshots lesen nur den benötigten Zeitraum; Snapshot-
Verarbeitung startet keine wiederholte Bereinigung; beim Wechsel zwischen Screens
bleiben keine unbeabsichtigten Listener aktiv.

### 6. Session, Push-Token und Remote Config bündeln

- Session-Wiederherstellungen innerhalb derselben angemeldeten App-Sitzung bündeln.
  Nach Login, Logout oder Clubwechsel gezielt invalidieren. Autoritative Host-Prüfung
  und Firestore-Regeln bleiben bestehen.
- Push-Synchronisierung idempotent machen: Token nur bei Tokenänderung oder fehlendem
  Sessionwert schreiben; `onNewToken` bleibt der Änderungsweg. Android- und iOS-Pfade
  gemeinsam anpassen.
- App-Status und dynamische Remote-Config-Werte über einen abgestimmten Fetch laden und
  aus demselben aktivierten Config-Stand auslesen.
- `forceRefresh = true` nicht routinemäßig bei jedem Login-ViewModel-Start verwenden.
  Normales SDK-Mindestintervall nutzen; erzwungenen Abruf für ausdrücklich gewünschtes
  Aktualisieren reservieren.
- Den zehnminütigen Status-Check gegen das 30-minütige Mindestintervall prüfen. Falls
  kein schnelleres Sperrverhalten benötigt wird, Polling reduzieren; falls es benötigt
  wird, SDK-Throttling und tatsächliche Fetches messen.

**Abnahmekriterium:** Ein wiederholtes `restoreSession()` ohne Tokenänderung verursacht
keinen unnötigen Push-Token-Schreibvorgang; Login lädt Remote Config nicht wiederholt
ungeachtet des SDK-Mindestintervalls.

## Empfohlene Reihenfolge

1. Baseline und Request-Count-Tests erstellen.
2. EA-Cache, Request-Deduplizierung und 403-Verhalten implementieren.
3. Home, Clubstatistik, Clubsuche und Kaderabruf an den gemeinsamen Cache anbinden.
4. Poll-/Spielerhistorie und POTD-Zählung mit Ergebnisvergleich optimieren.
5. Kalenderabfrage und Listener-Lebenszyklen überarbeiten.
6. Session-/Push-Synchronisierung und Remote-Config-Fetch zusammenführen.
7. Messwerte vergleichen und nur Optimierungen behalten, die Verhalten und angezeigte
   Daten korrekt erhalten.

## Relevante Dateien

- EA: `shared/src/commonMain/kotlin/com/example/ofcapp/data/repository/clubstats/ClubStatsRepository.kt`
- EA-Spielerhistorie: `shared/src/commonMain/kotlin/com/example/ofcapp/data/repository/clubstats/EaPlayerMatchHistoryRepository.kt`
- Home-Ladevorgang: `shared/src/commonMain/kotlin/com/example/ofcapp/domain/usecase/home/LoadHomeDashboardUseCase.kt`
- Clubsuche: `shared/src/commonMain/kotlin/com/example/ofcapp/presentation/clubstats/search/ClubSearchViewModel.kt`
- Poll-Historie: `shared/src/commonMain/kotlin/com/example/ofcapp/data/repository/poll/DomainPollRepository.kt`
- POTD: `shared/src/commonMain/kotlin/com/example/ofcapp/data/repository/potd/DomainPotdRepository.kt`
- Teamkalender: `shared/src/commonMain/kotlin/com/example/ofcapp/data/repository/teamcalendar/DomainTeamCalendarRepository.kt`
- Session/Push: `shared/src/commonMain/kotlin/com/example/ofcapp/auth/LoginRepository.kt`
- Remote Config: `shared/src/commonMain/kotlin/com/example/ofcapp/config/AppConfigService.kt`

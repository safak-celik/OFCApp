This is a Kotlin Multiplatform project targeting Android and iOS.

Die Voraussetzungen, offenen Blocker und Checklisten für die Veröffentlichung
im Google Play Store und Apple App Store stehen in [RELEASE_README.md](./RELEASE_README.md).

* [/shared](./shared/src) contains code shared across the Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.

* [/androidApp](./androidApp) contains the Android application entry point and Android app configuration.
* [/iosApp](./iosApp/iosApp) contains the iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

### Build and Run Android Application

To build and run the development version of the Android app, use the run configuration from the run widget
in your IDE’s toolbar or build it directly from the terminal:
- on macOS/Linux
  ```shell
  ./gradlew :androidApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :androidApp:assembleDebug
  ```

### Build and Run iOS Application

To build and run the development version of the iOS app, use the run configuration from the run widget
in your IDE’s toolbar or open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### UI and themes

The shared design system lives in `utils/AppTheme.kt`: typography, shapes and all Material 3 color
roles are resolved for Green, Blue, Orange, Cyber and Stealth in light/dark mode. System mode still
follows the device setting. Use `MaterialTheme.colorScheme` and its matching `on...` roles for text
and icons instead of hardcoded white/black or cached palette values.

Use `AppCard` for content surfaces, `PlayerSelectionCard` for player selection and `AppStateHeader`
for welcome/empty/status content. Shared buttons, rating controls and pager indicators animate their
interaction states; `appScreenTransition` supplies short navigation transitions. These use Compose's
animation APIs and respect the platform-provided animation duration scale.

Pull down in ClubStats to reload club/player statistics and recent results for the selected match type.
Both own-club and searched-team statistics share a compact header with the club name,
division crests, matches/wins/win-rate metrics and a small win/draw/loss ring beside its legend.
Win rate uses the API's total match count; clubs without played matches show a dash instead of a percentage.
The header shows the current division crest prominently, with a smaller best-division crest
and trophy when they differ; matching divisions use a single crest with a trophy. If only one
rank is available, its crest sits at the top right beside the club name. Full league
names are available through a tooltip (long press/hover) and accessibility. Statistics loads and
pull-to-refresh query `currentSeasonLeaderboard/search` for `currentDivision` and
`allTimeLeaderboard/search` for the historical `bestDivision`, using the selected club's name
and platform and matching its exact club ID in each response. Neither endpoint substitutes
for the other: all-time `currentDivision` and seasonal `bestDivision` may differ from the
respective values shown on EA's club page.
EA's IDs map `1` to Elite and `2..6` to Divisions `1..5`. If EA blocks the request, the club cannot be
found by name, or the current value is missing/unknown, EA's neutral placeholder is shown unless
the historical crest is available. A missing best value simply omits the smaller crest.
The tooltip explains either unavailable rank;
other statistics remain usable. The six crests and placeholder are bundled for offline
rendering and previews, without a separate image-loading dependency.
Their source is EA's [Clubs website](https://www.ea.com/games/ea-sports-fc/clubs/overview):
`https://media.contentapi.ea.com/content/dam/eacom/fc/pro-clubs/divisioncrest{1..6}.png`.
The placeholder comes from the same directory as `default-division.png`.
The original artwork belongs to Electronic Arts and is not recolored by the app's themes.
Match types and top-performer metrics use always-visible, themed filter chips that wrap on narrow screens.
Existing data stays visible during refresh; failed requests are reported in a snackbar.
Initial statistics/search loads use subtly pulsing skeleton cards. Empty searches and request failures
show themed status cards with explanatory text and a direct search/retry action.
Recent results include the opposing club and the match date/time in the device's local time zone.
Missing names or timestamps are explicitly marked as unavailable; scores remain visible.
Tapping a result still opens the opposing club; a separate "Match statistics" action opens
the players and, when both teams have comparable data, shots and completed passes from the
already-loaded EA match response. Individual player rows expand to show available match
metrics. EA fields that are absent are not displayed as zero; matches without these details
show an unavailable action instead of an empty statistics view.

Home and the bottom of player Summary details show the last ten archived personal appearances
across league, playoffs and friendlies, rather than the team's latest games. Goals, assists and pass-rate filters
reuse `PollAverageLineChart` without reloading data. Count charts range from -0.1 to the observed
maximum + 0.1, including -0.1..0.1 for all-zero data. Neither padded bound has a label or grid
line; pass rate stays at 0-100%. Numeric tick positions keep the
zero label and integer grid lines aligned with the data. X-axis labels are hidden and each
statistics chart emphasizes its zero line with a 3 dp stroke (other grid lines remain 1 dp).
The area fill stops at zero, leaving the space below the zero line untinted. Each
available value has a 12 dp marker with a contrasting halo. Missing values are omitted and
the remaining points connected. The graph requires at least two available values for the selected
metric. With zero or one value, an info card with an icon, heading and message says the player
did not participate in the last five matches instead. The heading, metric filters and any load errors remain visible, so another
metric can still be selected.

Pull down on Home to reload player totals, rating history, personal match history and session/host
information. Existing data and the selected match-stat filter stay visible during refresh; repeated
pulls do not start overlapping Home loads. Failed requests retain their previous data and report
errors. Poll vote/host status is refreshed too; voting sessions and calendar events continue updating
through their existing realtime subscriptions. Refresh reads the latest available match archive;
it does not trigger an extra scheduled import.

### Personal match archive

Cloud Functions use the Node.js 22 runtime.
`importPlayerMatchHistory` is one global hourly Cloud Function. It reads registered clubs from
the default `clubs_catalog_json` Remote Config value, skips `blocked_clubs_json` clubs and queries
EA league, playoff and friendly history with at most four requests in flight and a ten-second
timeout per request. For 200 clubs this is 600 EA requests per run, not 200 scheduled Functions.
Automatic scheduler retries are disabled; failed requests are logged and reported as failures,
while other clubs continue. The next hourly run tries again. No import is performed by clients.

Only players present in EA's match roster get documents in
`clubs/{clubId}/player_match_stats/{appearanceHash}`. EA player IDs and match IDs form stable
document IDs. `playedAt` is epoch milliseconds; missing metrics are omitted, zeros are retained,
and merge writes never replace known metrics with missing values. Transactional fingerprint
markers under `match_imports` avoid rewriting unchanged matches. A response fingerprint per
club/match type skips per-match reads when an entire EA response is unchanged (600 fingerprint
reads per hourly run for 200 clubs, rather than reading every archived match again).
History is not deleted when
a player misses games or EA returns an error. Club members can read appearances; only the backend
can write them or access import markers.

Clients query `playerNameKey` (trimmed, lowercase EA name), order by `playedAt` descending and
limit to ten appearances. This matches the app's current name-based login; name changes do not
automatically link old names, even though the archive retains EA player IDs. Demo sessions remain
local and never query Firestore. While a player's archive is empty or unavailable (for example
before deployment/the first import), clients temporarily request up to ten EA matches per match
type and select the ten latest unique games that player participated in. Other recent-results
callers retain their default limit of five. Each chart shows up to ten available metric values,
with shorter histories left as-is and missing metrics omitted. Archive errors remain in the result,
alongside any EA errors. This fallback can only show appearances still exposed by the existing
EA requests; it does not persist data or replace a non-empty archive. If neither source has values,
the chart displays the insufficient-data message instead.

Deploy rules and the composite index before updated clients:
`firebase deploy --only firestore:rules,firestore:indexes`, then, once the index is ready,
`firebase deploy --only functions:importPlayerMatchHistory`.
Deployment is not part of a local build. The first successful scheduled run imports only history
still exposed by EA; older unavailable matches cannot be recovered. An hourly import cannot
guarantee complete capture if EA's history window rolls over sooner. Verify the first production
run in Cloud Logging: EA may reject datacenter requests with HTTP 403, which is not bypassed.
Runtime, Firestore, Eventarc and network usage can incur charges independently of invocation counts.
Check the importer locally with `cd functions && npm run lint && npm test`.

The search icon in ClubStats opens a cross-platform team search (at least three characters,
400 ms debounce). Selecting a team opens its public EA statistics, including history, recent matches,
match-type filters, top performers and pull-to-refresh. A host can publish the saved lineup from
their own ClubStats screen; signed-in users of other teams then see that live lineup on the
searched team's details page. The lineup is private by default, and switching publication off
immediately hides it from other teams. Internal player ratings remain private.
Returning to search preserves the query, results and scroll position. Browsing uses explicit club ID
and platform parameters; it never changes the active club, session or club catalog. EA request failures
are distinguished from empty results; unavailable match/player sections are reported explicitly.
Below the search field, short/empty queries show up to ten favorite teams above the ten most
recently viewed teams. A heart beside search results and saved teams adds or removes a favorite;
already-favorited teams are not repeated in the recent section. Favorites and history are stored
separately on the device, survive app restarts and deduplicate by platform and club ID.
"Clear history" removes only recently viewed teams, never favorites. Opening a team never
changes the active club.

Poll participant selection rechecks host permission on entry and whenever the login session or host
directory changes. Pending checks disable selection; failed checks show a retry action
instead of silently treating the user as a non-host. The same editability state controls individual
players, All/None and the start button. Active rounds cannot be edited, and the repository still
checks host permission before starting a poll.
For player ratings and Player of the Day, hosts choose between a five-minute deadline
(selected by default) and ending when everyone has voted. Timed rounds also end early
when everyone votes. Timed rounds store their deadline
in the club session; untimed rounds use `endTime = 0`. Firestore rules reject votes after the
deadline, and `endExpiredVotingSessions` closes timed rounds on the next minute tick even when
no app is open. The vote triggers also end rounds early when every selected participant has
voted; the POTD session-end trigger persists the winner. Deploy the Firestore rules and
collection-group index before the Cloud Functions and updated clients; timed rounds require
all three backend changes to be active.

### Saved team lineups

The own-team lineup editor can save named variants including player assignments.
Its compact toolbar opens the lineup selector. In the editor, the forward-count
filter and a horizontally scrollable row of matching formations sit directly above
the field, without a dialog. Wingers count as forwards. Selecting a formation only
changes the draft. Save opens a choice between updating
the current lineup/variant and saving a new named variant, with the effect explained
before choosing. Rename, delete and public visibility are under More options.
All club members can view variants without changing the active lineup. Only hosts
can create, update, rename, delete, or explicitly activate them. The current lineup
stays at `clubs/{clubId}/lineup/current`; variants live separately at
`clubs/{clubId}/lineup_presets/{presetId}`. Public sharing exposes only the active
lineup, never the preset collection. Activating a variant copies its content into
the current lineup; subsequently editing or deleting the variant does not change it.

Preset updates/deletions and active-lineup saves use Firestore transactions to reject
stale revisions. On a conflict, keep the draft, leave the editor and reopen the latest
version (or save the draft as a new variant). Unknown/removed roster players are
reported and left unassigned when activating. Team/session changes clear drafts and
cancel pending operations. The demo team stores variants only in memory.

Deploy `firestore.rules` **before** distributing updated clients:
`firebase deploy --only firestore:rules --project <your-project>`. No data migration
or new index is required; the existing active lineup is preserved.

Run the rules checks against a local demo emulator, not production:
`firebase emulators:exec --only firestore --project demo-ofc-lineup 'npm run test:lineup-rules'`.
The rule test refuses non-local emulator hosts and non-demo project IDs.

### Compose previews

Screen and component previews live beside their composables in `commonMain`. Open the Kotlin file in
Android Studio and switch to **Split** or **Design**. `@ScreenPreviews` supplies phone-sized light/dark
variants; `@ComponentPreviews` supplies light/dark component variants. Populated demo states are
included alongside relevant loading, empty and error states.

All previews use `AppPreview` from `utils/preview/AppPreview.kt`, which applies the real app theme.
Its `colorMode` parameter accepts Green, Blue, Orange, Cyber and Stealth; `darkTheme` can also be set
explicitly. Demo data is fictional and deterministic. Stateful screens expose separate `*ScreenContent`
composables: previews render those directly, without starting Koin, Firebase, network requests or
local persistence. `ThemePalettePreview` compares all five color modes together in the preview
panel. Keep analytics and data-loading effects in the runtime screen wrappers.

### Analytics

`analytics/AnalyticsSchema.kt` is the event/screen contract; new events implement
`AnalyticsEventName`. Parameter keys and bounded sources, invitation kinds and filter
categories are defined centrally. Existing event names remain unchanged.

- Screen views cover welcome/registration, actual club search, club details, participant
  selection, POTD voting, the poll waiting screen and What's New, alongside existing screens.
  **Attribution change:** older clients incorrectly reported club details as
  `search_team_screen`. Updated clients use `club_details_screen`; `search_team_screen`
  now means the actual search screen. Historical data is not rewritten.
- Registration tracks entry choices, submit, confirmed server success and support-mail
  invocation. Poll/POTD round-start success is distinct from the existing Home start CTA.
  POTD voting tracks submit and confirmed success. Waiting-screen finish/results actions
  are manual clicks only; automatic navigation or round completion does not generate them.
- Club search tracks executed requests after the 400 ms debounce (including explicit
  retries), not keystrokes or canceled debounce jobs. Selection sources distinguish
  `search`, `favorites` and `history`; favorite toggles carry the intended `enabled` value.
  History clear/toggle events describe user intent, not confirmed persistence.
- Voting invitations track shown/join/dismiss with `kind=poll|potd`, `source=navigation`.
  Home calendar invitations use `kind=calendar`, `source=home` and a pending `count`
  capped at 100. Impressions occur once per visibility episode, not on countdown,
  count updates or recomposition; leaving/re-entering a screen or hiding/showing an
  invitation starts a new episode. Existing dismissal animations are preserved.
- Calendar answered-event detail sheets and match-stat dialogs have open events.
  Match dialogs and meaningful filter changes distinguish `own_club` from `club_details`;
  filter values come from the existing fixed match-type/top-performer enums.
- Embedded lineups do not emit fake screen views. Editing/save clicks, confirmed saves,
  confirmed visibility changes and native share invocation are tracked. Share invocation
  does **not** mean successful delivery. Feedback tracks submit and confirmed success,
  never its content. What's New tracks its screen and final dismissal/completion.
  Summary-detail navigation relies on the existing destination screen view, not a
  redundant click event.

All dispatch passes through `AnalyticsManager`'s existing consent gate. Enabling consent
while a screen is mounted records that current screen once; it never replays previous
actions or banner impressions. Revocation blocks subsequent events immediately when the
app's consent state reaches the manager. SDK consent/automatic-collection configuration
is unchanged. Confirmed-success events are emitted at the local operation's successful
completion, not from observed Firestore changes, restored state or screen recomposition.

Payloads contain no player names, user-entered club names, passwords, roster, search
queries, feedback text, raw errors, document IDs or dynamic routes. UI previews use
content-only composables without analytics. Regression tests cover the consent gate,
screen re-entry/recomposition, banner episodes, schema/payload bounds, debounce and
confirmed registration/voting/feedback success versus failure/restoration.

### Datenschutzerklärung

Der deutschsprachige Entwurf liegt unter
`privacy-site/datenschutz/index.html`. Firebase Hosting ist in `firebase.json`
auf dieses Verzeichnis konfiguriert. Nach dem Hosting-Deployment ist die Seite
unter `https://ofcapp.web.app/datenschutz/` erreichbar. Hosting ist unabhängig
vom App-Release; die URL kann auch vor einer Store-Veröffentlichung bereitgestellt
und anschließend in Play Console und App Store Connect eingetragen werden.

Die App öffnet die Erklärung über einen Eintrag in den Einstellungen und über einen
Link im Analytics-Einwilligungsdialog. Die gemeinsame URL steht in
`presentation/privacy/PrivacyPolicyLink.kt`; die Einstellungsansicht liegt in
`presentation/settings/SettingsScreen.kt` und der Einwilligungsdialog in
`presentation/onboarding/googleanalytics/PrivacyConsentScreen.kt`, jeweils unter
`shared/src/commonMain/kotlin/com/example/ofcapp/`.
Linktexte sind in Deutsch, Englisch und Türkisch lokalisiert.

Die Seite ist noch ein Entwurf und darf mit den sichtbaren Platzhaltern nicht als
fertige Datenschutzerklärung veröffentlicht werden. Vor dem Deployment müssen
mindestens Verantwortlicher und Kontakt, konkrete Empfänger (einschließlich
SMTP-Anbieter), Rechtsgrundlagen, tatsächliche Analytics-Erhebung, Speicher- und
Löschfristen sowie die Plattformunterschiede bei Push-Tokens geprüft und ergänzt
werden. Auch Drittlandübermittlungen und der Umgang mit anonymen Firebase-Auth-
Kennungen sind zu klären. Der HTML-Entwurf enthält dazu Prüfhilfen. Eine rechtliche
Prüfung bleibt erforderlich.

Die Seite lässt sich lokal ansehen, ohne sie öffentlich bereitzustellen:

```shell
python3 -m http.server 8000 --directory privacy-site
```

Danach `http://localhost:8000/datenschutz/` im Browser öffnen. Zum Beenden im
Terminal, in dem der Server läuft, `Ctrl+C` drücken. Der Server ändert keine
Projektdateien und veröffentlicht nichts im Internet.

Wenn alle Platzhalter ersetzt und die Inhalte geprüft sind, Hosting deployen:

```shell
firebase deploy --only hosting --project ofcapp
```

Dafür ist eine lokale Firebase-CLI-Anmeldung mit Berechtigung für das Projekt
`ofcapp` nötig. Ein Hosting-Deploy veröffentlicht die Seite unabhängig davon, ob
eine neue App-Version bereits im Store ist. Für eine öffentliche Datenschutzerklärung
keinen kurzfristigen Test-Deploy mit ungeprüften Platzhaltern verwenden.

---

## 🔄 Firestore Daten-Migration (Otis Pro Clubs)

Für die Migration von Otis Pro Clubs Daten von den alten globalen Pfaden zu den neuen club-namespaced Pfaden:

1. **Quick Start**: Siehe `MIGRATION_QUICKSTART.md`
2. **Detaillierte Anleitung**: Siehe `MIGRATION_GUIDE.md`
3. **Checkliste**: Siehe `MIGRATION_CHECKLIST.md`

Die Migration ist **optional** — die App funktioniert bereits mit Legacy-Fallback. Aber für Cleanup & Performance empfohlen!

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…

# Screenshot-Test-Team

In Android- und iOS-Debug-Builds steht unter den vorhandenen Teams **Pro Clubs United** zur Verfügung. Die Anmeldung funktioniert auch offline mit dem PIN **123456** für alle sechs Spieler: Alex (Host), Sam, Jamie, Robin, Lucas und Kim.

Das Team enthält je Spieler 50 reproduzierbare Beispielbewertungen sowie lokale Beispiele für Umfragen, Spieler des Tages, Teamkalender, Clubstatistiken und Taktiktafel. Änderungen bleiben nur bis zum vollständigen App-Neustart erhalten. Das Test-Team ist in Release-Builds nicht auswählbar; seine Daten werden nicht in Firebase oder bei EA gespeichert.

Die App-Tour verwendet zwölf echte Android-Emulatoraufnahmen dieses Debug-Teams: Spielerbewertung, Summary, Kalender, Clubstatistiken, Aufstellung und Clubsuche jeweils im Light- und Dark-Mode. Die PNGs unter `shared/src/commonMain/composeResources/drawable/tour_*.png` enthalten einen einheitlichen Smartphone-Rahmen. Dateien ohne Suffix zeigen den Light-Mode, `_dark` den Dark-Mode. Die Auswahl folgt dem aufgelösten App-Design, einschließlich einer manuell gewählten hellen oder dunklen Darstellung.

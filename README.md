This is a Kotlin Multiplatform project targeting Android, iOS.

* [/composeApp](./composeApp/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./composeApp/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./composeApp/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./composeApp/src/jvmMain/kotlin)
    folder is the appropriate location.

* [/iosApp](./iosApp/iosApp) contains iOS applications. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

### Build and Run Android Application

To build and run the development version of the Android app, use the run configuration from the run widget
in your IDE’s toolbar or build it directly from the terminal:
- on macOS/Linux
  ```shell
  ./gradlew :composeApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :composeApp:assembleDebug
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

Theme contrast and compact-layout rendering coverage can be run with `./gradlew :composeApp:desktopTest`.
To export the ten light/dark theme renders, set `UI_SCREENSHOTS_DIR` to a directory outside the repository
and add `--rerun-tasks` when running the rendering test again.

The six App Tour images in `composeApp/src/commonMain/composeResources/drawable/tour_*.png`
are rendered from current Compose screens using sample data. To refresh them after UI changes,
run `UI_SCREENSHOTS_DIR=/tmp/ofcapp-tour ./gradlew :composeApp:desktopTest --tests '*AppTourScreenshotsTest' --rerun-tasks`
and copy the generated `tour_*.png` files into that drawable directory. The tour texts are
localized in `values`, `values-en` and `values-tr`; the sample screenshots use German UI text.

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

---

## 🔄 Firestore Daten-Migration (Otis Pro Clubs)

Für die Migration von Otis Pro Clubs Daten von den alten globalen Pfaden zu den neuen club-namespaced Pfaden:

1. **Quick Start**: Siehe `MIGRATION_QUICKSTART.md`
2. **Detaillierte Anleitung**: Siehe `MIGRATION_GUIDE.md`
3. **Checkliste**: Siehe `MIGRATION_CHECKLIST.md`

Die Migration ist **optional** — die App funktioniert bereits mit Legacy-Fallback. Aber für Cleanup & Performance empfohlen!

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
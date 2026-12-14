This is a Kotlin Multiplatform project targeting Android and iOS.

Die Voraussetzungen, offenen Blocker und Checklisten für die Veröffentlichung
im Google Play Store und Apple App Store stehen in [RELEASE_README.md](./RELEASE_README.md).
Der Plan zur Reduzierung unnötiger EA-, Firestore- und Firebase-Aufrufe steht in
[REQUEST_OPTIMIZATION_README.md](./REQUEST_OPTIMIZATION_README.md).

* [/shared](./shared/src) contains code shared across the Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.

* [/androidApp](./androidApp) contains the Android application entry point and Android app configuration.
* [/iosApp](./iosApp/iosApp) contains the iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

### Personal-account team registry foundation

The new registry is isolated from the active legacy login. `team_registry/{teamId}` contains the
team and its `members/{uid}` and `players/{playerId}` subcollections; `account_teams/{uid}/memberships`
is the account's membership index. Active members with verified personal accounts can read their
team records; clients cannot write team records, memberships, registration reservations or control
documents. Demo data remains separate.

The internal `functions/team-registry.js` transaction reserves the canonical EA club ID and platform,
the registering Firebase account and a SHA-256 hash of its normalized verified email. It creates the
team, host and player records together. The email reservation reflects the address at registration;
account email changes and reservation updates must be coordinated before enabling registration.
Provider aliases and private relay addresses cannot be reliably identified as one mailbox.

This is not a callable endpoint: EA club verification, abuse protection, account and invitation flows,
and migration to the new authorization model are still required. Registration fails closed unless
`team_registration_control/state` explicitly enables it and records completion of the legacy reset
and access cutover. These flags must not be set until those operations have actually completed.
Existing `app_sessions` rules and the legacy registration function are unchanged, so this foundation
does not secure or disable the old login. No deployment or production reset is performed by it.

The personal-account domain contract, Firebase implementation and view model are registered in DI
but are not connected to the app entry point. The implementation refuses to replace an existing
Firebase session and does not automatically link accounts. The in-process gate coordinates
personal operations with covered legacy paths, but not native OAuth or all session requests.
Before enabling it, coordinate those operations and recovery. Firebase Auth has one shared current
user, so an uncoordinated account switch could otherwise attach legacy session operations to the
wrong identity. A failed or interrupted registration may also have succeeded on the server and
must not be blindly repeated. Within the running process, an uncertain registration checks the
current personal account before offering sign-in or email verification; a different account requires
an explicit sign-out. Verification and sign-out are bound to the account shown in the UI. This does
not replace durable recovery after process termination.

Android also has an unconnected Credential Manager adapter for an explicit Google sign-in button.
It requires the configured web OAuth client ID and returns a redacted credential without changing
Firebase Auth. A localized account screen and its account view model are prepared but are not
connected to the app entry point. They must not be activated until the legacy and personal Firebase
sessions, pending provider operations and recovery are coordinated. The local Firebase configuration
includes Google OAuth client IDs. Both iOS entitlements declare Sign in with Apple. The isolated
iOS Apple adapter obtains an identity token with a fresh cryptographic nonce, but is not connected
to the shared account UI or Firebase. The nonce remains in memory, so a process restart requires
a new Apple sign-in attempt. The provider flows and iOS integration remain incomplete.
Apple provider and email-relay configuration was
performed separately in the developer consoles and still needs end-to-end verification.

The legacy anonymous sign-in paths and personal account operations share an in-process auth gate.
The legacy login, poll, POTD, feedback, calendar and lineup writes, favorite-match subscription sync,
and push token sync hold it during their requests, and reject an already signed-in personal account.
Independent legacy requests can run concurrently; identity changes wait for them to finish.
Legacy Firestore snapshot listeners detach while an exclusive operation is pending and resume only
for the same legacy session. On iOS the push gate is held until the native Firestore and
topic-subscription callbacks complete. This is not a cutover: native provider flows are not covered,
and interrupted operations have no persistent recovery yet.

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
pull-to-refresh use the shared EA cache and query `currentSeasonLeaderboard/search` for `currentDivision` and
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
Match types and top-performer metrics use horizontally scrollable, themed filter chips.
`FilterButton` animates the selected chip to the viewport center on initial display, selection
changes and window-size changes, limited by the natural scroll boundaries. No extra edge
padding is added: the first chip stays at the start and the last at the end of a scrollable
row. Rows that already fit stay left-aligned; manual scrolling remains available.
Existing data stays visible during refresh; failed requests are reported in a snackbar.
Initial statistics/search loads use subtly pulsing skeleton cards. Empty searches and request failures
show themed status cards with explanatory text and a direct search/retry action.
Recent results include the opposing club and the match date/time in the device's local time zone.
Missing names or timestamps are explicitly marked as unavailable; scores remain visible.
Tapping a result still opens the opposing club; a separate "Match statistics" action opens
the players and, when both teams have comparable data, shots and completed passes from the
already-loaded EA match response. Individual player rows expand to show available match
metrics, including tackle success rate. EA fields that are absent are not displayed as zero; matches without these details
show an unavailable action instead of an empty statistics view.

### EA response cache

Android and iOS share a bounded in-memory cache in the singleton `EaClubStatsRepository`.
Search-card summaries, club details, Home/player match history and member statistics reuse the
same EA responses. Pull-to-refresh and reopening a screen do not bypass unexpired entries.
Expiry is measured monotonically from a successful fetch; reads do not extend it. Expired data
is fetched on demand, not on a background timer. A full app-process restart clears the cache.

All durations and limits are centralized in
`shared/src/commonMain/kotlin/com/example/ofcapp/data/repository/clubstats/EaCacheConfig.kt`:

| Setting | Default | Data |
| --- | --- | --- |
| `matches` | 5 minutes | League, playoffs and friendlies |
| `currentDivision` | 5 minutes | Current division |
| `overallStats` | 5 minutes | Wins, losses, goals and total games |
| `memberStats` | 5 minutes | Member/player statistics, including HTML fallback |
| `currentSeasonRank` | 5 minutes | Current-season ranking |
| `bestDivision` | 5 minutes | Highest historical division |
| `allTimeRank` | 30 minutes | All-time ranking |

Change the defaults in that file to adjust both platforms; alternatively pass an `EaCacheConfig`
to the repository constructor. `Duration.ZERO` disables retention for a category. The cache keeps
at most `maxEntries` (256) and `maxTextBytes` (8 MiB of estimated UTF-16 response/key text), evicting
least recently used entries; this is a text budget, not an exact process-memory limit. Oversized
responses are returned but not retained. No new dependencies or version-catalog changes are needed.

Keys distinguish endpoints, query parameters, platforms and club-specific validation targets.
Platform-wide rankings are shared across clubs. Match limits are applied when parsing the cached
response, so a five-game preview does not truncate a later ten-game request. Identical concurrent
loads share one request. Cancelling one waiting screen does not cancel the loader; if the loading
screen is cancelled, another active waiter can retry. HTTP errors, malformed payloads and division
responses missing the requested club/valid division are not retained. Errors continue through the
existing UI error handling. When a refresh fails, club statistics, match results and search-card
summaries can display the last retained response with its fetch date and a retry action. The
oldest fetch date is shown when a section combines multiple stale responses. Expired entries remain
subject to the same eviction limits; after eviction or a process restart there is no fallback.
Personal match-history charts also show the fetch date for retained data. Login/player-name lookups
do not use expired responses.

Typed club-name searches remain uncached. This cache does not impose a global rate limit or a
403 cooldown and cannot guarantee that EA accepts requests. The external notification collector,
its ten-minute interval, Firebase rules and Raspberry Pi setup are unchanged.

Home and the bottom of player Summary details show up to ten personal appearances loaded directly
from EA across league, playoffs and friendlies, rather than the team's latest games. The app scans
up to 50 team games per match type before selecting a player's latest ten appearances. Goals,
assists, EA rating, pass-rate and tackle-rate filters reuse `PollAverageLineChart` without reloading data. Count charts
range from -0.1 to the observed maximum + 0.1, including -0.1..0.1 for all-zero data. Neither
padded bound has a label or grid line; pass and tackle rates stay at 0-100%, while EA rating uses 0-10. Numeric tick positions keep the
zero label and integer grid lines aligned with the data. X-axis labels are hidden and each
statistics chart emphasizes its zero line with a 3 dp stroke (other grid lines remain 1 dp).
The area fill stops at zero, leaving the space below the zero line untinted. Each
available value has a 12 dp marker with a contrasting halo. Missing values are omitted and
the remaining points connected. The graph requires at least two available values for the selected
metric. With zero or one value, an info card with an icon, heading and message says the player
did not participate in the last five matches instead. The heading, metric filters and any load errors remain visible, so another
metric can still be selected.

Tackle success rate also appears in Home player totals, lineup player details and the own/searched
club top-performer filters. Match rates use `tacklesmade / tackleattempts * 100`, rounded to the
nearest integer. Player totals use EA's `members/stats` field `tackleSuccessRate`, or calculate
the rate from counts when attempts are supplied. Missing/invalid data, unplayed totals and
zero attempts show a dash instead of a fabricated 0%; a valid 0% remains visible. The tackle
chart omits unavailable values and explains when fewer than two valid rates are available.

Interceptions appear in player match details and the shared personal-match chart on Home,
Summary details and own/searched-club performer dialogs. They count event `6` across
`match_event_aggregate_0` through `_3`, following
[FC 27 community research](https://github.com/1erkandogan/fc27-clubs-api/blob/main/docs/match-events.md),
not an officially documented EA field. All four buckets must be strings, contain at least
one event overall, and consist of valid non-negative `id:count` pairs. Missing, empty,
malformed or overflowing data stays unavailable; sparse valid events without event `6`
count as zero. Duplicate event `6` entries are summed. The UI labels this interpretation
and warns that even valid event payloads may be incomplete. Interceptions use the existing
count-chart scale and require two available values. No season/career total is synthesized
from recent matches, since `members/stats` does not supply an interception total.

Pull down on Home to reload player totals, rating history, EA personal match history and session/host
information. Existing data and the selected match-stat filter stay visible during refresh; repeated
pulls do not start overlapping Home loads. Failed requests retain their previous data and report
errors. Poll vote/host status is refreshed too; voting sessions and calendar events continue updating
through their existing realtime subscriptions. Refresh fetches current match history from EA
directly; the app no longer uses a scheduled match-history import or Firestore archive.

The search icon in ClubStats opens a cross-platform team search (at least three characters,
400 ms debounce). Selecting a team opens its public EA statistics, including history, recent matches,
match-type filters, top performers and pull-to-refresh. A host can publish the saved lineup from
their own ClubStats screen; signed-in users of other teams then see that live lineup on the
searched team's details page. The lineup is private by default, and switching publication off
immediately hides it from other teams. Internal player ratings remain private.
Returning to search preserves the query, results and scroll position. Browsing uses explicit club ID
and platform parameters; it never changes the active club, session or club catalog. EA request failures
are distinguished from empty results; unavailable match/player sections are reported explicitly.
Below the search field, short/empty queries show up to five favorites and up to five separately
stored recently viewed teams. Search returns up to five teams across all platforms.
A heart beside search results and saved teams adds or removes a favorite; favorited teams are not
repeated in history. New views replace the oldest history entry when full. Favorites and history
are stored separately on the device, survive app restarts and
deduplicate by platform and club ID. When upgrading from more than five favorites, subscribed
teams are kept first, then the most recently favorited; any removed subscriptions are synchronized
on the next successful server update.
"Clear history" removes only recently viewed teams, never favorites. Opening a team never
changes the active club.

The comparison action in team search lets users select two favorites and compare their EA statistics
side by side. Better current and best divisions, ranks, win rates, goals per match and goals conceded per match are
highlighted; match counts are shown without highlighting. Recent win rate uses up to the five latest
league, playoff and friendly matches, with the actual number played as the denominator. Ties and
unavailable values are not highlighted; if only one team has a leaderboard rank, that rank is
highlighted. Cached statistics and match results are marked, and either team can be retried independently.

### Favorite team notifications and external collector

Favorites remain local and do not enable push automatically. Adding a favorite offers match-result
and division-change notifications; the same bell beside each favorite enables or mutes both.
At most **two teams** can have an enabled bell per installation; the favorite limit is five.
The app, Firestore rules and collector enforce the subscription limit. Removing a favorite removes
its subscription too. Settings survive restarts and history clearing. Local changes are
uploaded to the signed-in installation's `favorite_match_subscriptions/{uid}` document; failed
uploads are shown in Search and retried there, on login, and when the app resumes. Until an upload
is confirmed, the server's previous setting still applies. Demo sessions never upload real subscriptions.

The external Node.js collector in `functions/favorite-match-collector.js` reads active subscriptions,
queries each unique EA club/platform once per match type and once for its current division every ten minutes, and saves compact
results to a Firestore outbox before requesting FCM delivery. It does not run inside Firebase Functions:
the ordinary EA request must work from the chosen host. No EA credentials, cookies, browser
impersonation or rotating proxies are used. Confirm the applicable EA permissions before operating it.
Android and iOS receive alert pushes with club, opponent and final score while the app is closed;
tapping opens the existing club-details page without changing the active club. System notification
permission is required. Push text currently follows the existing German backend notifications.

Division tracking uses EA's `currentSeasonLeaderboard/search` endpoint with the saved club name
and platform, matching the club by its exact ID. EA IDs 1–6 mean Elite and Divisions 1–5.
The first successful division fetch is a baseline; only subsequent observed changes notify existing
subscribers: promotion, relegation or “X hat Elite erreicht. Herzlichen Glückwunsch”.
A new activation or login gets its own baseline. Division checkpoints and transitions use the same
tracking collection, transactional outbox, authorization rechecks, lease and retries as match results.
Persisted transition revisions distinguish later repeated promotions from retries. Missing clubs,
unsupported divisions, malformed responses and failed requests retain the last successful checkpoint.
Changes not visible between polls cannot be reconstructed; season-reset changes are treated as
observed division changes too. This is not a real-time EA event feed.
Android/iOS route `favorite_division_changed` to the same club page as `favorite_match_finished`.
The Mac LaunchAgent and Raspberry Pi systemd setup use the same collector file; no second service
or additional Firebase Function is required.

The first successful fetch for each subscription generation and match type is a baseline and
never sends existing history. Re-enabling or logging in again creates a new baseline. Subsequent
unseen matches from the preceding 24 hours are queued, including multiple games between polls.
Favoriting both opponents produces only one queued notification per installation/platform/match.
Before claiming a delivery, the collector rechecks the current subscriptions, login generation and
FCM token. Removed subscriptions and logged-out sessions cannot claim new deliveries; an alert
already accepted by FCM cannot be recalled. Failed/invalid EA responses never advance checkpoints.
Transient delivery errors retry with backoff; unregistered current tokens are cleared without
erasing a newer token. A crash after FCM acceptance but before acknowledgement can still cause a
retry: tags/collapse IDs mitigate duplicates but cannot guarantee exactly-once visible delivery.

**Operating the collector**

Use Node.js 22 or newer on a permanently available host where the following probe succeeds:

```shell
cd functions
npm ci
npm run collector -- --probe YOUR_EA_CLUB_ID common-gen5
```

The probe is read-only and needs no Firebase credentials. HTTP 403 is a failed prerequisite,
not an empty match history. A successful probe is not a guarantee of long-term EA availability.
Firebase's tested hosting environment returned 403; a local ordinary Node request returned valid
JSON. Choose and test the actual production host rather than assuming another cloud host works.

For Firestore/FCM access, use Application Default Credentials from a dedicated service account
with Firestore data access (`roles/datastore.user`) and FCM send permission
(`roles/firebasecloudmessaging.admin`). Prefer an attached/workload identity; if a service-account
file is unavoidable, keep it outside the repository and container image and restrict file permissions.
Never use a Firebase CLI login token or commit a credential file.

Deploy the new subscription rules, queue index and TTL policies before distributing the app:

```shell
firebase deploy --only firestore:rules,firestore:indexes --project YOUR_FIREBASE_PROJECT
```

Then set `GOOGLE_CLOUD_PROJECT` and, if needed, `GOOGLE_APPLICATION_CREDENTIALS` in the host's
service configuration and run:

```shell
npm run collector -- --once --dry-run  # live reads only; no checkpoints, leases or pushes
npm run collector -- --once           # one real cycle, initially baselines existing matches
npm run collector                    # foreground service, ten-minute cycles
```

The dry run also verifies division access for actual subscribed club names; the credential-free
`--probe` only checks match-history access.

Run the foreground command through the host's service manager with automatic restart, not an
unmanaged terminal. These host commands do not install a service automatically; the separately
configured Mac LaunchAgent is documented below.
SIGTERM/SIGINT finish the current cycle and stop; overlapping cycles are prevented by a renewable
Firestore lease. An operator can stop new processing by setting
`favorite_match_control/collector.enabled` to `false`; this control document is server-only.
Monitor cycle errors, `lastHeartbeatAt`, each checkpoint's `lastSuccessfulPollAt`, and outbox
`status`/`lastError`. Do not log device tokens or credentials. EA exposes a limited recent-history
window: outages or too many games between polls can cause missed results that cannot be recovered.
EA publication delays, delivery delays and downtime prevent an exact ten-minute delivery promise.

Outbox entries expire for sending after at most 24 hours and are TTL-deleted after seven days.
Inactive club checkpoints are TTL-deleted after 30 days. Subscription documents are retained to
support relogin; without an active `app_sessions` document they are not polled or sent to.
The collector processes up to 100 pending deliveries per cycle. An atomic club/type poll is
limited to 400 new recipient deliveries; exceeding it is an explicit error with no checkpoint
advance. Review capacity before expanding to large audiences. Existing team topics and the app's
direct personal-match-history loads are unchanged.

Collector and subscription-rule checks:

```shell
cd functions
npm test
npm run lint
npm run test:integration  # isolated local Firestore emulator; never production data or real FCM
```

**macOS background service**

The installed user service is `com.ofcapp.favorite-match-collector`. Its LaunchAgent is
`~/Library/LaunchAgents/com.ofcapp.favorite-match-collector.plist`; its isolated runtime,
dependencies, logs and service-account credential are under
`~/Library/Application Support/OFCAppFavoriteMatchCollector/`. The directory is private
to the macOS user and the credential file has mode `0600`. The configured Firebase project
is `ofcapp`, not `ofcapp-debug`; use an app build connected to the same project.

The agent starts when the macOS user logs in, stays running without Android Studio or a
terminal, and automatically restarts after exiting. Screen locking is fine, but sleep,
shutdown and loss of network interrupt polling. The installation does not change the
Mac's sleep settings. Changes to this checkout do not update the installed source copy.

Inspect status and the latest cycle output:

```shell
launchctl print "gui/$(id -u)/com.ofcapp.favorite-match-collector"
tail -n 20 "$HOME/Library/Application Support/OFCAppFavoriteMatchCollector/collector.log"
tail -n 20 "$HOME/Library/Application Support/OFCAppFavoriteMatchCollector/collector-error.log"
```

To stop it and keep it disabled after the next login:

```shell
launchctl disable "gui/$(id -u)/com.ofcapp.favorite-match-collector"
launchctl bootout "gui/$(id -u)/com.ofcapp.favorite-match-collector"
```

To resume a stopped service:

```shell
launchctl enable "gui/$(id -u)/com.ofcapp.favorite-match-collector"
launchctl bootstrap "gui/$(id -u)" "$HOME/Library/LaunchAgents/com.ofcapp.favorite-match-collector.plist"
```

After stopping the service, update its source by copying
`functions/favorite-match-collector.js` into the runtime directory, then resume it.
Revoke or rotate the dedicated service-account key in Google Cloud IAM when removing or
replacing this installation; deleting the local key alone does not revoke its cloud access.
Never commit the credential or include it in an app build.

**Prepare a Raspberry Pi 4 while the Mac keeps running**

Use Raspberry Pi Imager to install Raspberry Pi OS Lite (64-bit), set a hostname, configure
Wi-Fi, create a user, and enable SSH. Once the Pi is online, run this from the repository root
on the Mac:

```shell
./functions/raspberry-pi/prepare-from-mac.sh YOUR_PI_USER@raspberrypi.local
```

The script transfers the collector and its pinned dependencies over SSH, securely copies the
existing `ofcapp` service-account credential, installs Node.js 22 ARM64, and prepares a
least-privilege system user plus a hardened `systemd` unit. The credential is removed from the
Pi's staging directory and stored under `/etc` with service-user-only read access. The service
is deliberately left **disabled**; this preparation does not stop or change the running Mac
collector. Do not copy the credential into the repository or a public image.

Before switching hosts, test EA access and a read-only collector pass on the Pi:

```shell
sudo -u ofcapp-collector env \
  GOOGLE_CLOUD_PROJECT=ofcapp \
  GOOGLE_APPLICATION_CREDENTIALS=/etc/ofcapp-favorite-match-collector/service-account.json \
  /opt/ofcapp/node-v22/bin/node \
  /opt/ofcapp/favorite-match-collector/favorite-match-collector.js \
  --probe YOUR_EA_CLUB_ID common-gen5

sudo -u ofcapp-collector env \
  GOOGLE_CLOUD_PROJECT=ofcapp \
  GOOGLE_APPLICATION_CREDENTIALS=/etc/ofcapp-favorite-match-collector/service-account.json \
  /opt/ofcapp/node-v22/bin/node \
  /opt/ofcapp/favorite-match-collector/favorite-match-collector.js \
  --once --dry-run
```

When the Pi passes those checks and is ready to take over, stop the Mac service first, then
enable the Pi service. This avoids two hosts polling the same subscriptions:

```shell
# On the Mac:
launchctl disable "gui/$(id -u)/com.ofcapp.favorite-match-collector"
launchctl bootout "gui/$(id -u)/com.ofcapp.favorite-match-collector"

# On the Pi over SSH:
sudo systemctl enable --now ofcapp-favorite-match-collector
sudo systemctl status ofcapp-favorite-match-collector
sudo journalctl -u ofcapp-favorite-match-collector -n 30 --no-pager
```

Keep the Mac connected until the Pi service reports a fresh Firestore heartbeat. If activation
fails, stop the Pi service and re-enable/restart the Mac LaunchAgent.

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
  Club comparison tracks opening the selection dialog and starting a comparison with two
  selected favorites, without club identifiers; retries do not count as new comparisons.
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

---
name: ctrapp-guidelines
description: Coding-Guidelines für CTRApp (Kotlin/Compose Multiplatform + Firebase). Vor jeder Änderung an Kotlin-Code, Compose-UI, ViewModels, UseCases, Strings, Tests oder Firebase Functions/Rules in diesem Repo laden. Enthält Architektur-Regeln, Muster, Verifikations-Befehle und Arbeitsweise.
---

# CTRApp – Coding-Guidelines

Ergänzt `AGENTS.md` (Architektur, Abhängigkeitsregeln) um die Muster, die im Code tatsächlich gelebt werden. Bei Widerspruch gewinnt `AGENTS.md`.

## Arbeitsweise
- Antworten an den Nutzer immer auf Deutsch mit korrekten Umlauten. Code-Bezeichner, KDoc und Code-Kommentare bleiben Englisch.
- Erst bestehenden Code lesen und das nächstliegende Muster kopieren, bevor etwas Neues entsteht. Vorhandene Komponenten wiederverwenden.
- Nicht committen, nicht deployen (Functions/Rules/Hosting), nicht pushen – nur auf ausdrückliche Anfrage.
- Nach jeder Änderung verifizieren und ehrlich berichten, was geprüft wurde und was nicht (z. B. „auf keinem Gerät ausprobiert“).
- Kein Scope-Creep: Nur ändern, was gefragt ist. Auffälliges separat erwähnen. Toten Code, den die eigene Änderung erzeugt, mit entfernen (Events, State-Felder, Strings, Imports).
- Stringbearbeitungen mit Sonderzeichen per Python statt `sed`. Gradle immer vom Projekt-Root aus starten.

## Verifikation (Pflicht vor „fertig“)
```
./gradlew :shared:ktlintFormat -q
./gradlew :shared:check :androidApp:compileDebugKotlin -q
```
- `:shared:check` = Android- und iOS-Tests, ktlint, Layer-Grenzcheck (`scripts/check-layer-boundaries.mjs`).
- Meldungen `warning: could not open …konan…` und `w:` aus bestehenden Tests sind Rauschen. Exit-Code prüfen.
- Einmaliger Fehler `ActualResourceCollectors`/`_collect…Resources unresolved` → Build erneut laufen lassen.
- Functions: `cd functions && npm run lint`, Emulator-Tests `npm run test:integration` bei Änderungen an `functions/` oder `firestore.rules`.

## Architektur
- Feature-first: `feature/<name>/{data,domain,presentation}` in `:shared` (Pakete, keine Gradle-Module). Features: account, clubstats, poll, team.
- `presentation` importiert nie `data`; `domain` kennt weder Firebase noch Compose noch `presentation`.
- Repository-Verträge, UseCases, Modelle und Regeln in `domain`. Implementierungen nach Technologie benannt (`FirebaseX…`, `FirestoreX…`, `SettingsX…`).
- Neue VMs/UseCases/Repos in `di/KoinModules.kt` registrieren (`factory { … }`), neue Routen in `application/AppNavigation.kt` an **zwei** Stellen (sealed Route + Serializer).
- Plattformcode nur per `expect/actual` in `androidMain`/`iosMain` (Beispiel: `MailApp`).
- Serverseitige Autorisierung liegt in `functions/` und `firestore.rules`; Client-UI darf nur spiegeln, nie ersetzen. Schreiben auf `team_registry/*` nur über Cloud Functions.

## Domain
- UseCase: `class XUseCase(private val repository: …) { suspend operator fun invoke(…) }` (reine Regeln ohne I/O: nicht `suspend`).
- Ergebnisse als `sealed interface`/`enum` Outcome-Typen (`RegistrationOutcome`, `AccountInputProblem`). Keine UI-Texte, kein Analytics, keine Compose-Typen in der Domain; das ViewModel mappt Outcomes auf Message/State/Analytics.
- Repositories liefern `Result<T>`; fachliche Fehler als eigene Exception-Typen (`TeamInvitationException.PlayerExists`).
- Frühe `return`s statt verschachtelter Elvis-/if-Ketten.
- Sensible Daten (E-Mail, Passwort, Codes) in `toString()` schwärzen (`[redacted]`).

## Presentation
- ViewModel: `BaseViewModel<State, Event>`; State = `data class` mit Defaults, Event = `sealed interface : BaseEvent`; Änderungen nur über `updateState { copy(…) }`; Während `isBusy` Events ignorieren.
- Async im ViewModel: Listener, Timer, Suche, Polling und Laden für den Screen mit `viewModelScope.launch` (endet, sobald der Screen weg ist). Vom Nutzer ausgelöste Aktionen (Speichern, Abstimmen, Einladen, Abmelden, Löschen) mit `launchAction { }` aus `BaseViewModel`, sonst bricht ein Screenwechsel sie mittendrin ab.
- Einmal-Effekte als State-Flag, das der Screen konsumiert (`isFinishRequested` + `ConsumeFinish`), nicht als Callback im VM.
- Screen-Aufteilung: `XRoot(viewModel, …)` (VM holen, `TrackScreenView(AnalyticsScreen.…)`, `LaunchedEffect`) und zustandsloses `XScreen(state, onEvent)`. Große Screens in kleine private Composables zerlegen.
- VM per `rememberKoinGet()` beziehen (neue Instanz je Composition beachten).
- Fehlertexte am betroffenen Feld (`errorField`), globale Meldungen unter dem Formular; Fehlertexte verraten nicht, ob ein Konto existiert.
- Barrierefreiheit: `liveRegion` für Statusmeldungen, sinnvolle Rollen (`Role.Checkbox`), Fokus-Reihenfolge, ausreichend große Touch-Ziele.
- Jeder Screen bekommt `@ScreenPreviews` + `AppPreview { … }` (Zustände: gefüllt, leer/Laden, Sonderfall). Komponenten `@ComponentPreviews`.

## UI / Design
- Abstände ausschließlich über `DimensionsImplementation.spacing.*`, Farben/Typografie über `MaterialTheme`, nie feste Farben/Hex.
- Wiederverwenden: `AppCard`, `AppStateHeader`, `PrimaryButton`/`SecondaryButton`, `PlayerSelectionCard`, `components/Skeleton.kt`, `TeamStatusText`, `AppPreview`. Neue wiederverwendbare Bausteine nach `components/`.
- **Glossy-/Liquid-Glass-Design ist Pflicht mitzudenken.** Die App hat zwei Looks, umgeschaltet über `LocalLiquidGlassEnabled` (`utils/AppTheme.kt`, Parameter `liquidGlassEnabled`): Legacy (Material-Flächen mit Outline) und Glass (getönte Flächen, weicher Glanz, Schatten). Jede neue oder geänderte UI muss in **beiden** Modi gut aussehen.
  - Flächen, Rahmen, Glanz und Spezialfarben kommen aus `appDesignStyle()` (`components/AppGlassSurface.kt`): `containerColor`, `surfaceColor`, `glossBrush`, `fillBrush`, `selectionCard*`, `filterChipContainerColor`, `floatingActionButton*` usw. Dort nachsehen, bevor eigene Farben entstehen; fehlt etwas, das Feld dort ergänzen (beide Modi bedienen).
  - Karten/Container bevorzugt über `AppCard`/`AppGlassSurface` (Parameter `legacy…` für den Altmodus) oder `Modifier.appGlassBackground(...)`. Eigene Flächen: Glanz per `Modifier.drawBehind { drawRect(style.glossBrush) }` auf die gefüllte Fläche legen, Form `MaterialTheme.shapes.*`, Schatten über `style`/Spacing-Tokens.
  - Popups/Dropdowns (`DropdownMenu`, `ExposedDropdownMenu`): `containerColor = appDesignStyle().surfaceColor`, `shape = MaterialTheme.shapes.medium`, `tonalElevation = spacing3XS`, `shadowElevation = spacingXXS`, Einträge mit Icon (Vorbild: `EventTypePicker`).
  - Buttons nur über `PrimaryButton`/`SecondaryButton`/`AppFloatingActionButton` (haben Glanz und Rahmen eingebaut), keine nackten `Button`/`FilledTonalButton` für Hauptaktionen.
  - Auf Glass-Flächen keine harten Outlines, keine zusätzlichen Vollflächen-Farben über dem Glanz; Kontrast in Hell und Dunkel prüfen (`isAppInDarkTheme()`).
  - Previews: `AppPreview` startet mit `liquidGlassEnabled = false`. Zusätzlich eine Glass-Variante anbieten: `AppPreview { CompositionLocalProvider(LocalLiquidGlassEnabled provides true) { … } }`.
- Ladezustände mit Skeletons statt reinem Spinner, wo Listen geladen werden. Dark Mode, große Schrift und beide Design-Modi (Legacy/Glass) mitdenken.

## Strings & Lokalisierung
- Alle Nutzertexte in `shared/src/commonMain/composeResources/values/strings.xml` (Deutsch, Default) **und** `values-en`, `values-tr`. Nie hartcodierte Texte im Composable.
- Schlüssel mit Feature-Präfix (`account_…`, `team_inv_…`, `journey_…`). Plurals über `<plurals>`. Ungenutzte Strings mit entfernen und Texte nach Verhaltensänderungen auf Richtigkeit prüfen (in allen drei Sprachen).
- Generierte Ressourcen als `clubsrating.composeapp.generated.resources.*` importieren.

## Tests
- Pro Änderung an VM/UseCase/Regel Tests in `shared/src/commonTest/…` im gespiegelten Paket (`kotlin.test`).
- Testnamen als lesbare camelCase-Sätze ohne Backticks (`aWrongPasswordLeadsToTheResetWithTheAddressKept`).
- VM-Tests: `Dispatchers.setMain(StandardTestDispatcher())`, `ViewModelStore` + `tearDown`, `advanceUntilIdle()`. Fakes statt Mocks, geteilt in `TeamTestFakes.kt` o. Ä.; Analytics über `AnalyticsRecorder`.
- Verhalten testen (State, Aufrufe am Fake, Analytics), nicht Implementierungsdetails. Fehlerpfade und Randfälle (leer, doppelt, offline) abdecken.

## Formatierung (ktlint, `.editorconfig`)
- Max. 150 Zeichen, Stil `intellij_idea`, Funktionssignaturen mit ≥ 2 Parametern mehrzeilig, Composables dürfen PascalCase.
- Imports alphabetisch, keine ungenutzten – `ktlintFormat` erledigt das, danach `check`.
- Neue Dateien: ein Haupttyp pro Datei, Dateiname = Typname, Paket = Verzeichnis.

## Firebase / Functions
- Callables in `functions/index.js` exportieren, Logik in `functions/team-registry.js`; Client ruft über `FirebaseCallableClient.call(name, data, signedIn = …)`.
- Neue Collections: in `firestore.rules` explizit sperren oder freigeben, Rate-Limits für öffentliche Endpunkte, Tests in `functions/favorite-match-store.test.js` (Emulator).
- Persistierte Modelle rückwärtskompatibel halten; Legacy-Pfade (`MIGRATION_GUIDE.md`) vor Änderungen prüfen.
- Deployen nur auf Anfrage: `cd functions && npm run deploy` bzw. `firebase deploy --only functions|firestore|hosting` (Projekt `ofcapp`).

## Bericht am Ende
Kurz auf Deutsch: was sich ändert (nutzerseitig), was getestet wurde, was nicht geprüft/offen ist, Hinweis auf Folgen (z. B. entfernte Möglichkeiten) und dass nichts committet wurde.

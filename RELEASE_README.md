# Veröffentlichung im Google Play Store und Apple App Store

Stand der Code- und Buildprüfung: 16. Dezember 2026.

Für eine geschlossene Beta ist die App ein Kandidat, sobald die benötigten
Testkonten, das Backend und die Abläufe auf Geräten geprüft sind. Für eine
öffentliche Veröffentlichung sind insbesondere die Datenschutzerklärung, der
externe Löschweg, der Reviewer-Zugang und End-to-End-Tests noch offen.

Die Prüfung umfasst Repository-Code, lokale Tests und Build-Artefakte. Sie belegt
weder den Stand der produktiv deployten Firebase-Dienste noch die Angaben in Play
Console und App Store Connect oder die rechtliche Zulässigkeit. Erfolgreiche Builds
garantieren keine Store-Freigabe.

## Technische Voraussetzungen und aktueller Stand

| Voraussetzung | Befund | Noch offen |
|---|---|---|
| Android-Target | `targetSdk = 36`, `compileSdk = 37` mit Minor-API 1 und `minSdk = 33`. Google verlangt seit 31. August 2026 für neue Apps und Updates mindestens API 36. | Vor der Einreichung die aktuelle Target-API-Vorgabe erneut prüfen. |
| Android-Release | Das Release-AAB wurde mit deaktivierter Versionserhöhung gebaut und seine Signatur lokal verifiziert. | Zuordnung des Schlüssels zur Play-App, Play App Signing und Upload prüfen. |
| iOS-Release | Der Release-Build für ein generisches iOS-Gerät war ohne Signierung erfolgreich; Deployment Target ist iOS 18.2. Dabei wurden Swift-Warnungen ausgegeben. | Distribution-Signierung, Provisioning, Archive, Upload und Laufzeit auf Geräten prüfen. |
| Android-Berechtigungen | Im App-Manifest stehen Internet, Netzwerkstatus und Benachrichtigungen. Keine auffälligen sensiblen Berechtigungen in diesem Manifest. | Das zusammengeführte Release-Manifest und das Verhalten bei verweigerten Benachrichtigungen prüfen. |
| Native Android-Bibliotheken | Bei der früheren Prüfung vom 2. November 2026 hatten die enthaltenen arm64- und x86_64-Bibliotheken mindestens 16-KB-ELF-Ausrichtung. | Das aktuelle Paket erneut prüfen und die Laufzeit auf einem 16-KB-Gerät testen. Die frühere ELF-Prüfung bestätigt nicht die gesamte Kompatibilität. |
| Analytics-Auswahl | Firebase Analytics ist laut Android-Manifest und iOS-Info.plist zunächst deaktiviert; `applyConsent` schaltet die SDK-Erfassung abhängig von der Auswahl. | Tatsächliche Erfassung und Widerruf auf beiden Plattformen einschließlich Neustart prüfen. |
| iOS-Push | Ein Production-Push-Entitlement ist vorhanden. | APNs-Konfiguration und Push mit einer signierten Release-App prüfen. |
| iOS-SDK-Datenschutz | Das gebaute App-Bundle enthält Privacy-Manifeste zahlreicher Firebase- und weiterer SDK-Abhängigkeiten. | Die eigenen Required-Reason-API-Deklarationen prüfen. |
| Geräteunterstützung | Android ab API 33 und iOS ab 18.2 sind konfiguriert. | Diese Mindestversionen begrenzen die Reichweite, sind für sich genommen aber kein Store-Blocker. |

Am 16. Dezember 2026 waren `:shared:check`, die Android-Debug- und
Release-Kotlin-Kompilierung sowie `:androidApp:check` erfolgreich. Functions-Lint
und 19 Node-Unit-Tests waren erfolgreich; 14 Firestore-Integrationstests liefen
zusätzlich erfolgreich im lokalen Emulator. Diese Prüfungen ersetzen keine Tests
mit produktiven Diensten oder auf Geräten.

### Befehle für die Release-Prüfung

Android-Bundle ohne automatische Erhöhung des Versionscodes:

```shell
./gradlew :androidApp:bundleRelease -PAUTO_INCREMENT_VERSION=false
```

Das Bundle liegt unter
`androidApp/build/outputs/bundle/release/androidApp-release.aab`.
Die Signing-Konfiguration befindet sich in `androidApp/build.gradle.kts`.
Signing-Zugangsdaten gehören nicht ins Repository.
Die bestehende Android-Application-ID `com.safakcelik.ctrapp` und die bestehende
iOS-Bundle-ID dürfen bei einer Paketumbenennung nicht unbeabsichtigt geändert
werden: Eine andere ID wird als andere App behandelt und erfordert abgestimmte
Store-, Firebase- und Sign-in-Konfiguration.

iOS-Release-Build ohne Distribution-Signierung:

```shell
xcodebuild -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Release \
  -destination 'generic/platform=iOS' \
  CODE_SIGNING_ALLOWED=NO build
```

Dieser Befehl erstellt kein signiertes, hochladbares App-Store-Archive.
Versionscodes beziehungsweise iOS-Buildnummern müssen zur bereits hochgeladenen
Version passen und für weitere Uploads entsprechend erhöht werden.

## Blocker und Release-Risiken

### Vollständige Datenschutzerklärung

Ein HTML-Entwurf liegt unter `privacy-site/datenschutz/index.html`. Firebase Hosting
ist in `firebase.json` auf `privacy-site` konfiguriert; nach dem Deployment ist die
vorgesehene URL `https://ofcapp.web.app/datenschutz/`. Die Veröffentlichung der
Seite ist unabhängig vom App-Release.

Die App verlinkt die Seite in den Einstellungen und im Analytics-Einwilligungsdialog.
Die Analytics-Einwilligung ersetzt die vollständige Erklärung nicht.

- [x] Statische Datenschutzseite und Firebase-Hosting-Konfiguration anlegen.
- [x] Innerhalb der App in Einstellungen und Analytics-Einwilligungsdialog verlinken.
- [ ] Sichtbare Platzhalter vor Veröffentlichung ersetzen und Angaben rechtlich prüfen.
- [ ] Öffentliche Seite nach Prüfung deployen und die URL von außen aufrufen.
- [ ] Die URL in Play Console und App Store Connect hinterlegen.
- [x] Firebase Auth, Firestore, Push-Token, Teamregistrierung, E-Mail-Verarbeitung und optionale Analytics im Entwurf beschreiben.
- [ ] Verantwortlichen, Zwecke, tatsächliche Empfänger/Dienstleister, Speicherdauer, Löschung und Widerruf vollständig prüfen und konkretisieren.

Der Entwurf enthält noch sichtbare Platzhalter und ist nicht zur unveränderten
Veröffentlichung geeignet. Name und Kontaktadresse sind eingetragen, müssen aber
bestätigt werden. Offen sind insbesondere Vertragspartner und
Drittlandübermittlungen, der tatsächliche Collector-Betrieb, Speicher- und
Löschfristen einschließlich verbliebener Kontobezüge sowie die automatische
Firebase-Analytics-Erhebung. Die rechtliche Prüfung und die Prüfung auf Geräten
sind vor Veröffentlichung erforderlich.

Am 16. Dezember 2026 zeigte die Produktionskonfiguration Firestore in `eur3`,
Cloud Functions in `europe-west1` und `us-central1` sowie aktive TTL-Richtlinien
für die Favoriten-Versand- und Überwachungsdatensätze. Das bestätigt weder die
Standorte anderer Dienste noch die vollständige Löschung aller zugehörigen Daten.
Die Cloud-Logging-Buckets `_Default` und `_Required` waren auf 30 beziehungsweise
400 Tage eingestellt. Ein Collector-LaunchAgent lief auf dem untersuchten Mac;
produktiver Betriebsort und lokale Protokollaufbewahrung bleiben zu bestätigen.
Nach Kontolöschung bleiben in weiter bestehenden Teams unter anderem
Mitgliedschaftseinträge, Registrierungshashes und Feedback erhalten. Die lokale
Push-Umstellung entfernt Geräte beim regulären Abmelden serverbestätigt; sie ist
erst nach Bereitstellung der Functions, Firestore-Regeln und App-Updates wirksam.

Lokale Vorschau, ohne die Seite öffentlich zu machen:

```shell
python3 -m http.server 8000 --directory privacy-site
```

Im Browser `http://localhost:8000/datenschutz/` öffnen. Den Server im Startterminal
mit `Ctrl+C` beenden.

Nach dem Ausfüllen und Prüfen der Seite:

```shell
firebase deploy --only hosting --project ofcapp
```

Der Deploy erfordert Firebase-CLI-Zugang mit Berechtigung für `ofcapp`. Die
Hosting-Seite kann vor dem App-Release live gehen. Ein öffentlicher Test-Deploy mit
ungeprüften Platzhaltern ist zu vermeiden.

Relevante Dateien liegen unter
`shared/src/commonMain/kotlin/com/example/clubsrating/presentation/`:
`onboarding/googleanalytics/PrivacyConsentScreen.kt`, `settings/SettingsScreen.kt`
und `privacy/PrivacyPolicyLink.kt`. Hosting und Seitentext liegen in `firebase.json`
und `privacy-site/datenschutz/index.html`.

### Kontolöschung

Für persönliche Konten gibt es in der App einen Löschablauf mit Vorschau,
Bestätigung und erneuter Anmeldung. Die Callable Function `deleteAccount` beendet
Mitgliedschaften, entfernt unter anderem konto-bezogene Push- und Favoritendaten
und löscht die Firebase-Auth-Identität. Ist die Person alleiniger Host eines Teams,
muss dessen Löschung ausdrücklich bestätigt oder vorher ein weiterer Host ernannt
werden. Bei anderen Teams bleiben die Spielerprofile erhalten.

Ein Entwurf für den externen Löschweg liegt unter
`privacy-site/konto-loeschen/index.html`; er enthält noch Platzhalter. Code und
Entwurf allein belegen weder ein produktives Deployment noch die vollständige
Löschung aller personenbezogenen Daten oder eine funktionierende Bearbeitung
externer Anfragen.

- [x] In-App-Löschweg mit erneuter Anmeldung und Vorschau implementieren.
- [x] Serverseitige Kontolöschung und gesonderte Behandlung betroffener Teams implementieren.
- [ ] Löschung für E-Mail, Google und Apple sowie Unterbrechungen und Wiederholungen Ende zu Ende prüfen.
- [ ] Verbleibende Daten, Aufbewahrung und Bearbeitungsdauer anhand der produktiven Dienste prüfen und transparent erklären.
- [ ] Externen Löschweg fertigstellen, veröffentlichen und die Bearbeitung sicherstellen.
- [ ] Apple-Token-Widerruf im produktiven Ablauf prüfen; ein Fehlschlag blockiert die Löschung derzeit nicht.

Relevante Implementierungen: `feature/account/presentation/deletion/` und
`feature/account/data/FirebaseAccountDeletionRepository.kt` unter
`shared/src/commonMain/kotlin/com/example/clubsrating/` sowie
`functions/team-registry.js`.

### Anmeldung, Einladungen und Berechtigungen

Der aktuelle Einstieg nutzt persönliche Firebase-Konten mit E-Mail/Passwort,
Google oder Apple. Verifizierte Konten können über einen zeitlich begrenzten,
einmaligen Einladungscode einem Spielerprofil zugeordnet werden. Die Function
speichert den Code als Hash und löst ihn transaktional ein. Die App prüft bei
neuen Passwörtern mindestens acht Zeichen; die tatsächliche Firebase-Passwortrichtlinie
ist in der produktiven Konfiguration zu prüfen.

Mannschaften, Mitgliedschaften und Rollen liegen in `team_registry`; Schreibzugriffe
darauf erfolgen über Cloud Functions. Die eingecheckten Firestore Rules leiten
Teamzugriff und Host-Rolle aus der aktiven Mitgliedschaft ab und sperren den
früheren Zugriff über `app_sessions`. Das ersetzt keine Prüfung des produktiven
Deployments und ist keine vollständige Sicherheitsprüfung.

Einladungen bleiben vertraulich zu behandeln: Wer einen gültigen Code erhält, kann
ihn mit einem verifizierten Konto einlösen. Auch der Host kennt den ausgegebenen
Code. Die EA-Clubprüfung allein beweist keine Mitgliedschaft im Club; für bereits
registrierte Clubs gibt es einen Konfliktmeldeprozess.

- [x] Persönliche Konten, Einladungscodes und serverseitige Team- und Rollenverwaltung implementieren.
- [ ] Produktiv deployte Functions und Rules sowie Auth-Provider und Passwortrichtlinie prüfen.
- [ ] Anmeldung, Verifizierung, Passwort-Reset, Einladungsablauf und Rollenwechsel auf beiden Plattformen testen.
- [ ] Missbrauchsschutz, Konfliktbearbeitung und sicheren Umgang mit Einladungscodes prüfen.
- [ ] Registrierungsschalter prüfen: Für den Live-Modus müssen `enabled`, `legacyResetComplete` und `legacyAccessDisabled` in `team_registration_control/state` gesetzt sein; vorher sind nur konfigurierte Testkonten zugelassen.

Relevante Dateien: `functions/team-registry.js`, `functions/index.js`,
`firestore.rules` und `shared/src/commonMain/kotlin/com/example/clubsrating/feature/account/`.

### Reviewer-Zugang

Der Demo-Club wird auf Android nur für Debug-Builds aktiviert. Auch der iOS-Einstieg
koppelt ihn an den Debug-Modus. Store-Reviewer können diese Debug-Demo im Release
somit nicht als Testzugang verwenden.

- [ ] Dauerhaft funktionierende Reviewer-Zugänge oder einen geeigneten Release-Demomodus bereitstellen.
- [ ] Spieler- und Host-Funktionen mit verständlichen Schritten zugänglich machen.
- [ ] Zugangsinformationen in beiden Store-Konsolen hinterlegen.
- [ ] Keine echten Mannschaftsdaten als Reviewer-Testumgebung verwenden.
- [ ] Remote Config und Backend während des Reviews verfügbar halten.

Relevante Dateien sind `demo/DemoTeam.kt`, der Android-Einstieg
`ClubsTeamRatingApplication.kt` und der iOS-Einstieg `MainViewController.kt`.

### Analytics-Einwilligung

Die automatische Firebase-Analytics-Erfassung ist im Android-Manifest und in der
iOS-Info.plist standardmäßig deaktiviert. `AnalyticsManager.applyConsent()`
steuert sowohl die selbst ausgelösten Events als auch die SDK-Erfassung über
`setAnalyticsCollectionEnabled()`. Ob das auf echten Geräten und über Neustarts
hinweg wie vorgesehen funktioniert, ist noch zu prüfen.

- [x] Automatische Analytics-Erfassung standardmäßig deaktivieren und die Auswahl auf SDK-Ebene anwenden.
- [ ] Erststart, Ablehnung, Zustimmung, Widerruf und Neustart überprüfen.
- [ ] Den Begriff "anonymisiert" nur verwenden, wenn er das tatsächliche Verhalten korrekt beschreibt.
- [ ] Prüfen, ob Werbeidentifikatoren oder Tracking im Sinne von Apples ATT verwendet werden.

Ein ATT-Dialog ist nicht allein wegen Firebase Analytics erforderlich. Er wird
relevant, wenn die tatsächliche Nutzung unter Apples Tracking-Definition fällt.

Relevante Dateien: `shared/src/commonMain/kotlin/com/example/clubsrating/analytics/AnalyticsManager.kt`,
`application/App.kt` im selben Kotlin-Paketbaum, `androidApp/src/main/AndroidManifest.xml`
und `iosApp/iosApp/Info.plist`.

### Benachrichtigungen

Bei fehlendem Titel oder Nachrichtentext verwendet der Android-Dienst derzeit
einen leeren Text. Das gewünschte Verhalten für unvollständige Nachrichten muss
vor der Verteilung noch festgelegt und auf Geräten geprüft werden.
Teamevents und Favoriten-Pushs sind implementiert; Zustellung, Inhalt und Navigation
lassen sich aus dem Code allein nicht für alle App-Zustände bestätigen.
Kalender-Pushs enthalten im aktuellen Code den Mannschaftsnamen und öffnen nach
einem geprüften Mannschaftswechsel den zugehörigen Termin. Dafür müssen die neuen
Functions und App-Versionen bereitgestellt werden; bestehende Installationen
erhalten das neue Navigationsverhalten erst nach einem Update. Beim Antippen wird
die aktive Mitgliedschaft aktuell vom Server geprüft; ohne Internet oder nach dem
Ausscheiden wird ein Hinweis angezeigt und der Termin nicht automatisch geöffnet.

- [ ] Functions und Firestore-Regeln vor dem App-Update gemeinsam bereitstellen;
  die bisherigen Topic-Synchronisierungs-Functions werden dabei entfernt. Alte
  App-Versionen erzwingen die serverbestätigte Abmeldung noch nicht.
- [ ] Nach Bereitstellung Logout, erneutes Login, Kontowechsel, Offline-Abmeldung,
  Kontolöschung und Push auf Android und iOS praktisch prüfen.
- [ ] Bei extern widerrufenen oder gelöschten Sitzungen kann der Client den
  Geräteeintrag nicht mehr authentifiziert entfernen. Veraltete Zuordnungen und
  Kontowechsel nach diesem Ausnahmefall sind noch nicht zuverlässig abgesichert.
- [ ] Den separat betriebenen Favoriten-Collector aktualisieren und neu starten;
  ein Functions-Deployment aktualisiert diesen Prozess nicht.
- [ ] Bereits an FCM/APNs übergebene Nachrichten sind nicht zuverlässig rückrufbar;
  die maximale Wartezeit beim Anbieter beträgt für neue Pushs fünf Minuten.
- [ ] Verhalten bei unvollständigen Android-Push-Nachrichten festlegen und prüfen.
- [ ] Push-Berechtigung, Zustellung und Navigation bei geöffneter und geschlossener App auf beiden Plattformen testen.
- [ ] Kalender-Push mit zwei Mannschaften auf Android und iOS prüfen: laufende und
  geschlossene App, Mannschaftswechsel, abgelaufene Mitgliedschaft und gelöschter Termin.
- [ ] Produktive FCM-/APNs-Konfiguration und den externen Favoriten-Collector prüfen.

### Apple Privacy Manifest

Im geprüften Release-App-Bundle fehlt ein eigenes `PrivacyInfo.xcprivacy`.
Dieser Bundle-Befund stammt aus der Prüfung vom 2. November 2026;
Privacy-Manifeste der Abhängigkeiten waren damals vorhanden.
Die eigenen Required-Reason-APIs und diejenigen der KMP-Abhängigkeiten müssen
geprüft werden, insbesondere die persistente Settings-/UserDefaults-Nutzung.
SDK-Manifeste decken App-Code nicht automatisch ab.

- [ ] Verwendete Required-Reason-APIs und zulässige Gründe bestimmen.
- [ ] Erforderliche eigene Deklarationen im App-Bundle ergänzen.
- [ ] Den Privacy-Bericht des Archives und die App-Store-Upload-Prüfung auswerten.

Das ist ein potentieller Upload-Blocker, keine bestätigte Store-Ablehnung.

### EA-Daten, Grafiken und Marken

Die App nutzt EA-API-Daten und Divisionsgrafiken von EA. Die Herkunft der Grafiken
ist bereits im Projekt-README dokumentiert. Öffentlich erreichbare Dateien oder
Endpunkte sind kein Nachweis einer Nutzungslizenz.

- [ ] Bedingungen für die Nutzung und Weiterverarbeitung der EA-Daten prüfen.
- [ ] Rechte an eingebundenen Grafiken und Marken klären.
- [ ] Keine offizielle EA-Zugehörigkeit suggerieren.
- [ ] Herkunft und gegebenenfalls erforderliche Lizenzhinweise dokumentieren.

Die Prüfung hat keine abschließende rechtliche Bewertung ergeben.

### Inhalte von Nutzern

Kalenderereignisse und Bewertungen können als User-Generated Content eingeordnet
werden. Die genaue Einordnung und die vorhandenen Schutzmaßnahmen bleiben offen.
Sportliche Leistungsbewertungen sind nicht automatisch verboten.

- [ ] Möglichkeiten zum Melden von Missbrauch und problematischen Inhalten prüfen.
- [ ] Moderation und rechtzeitige Bearbeitung von Meldungen vorsehen.
- [ ] Sperren missbräuchlicher Nutzer ermöglichen, soweit für die Funktionen erforderlich.
- [ ] Erreichbare Support-Kontaktdaten veröffentlichen.
- [ ] Schutz vor Belästigung und missbräuchlicher Bewertung berücksichtigen.

## Voraussetzungen in Play Console und App Store Connect

Diese Punkte sind aus dem Repository nicht als erledigt oder fehlend feststellbar.

| Bereich | Voraussetzung |
|---|---|
| Entwicklerkonten | Verifiziertes Google-Play-Konto und gültige Apple-Developer-Mitgliedschaft; erforderliche Verträge und Kontaktangaben. |
| EU-Veröffentlichung | Erforderliche Händler-/Nicht-Händler-Angaben und gegebenenfalls verifizierte Kontaktinformationen. |
| Store-Eintrag | Beschreibung, Screenshots, Icons, Support- und Datenschutz-URLs sowie passende Kategorien. |
| Altersfreigabe | Altersbewertung und Zielgruppe korrekt angeben; Anforderungen bei Ausrichtung auf Kinder gesondert prüfen. |
| Google Data Safety | Erhebung, Zwecke, Weitergabe und Löschmöglichkeiten passend zum tatsächlichen App- und SDK-Verhalten deklarieren. |
| Apple App Privacy | Datentypen, Verknüpfung mit Nutzern und gegebenenfalls Tracking korrekt deklarieren. |
| Reviewer-Zugang | Funktionierende Zugangsdaten beziehungsweise ein geeigneter Demomodus und verständliche Review-Hinweise. |
| iOS-Exportangaben | Verschlüsselungs-/Export-Compliance-Fragen passend zu den verwendeten Technologien beantworten. |
| Versionsverwaltung | Eindeutige Android-Versionscodes und iOS-Buildnummern für die Uploads. |

Die App verarbeitet unter anderem E-Mail-Adressen, Spieleridentitäten, Sessions,
Push-Token und optional Nutzungsereignisse. Eine pauschale Angabe
"Keine Daten erhoben" passt dazu nicht. Die konkreten Datendeklarationen müssen
auch die nativen SDKs und das Backend berücksichtigen.
Rein lokale Einstellungen sind nicht automatisch eine Datenerhebung.

### Google-Testpflicht

Für persönliche Google-Play-Konten, die nach dem 13. November 2023 erstellt wurden,
verlangt Google mindestens 12 Tester, die durchgehend 14 Tage für einen
geschlossenen Test angemeldet sind. Danach muss Produktionszugang beantragt werden.
Ob diese Voraussetzung für das verwendete Entwicklerkonto gilt und erfüllt ist,
muss in Play Console geprüft werden.

### Backend und Gerätequalität

- [ ] Firebase, Registrierung und Login im Release-End-to-End prüfen.
- [ ] EA-403-Fehler und Netzwerkausfälle abfangen, ohne zentrale Funktionen unbenutzbar zu machen.
- [ ] Auf realen Android-Geräten und iPhones testen, auf iPads bei entsprechender Gerätefreigabe.
- [ ] Große Schrift, unterstützte Ausrichtungen und verschiedene Bildschirmgrößen prüfen.
- [ ] Push-Ablehnung und späteren Widerruf berücksichtigen.
- [ ] Release-Verhalten getrennt vom Debug-Demomodus prüfen.

## Reihenfolge bis zur Einreichung

1. Offene Push-Ausnahmefälle und das Verhalten bei unvollständigen Nachrichten klären; produktives Backend, Registrierungsschalter und Testzugänge prüfen.
2. Geschlossene Beta mit aktuellen Release-Builds durchführen und die zentralen Abläufe auf Android und iOS testen.
3. Datenschutzerklärung und externen Löschweg fertigstellen; Kontolöschung und Analytics-End-to-End prüfen.
4. Reviewer-Zugänge, Apple-Privacy-Deklarationen, Distribution-Signierung und Upload validieren.
5. EA-Nutzungsrechte, Anforderungen an nutzergenerierte Inhalte und Store-Angaben klären.
6. Gegebenenfalls den vorgeschriebenen Google-Test abschließen und nach erneuter Release-Prüfung einreichen.

## Grenzen des automatisierten Policy-Berichts

Der bei der früheren Prüfung vom 2. November 2026 erzeugte Policy-Bericht liegt unter
`.scratch/play_policy_insights_6e000353-13b2-4ea6-8215-d6511ce3d05c/compliance_report.md`.
Er ist ein lokales Prüfartefakt und keine Voraussetzung für diese Dokumentation.

Die Store-Abfrage des Scanners verwendete den Namen des Root-Node-Pakets
`ofcapp-migration` statt der Android-App-ID `com.safakcelik.ctrapp`.
Daraus lässt sich kein tatsächlicher Veröffentlichungsstatus ableiten.
Die vorgeschlagenen Data-Safety-Deklarationen sind nicht ungeprüft zu übernehmen.
Diese Prüfung ist keine Rechtsberatung oder Garantie einer Store-Freigabe.

## Offizielle Quellen

- [Google Play: Target-API-Anforderungen](https://developer.android.com/google/play/requirements/target-sdk)
- [Google Play: Kontolöschung](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en)
- [Google Play: Testpflicht für neue persönliche Konten](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- [Android: Unterstützung von 16-KB-Speicherseiten](https://developer.android.com/guide/practices/page-sizes)
- [Apple: App Store Review Guidelines, insbesondere 1.2, 5.1.1 und 5.2](https://developer.apple.com/app-store/review/guidelines/)

Die Store-Regeln können sich ändern. Fristen und Anforderungen vor jeder
Veröffentlichung erneut anhand dieser Quellen und der jeweiligen Console prüfen.

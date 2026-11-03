# Veröffentlichung im Google Play Store und Apple App Store

Stand der Prüfung: 2. November 2026.

Die App lässt sich für beide Plattformen als Release bauen. Vor einer öffentlichen
Veröffentlichung sind Datenschutz, Kontolöschung und der Reviewer-Zugang zu klären.
Eine erfolgreiche Erstellung der App garantiert keine Store-Freigabe.
Die Prüfung umfasst den Repository-Code und lokale Build-Artefakte. Angaben in
Play Console und App Store Connect, die tatsächlich deployten Backend-Dienste und
die rechtliche Zulässigkeit wurden nicht abschließend überprüft.

## Technische Voraussetzungen und aktueller Stand

| Voraussetzung | Befund | Noch offen |
|---|---|---|
| Android-Target | `targetSdk = 36` erfüllt die am Prüftag geltende Play-Anforderung. `compileSdk = 37`, `minSdk = 33`. | Vor jeder Einreichung die aktuelle Target-API-Vorgabe prüfen. |
| Android-Release | Das Release-AAB wurde erfolgreich gebaut und seine Signatur geprüft. | Zuordnung des Schlüssels zur Play-App, Play App Signing und Upload prüfen. |
| iOS-Release | Die Release-Konfiguration wurde für ein generisches iOS-Gerät ohne Signierung erfolgreich gebaut. Deployment Target ist iOS 18.2. | Distribution-Signierung, Provisioning, Archive und Upload in App Store Connect prüfen. |
| Android-Berechtigungen | Im App-Manifest stehen Internet, Netzwerkstatus und Benachrichtigungen. Keine auffälligen sensiblen Berechtigungen in diesem Manifest. | Das zusammengeführte Release-Manifest und das Verhalten bei verweigerten Benachrichtigungen prüfen. |
| Native Android-Bibliotheken | Die enthaltenen arm64- und x86_64-Bibliotheken haben mindestens 16-KB-ELF-Ausrichtung. | Paket-Ausrichtung und Laufzeit auf einem 16-KB-Gerät prüfen. Die ELF-Prüfung allein bestätigt nicht die gesamte Kompatibilität. |
| Analytics-Auswahl | Zustimmung, Ablehnung und nachträgliches Umschalten sind vorhanden. | Die native Firebase-Erfassung vollständig an diese Auswahl koppeln und das Verhalten überprüfen. |
| iOS-Push | Ein Production-Push-Entitlement ist vorhanden. | APNs-Konfiguration und Push mit einer signierten Release-App prüfen. |
| iOS-SDK-Datenschutz | Das gebaute App-Bundle enthält Privacy-Manifeste zahlreicher Firebase- und weiterer SDK-Abhängigkeiten. | Die eigenen Required-Reason-API-Deklarationen prüfen. |
| Geräteunterstützung | Android ab API 33 und iOS ab 18.2 sind konfiguriert. | Diese Mindestversionen begrenzen die Reichweite, sind für sich genommen aber kein Store-Blocker. |

Der Android-Build meldete zusätzlich Kotlin-Metadaten-Inkompatibilitäten im
Lint-Schritt, lief aber erfolgreich durch. Die Kompatibilität der Build-/Lint-Werkzeuge
sollte bereinigt werden; der Befund ist kein nachgewiesener Upload-Blocker.

### Befehle für die Release-Prüfung

Android-Bundle ohne automatische Erhöhung des Versionscodes:

```shell
./gradlew :androidApp:bundleRelease -PAUTO_INCREMENT_VERSION=false
```

Das Bundle liegt unter
`androidApp/build/outputs/bundle/release/androidApp-release.aab`.
Die Signing-Konfiguration befindet sich in `androidApp/build.gradle.kts`.
Signing-Zugangsdaten gehören nicht ins Repository.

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
Veröffentlichung geeignet. Insbesondere fehlen konkrete Angaben zum Verantwortlichen
und zur Kontaktadresse, zum SMTP-Anbieter, zu Speicher-/Löschfristen, zu
Drittlandübermittlungen und zur tatsächlichen automatischen Firebase-Analytics-
Erhebung. iOS-Push-Token-Verarbeitung und die Löschung anonymer Firebase-Auth-
Kennungen müssen ebenfalls anhand der produktiven Konfiguration geklärt werden.
Eine rechtliche Prüfung ist vor Veröffentlichung erforderlich.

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

Relevante Dateien sind `presentation/onboarding/googleanalytics/PrivacyConsentScreen.kt`
und `presentation/settings/SettingsScreen.kt` sowie
`presentation/privacy/PrivacyPolicyLink.kt` unter
`shared/src/commonMain/kotlin/com/example/ofcapp/`; Hosting und Seitentext liegen in
`firebase.json` und `privacy-site/datenschutz/index.html`.

### Kontolöschung

Der geprüfte Settings-/Login-Fluss bietet Logout. `FirebaseLoginRepository.logout()`
löscht das Dokument in `app_sessions`, aber nicht die Firebase-Auth-Identität oder
sämtliche zugehörigen Nutzerdaten. Eine vollständige Löschfunktion ist damit nicht
nachgewiesen.

Wegen Teamregistrierung und Nutzeridentitäten sollte die App bei der
Release-Vorbereitung als von der Kontolöschpflicht betroffen behandelt werden.
Anonymes Firebase Auth bedeutet nicht, dass sämtliche verarbeiteten Daten anonym sind.

- [ ] Einen klar bezeichneten, leicht erreichbaren Löschweg innerhalb der App anbieten.
- [ ] Für Google Play zusätzlich einen extern erreichbaren Web-Löschweg bereitstellen.
- [ ] Firebase-Auth-Identität und zugehörige personenbezogene Backend-Daten berücksichtigen.
- [ ] Gemeinsame Teamdaten und Daten anderer Nutzer vor unbeabsichtigtem Löschen schützen.
- [ ] Notwendige Aufbewahrung und erwartete Bearbeitungsdauer transparent erklären.
- [ ] Logout und Kontolöschung als unterschiedliche Aktionen beibehalten.

Relevante Implementierung:
`shared/src/commonMain/kotlin/com/example/ofcapp/auth/LoginRepository.kt`.

### Login und persönliche Passwörter

Der Host kennt derzeit die App-PINs seiner Teamkollegen und kann sich damit als
Mitspieler anmelden, beispielsweise um unter deren Namen abzustimmen.
Die untersuchten Zugangsdaten sind app-eigene PINs; eine Nutzung von
EA-Kontopasswörtern ist damit nicht belegt.

Die zusätzliche Login-Prüfung hat folgende Sicherheitsprobleme im Repository
festgestellt. Produktive Firestore-Rules und externe Deployment-Zugriffssperren
wurden nicht live geprüft.

| Problem | Relevante Dateien | Erforderliche Änderung |
|---|---|---|
| Die PIN wird nur im Client geprüft. Clientbeschreibbare Session-Felder für Spieleridentität, Club und Host-Rolle dienen anschließend der Autorisierung. | `auth/LoginRepository.kt`, `firestore.rules` | Identität und Berechtigungen serverseitig prüfen und vergeben; diese Felder dürfen nicht frei vom Client gesetzt werden. |
| Automatische PINs sind aus Spielernamen ableitbar; Passwort-Overrides werden vor dem Login über Remote Config ausgeliefert. | `auth/PlayerDirectory.kt`, `config/AppConfigService.kt` | Zufällige Einmalcodes verwenden und persönliche Login-Geheimnisse nicht an andere Nutzer ausliefern. |
| Die Registrierung kann vorhandene Club-/Host-Zuordnungen ohne Berechtigungsprüfung im Anwendungscode überschreiben. | `functions/index.js` | Bestehende Clubs vor unberechtigten Änderungen schützen und Host-Änderungen serverseitig autorisieren. |

Die Kotlin-Pfade in dieser Tabelle liegen unter
`shared/src/commonMain/kotlin/com/example/ofcapp/`.
Eine stärkere Passwortregel oder das Ausblenden der Host-Passwortübersicht allein
behebt diese Berechtigungslücken nicht.

#### Geplanter Aktivierungsablauf

Status: geplant, noch nicht implementiert.

1. Der Host erhält pro Spieler einen zufälligen, zeitlich begrenzten Einmalcode.
2. Der Spieler löst den Code ein und muss vor dem Zugriff auf Teamfunktionen ein
   eigenes persönliches Passwort vergeben.
3. Das Backend bindet den Spieler an eine verifizierte Benutzeridentität und
   macht den Einmalcode atomar ungültig. Derselbe Code darf nicht mehrfach oder
   gleichzeitig für unterschiedliche Konten eingelöst werden.
4. Künftige Anmeldungen verwenden das persönliche Passwort. Der Host kann es
   weder einsehen noch über die bisherige Passwortübersicht abrufen.

Für das persönliche Passwort ist folgende Regel vorgesehen:

- Mindestens 8 Zeichen.
- Mindestens eine Zahl.
- Mindestens ein Sonderzeichen.

Die App zeigt diese Anforderungen und Eingabefehler an. Das Backend muss die
Regel verbindlich durchsetzen und das Passwort ausschließlich serverseitig prüfen.
Passwörter müssen mit einem geeigneten Passwort-Hashverfahren gespeichert werden;
Klartextspeicherung und Auslieferung über Remote Config sind ausgeschlossen.
Login- und Einmalcode-Versuche müssen serverseitig begrenzt werden.

#### Wiederherstellung und verbleibendes Risiko

Der Host soll Einladungen oder einen Reset anstoßen können, ohne ein bereits
aktiviertes Spielerkonto unbemerkt zu übernehmen. Der sichere Ablauf für
Passwortverlust ist noch festzulegen.

Solange der Host den Einmalcode besitzt, kann er ihn vor dem Spieler selbst
einlösen. Soll auch diese Erstaktivierung durch den Host verhindert werden, ist
zusätzlich eine Bestätigung über einen vom Spieler kontrollierten Kanal
erforderlich, beispielsweise ein E-Mail-Link. Diese Zusatzbestätigung ist noch
keine festgelegte Implementierungsentscheidung.

- [ ] Serverseitige Authentifizierung und nicht clientbeschreibbare Spieler-/Host-Zuordnung umsetzen.
- [ ] Unberechtigte Änderungen an bestehenden Clubs in der Registrierung verhindern.
- [ ] Zufällige, ablaufende Einmalcodes und atomare Einlösung implementieren.
- [ ] Persönliche Passwörter mit der festgelegten Regel in App und Backend validieren.
- [ ] Sichere Passwort-Hashes und serverseitige Begrenzung von Fehlversuchen sicherstellen.
- [ ] Die bisherige Auslieferung persönlicher Zugangsdaten an Hosts und über Remote Config entfernen.
- [ ] Wiederherstellung sowie Schutz vor Übernahme bei Erstaktivierung festlegen.

Kontolöschung und Datenschutz bleiben auch nach dieser Login-Umstellung erforderlich.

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

`AnalyticsManager.setTrackingEnabled()` steuert die selbst ausgelösten Events.
Diese Sperre deaktiviert für sich genommen nicht die automatische Erfassung des
nativen Firebase-Analytics-SDKs. Eine vollständige Abschaltung wurde nicht bestätigt.

- [ ] Automatische Analytics-Erfassung vor Zustimmung deaktivieren.
- [ ] Zustimmung und Widerruf auch auf SDK-Ebene anwenden.
- [ ] Erststart, Ablehnung, Zustimmung, Widerruf und Neustart überprüfen.
- [ ] Den Begriff "anonymisiert" nur verwenden, wenn er das tatsächliche Verhalten korrekt beschreibt.
- [ ] Prüfen, ob Werbeidentifikatoren oder Tracking im Sinne von Apples ATT verwendet werden.

Ein ATT-Dialog ist nicht allein wegen Firebase Analytics erforderlich. Er wird
relevant, wenn die tatsächliche Nutzung unter Apples Tracking-Definition fällt.

Relevante Datei:
`shared/src/commonMain/kotlin/com/example/ofcapp/analytics/AnalyticsManager.kt`.

### Apple Privacy Manifest

Im geprüften Release-App-Bundle fehlt ein eigenes `PrivacyInfo.xcprivacy`.
Privacy-Manifeste der Abhängigkeiten sind vorhanden.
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

1. Datenschutzseite veröffentlichen, Kontolöschung bereitstellen und die serverseitigen Login-/Berechtigungslücken schließen.
2. Analytics-Steuerung auf SDK-Ebene überprüfen und Reviewer-Zugänge einrichten.
3. Apple-Privacy-Deklarationen, Distribution-Signierung und Upload validieren.
4. EA-Nutzungsrechte und Anforderungen an nutzergenerierte Inhalte klären.
5. Store-Angaben und gegebenenfalls den geschlossenen Google-Test abschließen.
6. Release-End-to-End auf Geräten prüfen und anschließend zur Review einreichen.

## Grenzen des automatisierten Policy-Berichts

Der am Prüftag erzeugte Policy-Bericht liegt unter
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

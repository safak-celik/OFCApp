# App Check: Einrichtung, Betrieb und Stolperfallen

Stand: 18.12.2026. Projekt `ofcapp` (Produktion). Das Testprojekt `ofcapp-debug` erzwingt App Check nicht.

## Was erzwungen wird
| Dienst | Stand | Wo gesteuert |
|---|---|---|
| Cloud Functions (Callables) | erzwungen | Umgebungsvariable `APP_CHECK_ENFORCED=true`, gelesen in `functions/index.js` (`CALLABLE_OPTIONS`) |
| Cloud Firestore | erzwungen | Firebase Console → App Check → APIs → Cloud Firestore |
| Authentication | nur Monitoring | Absichtlich nicht erzwungen, sonst könnten sich Nutzer nicht anmelden |

Admin-Zugriffe (Skripte in `functions/test-env/`, Cloud Functions selbst, Konsole) laufen am App Check vorbei.

## Anbieter pro Plattform
- **Android Release:** Play Integrity. Debug- und Staging-Builds: Debug-Verfahren (`androidApp/src/{debug,release,staging}/.../appcheck/AppCheckProviders.kt`).
- **iOS Release:** App Attest (`iosApp/iosApp/AppCheck.swift`), Berechtigung `appattest-environment = production` in `iosAppRelease.entitlements`. Debug-Builds: Debug-Verfahren (`development`).
- Callables laufen über Ktor, der Token wird als Header `X-Firebase-AppCheck` mitgeschickt (`FirebaseCallableClient`). Firestore und Auth hängen ihn selbst an.

## Einrichtung Android (einmalig, erledigt)
1. Play Integrity API im Google-Cloud-Projekt `ofcapp` aktivieren (`playintegrity.googleapis.com`).
2. Play Console → App → „Mit Google Play geschützt“ → Play Integrity API → Cloud-Projekt `ofcapp` (Projektnummer 1977106101) verknüpfen.
3. Firebase → App Check → Apps → Android → Play Integrity registrieren. Fingerabdrücke (SHA-256) eintragen: **App-Signaturschlüssel von Google** und Upload-Schlüssel. Der App-Signaturschlüssel steht in der Play Console unter „App-Signatur“.
4. Für die Google-Anmeldung zusätzlich den **SHA-1 und SHA-256 des App-Signaturschlüssels** in Firebase (Projekteinstellungen → Deine Apps → Android) eintragen. Firebase legt daraus den OAuth-Client an. Danach `androidApp/google-services.json` aktualisieren.
5. Einstellungen in der Registrierung (Voreinstellungen): `PLAY_RECOGNIZED` erforderlich, `LICENSED` nicht erforderlich, Geräteintegrität nicht explizit geprüft, Token-Gültigkeit je nach Einstellung (Voreinstellung 1 Stunde, in der Registrierung änderbar).

Wichtig: Ein Build, der nicht aus Google Play installiert wurde (zum Beispiel direkt installierte Release-APK), besteht Play Integrity nicht.

## Einrichtung iOS
App Attest in Firebase → App Check → Apps → iOS registrieren. Die App-Attest-Berechtigung muss im Provisioning-Profil stehen.

## Erzwingen: Reihenfolge
1. Metriken ansehen (Firebase → App Check → APIs). Für Functions gibt es dort keine Zahlen; stattdessen die Log-Meldung `Callable without valid App Check token` in Cloud Logging zählen.
2. Debug-Tokens der eigenen Entwicklungsgeräte eintragen (siehe unten).
3. **Functions:** Datei `functions/.env.ofcapp` mit der Zeile `APP_CHECK_ENFORCED=true` anlegen und `cd functions && npm run deploy` ausführen.
4. **Firestore:** in der Console auf „Erzwingen“ stellen.
5. Prüfen: Ein Aufruf ohne Token muss mit HTTP 401 abgelehnt werden, die Play-Version und ein Debug-Build müssen weiter funktionieren.

### Stolperfalle: `functions/.env.ofcapp` liegt nur lokal
Die Datei steht in `.gitignore` und ist nicht im Repository. **Wer die Funktionen von einem Rechner ohne diese Datei deployt, schaltet das Erzwingen bei den Funktionen stillschweigend wieder aus.** Der CI-Workflow (`.github/workflows/firebase.yml`) deployt nichts. Nach jedem Deploy kurz prüfen:
`curl -s -o /dev/null -w "%{http_code}\n" -X POST -H "Content-Type: application/json" -d '{"data":{"code":"AAAAAAAAAA"}}' https://us-central1-ofcapp.cloudfunctions.net/previewTeamInvitation` muss `401` liefern.

## Debug-Tokens
- Debug-Builds (Emulator, Android Studio, Xcode) erzeugen beim ersten Start einen Token **pro Installation**. Er steht im Logcat (`Firebase App Check debug token: …`) beziehungsweise in der Xcode-Konsole.
- Eintragen: Firebase Console → App Check → Apps → App → Menü (⋮) → Debug-Tokens verwalten, oder
  `firebase appcheck:debugtokens:create <Token> --project ofcapp --app <App-ID> --display-name "<Name>"`.
- Ein neuer Emulator, eine Neuinstallation oder „Clear Storage“ erzeugt einen **neuen** Token. Cold Boot allein ändert ihn nicht.
- Erst **nach dem Erzwingen** sind sie nötig. Der Android-Debug-Build (`com.safakcelik.ctrapp`) und iOS aus Xcode sprechen mit `ofcapp`, der Staging-Build (`.test`) mit `ofcapp-debug`.
- Tokens sind Geheimnisse: nicht ins Repository, nicht in Tickets oder Chats. Nicht mehr benötigte löschen (`firebase appcheck:debugtokens:delete <Token-ID> --app <App-ID> --project ofcapp`, die ID ist der letzte Teil des Ressourcennamens aus `debugtokens:list`).
- Stand 18.12.2026: ein Android-Token („Android Studio Emulator“), für iOS keiner.

## Zurücknehmen
- **Functions:** `functions/.env.ofcapp` entfernen oder auf `false` setzen, dann `npm run deploy`.
- **Firestore:** App Check → APIs → Cloud Firestore → „Nicht erzwingen“ (wirkt schnell).

## Play-Integrity-Kontingent
Standard 10.000 Prüfungen pro Tag (Play Console → „Mit Google Play geschützt“ → Play Integrity API → „Kontingent erhöhen“). Eine längere Token-Gültigkeit (zum Beispiel 1 Tag statt 1 Stunde) verringert die Zahl der Prüfungen.

## Zugehörige Schutzmaßnahmen
- **API-Schlüssel** (Google Cloud → APIs & Dienste → Anmeldedaten): Der Android-Schlüssel ist auf `com.safakcelik.ctrapp` mit den SHA-1 von Play-Signatur, Upload- und Debug-Schlüssel beschränkt, der iOS-Schlüssel auf die Bundle-ID `com.safak-celik.ofcapp.OFCApp`. Kommt ein weiterer Signaturschlüssel dazu (zum Beispiel CI), muss sein SHA-1 beim Android-Schlüssel ergänzt werden. Das schützt nur vor Zufalls- und Massennutzung, nicht vor gezielten Angreifern.
- **Firestore:** Löschschutz, Point-in-Time-Recovery (7 Tage) und ein täglicher Backup-Zeitplan (7 Tage Aufbewahrung) sind eingeschaltet.

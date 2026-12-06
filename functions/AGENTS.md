# Firebase Functions

- Dieses Verzeichnis ist ein eigenständiges Node.js-Paket; die Laufzeit ist Node.js 22.
- Firebase-Trigger und Runtime-Wiring liegen in `index.js`. Fachliche Logik, die unabhängig testbar ist, in kleine Module auslagern und mit Node-Test-Runner-Tests absichern.
- Firestore-Pfade, Session-Mitgliedschaft und Host-Autorisierung müssen mit `firestore.rules` und den Client-Konventionen in der Root-`AGENTS.md` übereinstimmen.
- Produktions- und Emulator-Verhalten getrennt halten. Integrationstests ausschließlich über den lokalen Firebase Emulator (`npm run test:integration`) ausführen.
- Keine Secrets, Tokens oder Inhalte aus `.env` in Quellcode, Logs oder Commits übernehmen.
- Vor Änderungen `npm run lint` und `npm test` ausführen; Deployments bleiben ein separater, expliziter Schritt.

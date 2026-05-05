# ✅ Otis Pro Clubs Migration - Checkliste

Befolge diese Schritte in Ordnung für erfolgreiche Migration:

## 🔐 Phase 1: Vorbereitung (5 min)

- [ ] Firestore Backup erstellen
  - Firebase Console → Firestore → Backup erstellen (sicherheitshalber)
  
- [ ] Service Account Key herunterladen
  - Firebase Console → Projekteinstellungen → Servicekonten → Neuer privater Schlüssel
  - Speichern als: `serviceAccountKey.json` im Projekt-Root
  
- [ ] npm Dependencies installieren
  ```bash
  cd /Users/sce/AndroidStudioProjects/OFCApp
  npm install
  ```
  - Bestätigung: `added 1 package`

---

## 📦 Phase 2: Migration (2 min)

- [ ] Migrations-Script durchführen
  ```bash
  npm run migrate
  ```
  - ✅ Bestätigung: "Migration erfolgreich abgeschlossen!"
  
- [ ] Ausgabe überprüfen
  - Sollte zeigen: `Found X Dokumente` für jede Collection
  - Sollte zeigen: Validierung bestanden (alle ✅)

---

## 🧪 Phase 3: Testen in der App (20 min)

- [ ] App neu starten
  - Android Studio: `Ctrl+K` + `Ctrl+R` (Full Rebuild)
  - Oder: App killing + neu starten

- [ ] Login-Test
  - [ ] Als Host einloggen
  - [ ] Team: **Otis Pro Clubs** auswählen
  - [ ] Sollte ohne Fehler durchlaufen

- [ ] SummaryScreen Test
  - [ ] Navigiere zu Umfragen → Auswertung
  - [ ] Sollten **alle alten Umfragen** sichtbar sein
  - [ ] Durchschnittliche Bewertungen korrekt?

- [ ] Spieler-Details Test
  - [ ] Klick auf einen beliebigen Spieler
  - [ ] POTD-Titel Count sollte **korrekt** sein
  - [ ] Individuelle Bewertungen geladen?

- [ ] Host-Funktionen Test
  - [ ] "Umfrage starten" Button
  - [ ] Neue Umfrage erstellen mit Spieler-Auswahl
  - [ ] Teilnehmern Punkte geben
  - [ ] Umfrage starten/beenden

- [ ] Firebase Console Spot-Check
  - Firestore → Collections
  - [ ] `clubs/otis_pro_clubs/poll_rounds/` existiert?
  - [ ] Neue Umfrage dort gespeichert?
  - [ ] Alte globale `poll_rounds/` hat alte Daten?

- [ ] Team Schalke Test (zur Sicherheit)
  - [ ] Wechsel zu FC Schalke 04
  - [ ] Umfrage starten/testen
  - [ ] Sollte unter `clubs/fc_schalke_24/poll_rounds/` landen

---

## 🗑️ Phase 4: Cleanup (2 min, nach erfolgreichem Test!)

⚠️ **NUR wenn Phase 3 alle Tests grün ✅ bestanden haben!**

- [ ] Legacy Daten Cleanup
  ```bash
  npm run cleanup
  ```
  - Prompt beantwortet: `DELETE` (exakt tippen)
  - ✅ Bestätigung: "Cleanup abgeschlossen!"

- [ ] Verify Cleanup
  - Firebase Console → Collections
  - [ ] `poll_rounds` ist jetzt LEER (oder weg)
  - [ ] `potd_rounds` ist jetzt LEER (oder weg)
  - [ ] `clubs/otis_pro_clubs/poll_rounds/` hat alte Daten!

---

## 🔒 Phase 5: Aufräumen & Sichern (3 min)

- [ ] Service Account Key löschen (Sicherheit)
  ```bash
  rm serviceAccountKey.json
  ```

- [ ] Migration-Scripts optional löschen
  ```bash
  rm migrate-otis-data.js cleanup-legacy-otis-data.js package.json
  ```
  (Oder als Reference behalten)

- [ ] Git Status überprüfen
  ```bash
  git status
  ```
  - [ ] Sollte `serviceAccountKey.json` NICHT zeigen (.gitignore wirkt)
  - [ ] Keine sensitiven Dateien staged?

---

## 🎉 Phase 6: Finale Tests (10 min)

Nach mehreren Stunden/einem Tag:

- [ ] Erneut App neustarten
  - Sollte alle Otis-Daten noch laden
  - Keine PERMISSION_DENIED Fehler mehr?
  
- [ ] Neue Umfrage starten
  - Sollte sofort unter `clubs/otis_pro_clubs/...` landen

- [ ] Player-Stats App-weit überprüfen
  - OtisProClubStatsScreen: Alle Spieler-Statistiken korrekt?
  - OtisProClubPlayerDetailScreen: Alle Details vorhanden?

---

## 📊 Zusammenfassung nach Migration

| Komponente | Vorher | Nachher |
|------------|--------|---------|
| Poll-Daten | `poll_rounds/` + `clubs/otis_pro_clubs/poll_rounds/` | NUR `clubs/otis_pro_clubs/poll_rounds/` |
| POTD-Gewinner | `potd_winners/` + `clubs/otis_pro_clubs/potd_winners/` | NUR `clubs/otis_pro_clubs/potd_winners/` |
| App-Code | Legacy-Fallback aktiv | Legacy-Fallback nicht mehr nötig* |
| Firestore-Rules | Legacy-Rules + Club-Rules | NUR Club-Rules* |

*Optional: Legacy-Code/Rules können später entfernt werden (MIGRATION_GUIDE.md)

---

## 🆘 Falls etwas schiefgeht

| Problem | Lösung |
|---------|--------|
| "Service Account Key nicht gefunden" | Stelle sicher `serviceAccountKey.json` existiert im Root |
| Script friert ein | Normalerweise 30-60 Sekunden für Migration. Warte ab. |
| App zeigt alte Daten nicht mehr | Cleanup rückgängig machen? Firestore aus Backup wiederherstellen → retry |
| Permissions-Fehler | Service Account braucht Editor Role in Google Cloud IAM |
| Unterschiedliche Dok-Count | Überprüfe Firebase Console auf Daten in beiden Pfaden |

Siehe auch: `MIGRATION_GUIDE.md` → Troubleshooting

---

## 💾 Wichtige Dateien nach Migration

Behalte diese Dateien (als Referenz):
- `MIGRATION_GUIDE.md` - Detaillierte Dokumentation
- `MIGRATION_QUICKSTART.md` - Schnelle Zusammenfassung
- `.gitignore` - Aktualisiert mit `serviceAccountKey.json`

Optional löschen:
- `migrate-otis-data.js` - Nach erfolgreichem Cleanup nicht mehr nötig
- `cleanup-legacy-otis-data.js` - Nach erfolgreichem Cleanup nicht mehr nötig
- `package.json` - Nur für diese Migration nötig (oder Node-Dependencies remove: `npm uninstall firebase-admin`)

---

✅ **Fertig!** Die Otis Pro Clubs Daten sind jetzt clean im neuen Schema migriert!


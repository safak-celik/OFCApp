# 🔄 Otis Pro Clubs Daten-Migration

## Überblick

Dieses Script migriert alle Otis Pro Clubs Auswertungsdaten von den **alten globalen Pfaden** zu den **neuen club-namespaced Pfaden** in Firestore.

### Was wird migriert?

| Quelle | Ziel |
|--------|------|
| `poll_rounds/*` | `clubs/otis_pro_clubs/poll_rounds/*` |
| `poll_summaries/*` | `clubs/otis_pro_clubs/poll_summaries/*` |
| `potd_rounds/*` | `clubs/otis_pro_clubs/potd_rounds/*` |
| `potd_winners/*` | `clubs/otis_pro_clubs/potd_winners/*` |
| `potd_state/*` | `clubs/otis_pro_clubs/potd_state/*` |

Alle **Subcollections** (z.B. `user_ratings`, `user_votes`) werden ebenfalls migriert.

---

## Vorbereitung

### 1. Firebase Service Account Key herunterladen

1. Gehe zur [Firebase Console](https://console.firebase.google.com)
2. Wähle Projekt **ofcapp**
3. Gehe zu **Projekteinstellungen** → **Servicekonten**
4. Klick auf **Neuer privater Schlüssel erstellen**
5. Die Datei `serviceAccountKey.json` wird heruntergeladen

### 2. Service Account Key in das Projekt kopieren

```bash
# Kopieren ins Projekt-Root
cp ~/Downloads/serviceAccountKey.json /Users/sce/AndroidStudioProjects/OFCApp/serviceAccountKey.json
```

### 3. Firebase Admin SDK installieren

```bash
cd /Users/sce/AndroidStudioProjects/OFCApp
npm install firebase-admin
```

---

## Migration durchführen

### Schritt 1: Vorschau (Trockentest)

Das Script migriert standardmäßig die Daten, **löscht aber die alten Daten nicht**. So kannst du erst testen:

```bash
node migrate-otis-data.js
```

**Output Beispiel:**
```
🚀 Starte Otis Pro Clubs Daten-Migration...

📦 Migriere poll_rounds -> clubs/otis_pro_clubs/poll_rounds
   Found 5 Dokumente
   ✅ Migriert: 5 Dokumente, 42 Subcollection-Einträge

📦 Migriere poll_summaries -> clubs/otis_pro_clubs/poll_summaries
   Found 5 Dokumente
   ✅ Migriert: 5 Dokumente, 0 Subcollection-Einträge

...

✅ Migration erfolgreich abgeschlossen!

Nächste Schritte:
1. App neu starten und testen
2. Nach erfolgreichen Tests: Alte Daten manuell löschen
```

### Schritt 2: App testen

Nach dem Script:

1. **App neu starten** (Flutter/Android Studio)
2. **Otis Pro Clubs Team wählen** (Login Screen)
3. **SummaryScreen öffnen** → Alle Auswertungen sollten da sein
4. **Spieler-Details** → Alle POTD-Titel sollten korrekt sein
5. **Host-Funktionen testen** → Neue Umfragen sollten unter `clubs/otis_pro_clubs/*` gespeichert werden

### Schritt 3: Alte Daten löschen (nach erfolgreichen Tests)

Wenn alles funktioniert, bearbeite das Script und uncomment die `deleteOldData()` Zeile:

```javascript
// Uncomment die nächste Zeile zur automatischen Löschung:
await deleteOldData();  // <-- Kommentar entfernen
```

Dann erneut ausführen:

```bash
node migrate-otis-data.js
```

Das Script wird dann:
1. ✅ Daten migrieren
2. ✅ Validieren
3. 🗑️ Alte globale Collections löschen

---

## Validierung

Das Script validiert automatisch, dass alle Daten korrekt migriert wurden:

```
🔍 Validiere Migration...
   ✅ poll_rounds: 5 → clubs/otis_pro_clubs/poll_rounds: 5
   ✅ poll_summaries: 5 → clubs/otis_pro_clubs/poll_summaries: 5
   ✅ potd_rounds: 2 → clubs/otis_pro_clubs/potd_rounds: 2
   ✅ potd_winners: 2 → clubs/otis_pro_clubs/potd_winners: 2
   ✅ potd_state: 1 → clubs/otis_pro_clubs/potd_state: 1
```

---

## Firestore Rules nach Migration

Nach erfolgreicher Migration können die **Legacy-Read-Regeln** aus `firestore.rules` entfernt werden:

**Vorher:** (jetzt aktiv)
```firebase_rules
// Legacy root-level collections (für Otis Pro Clubs alte Daten)
match /poll_rounds/{pollId} {
  allow read: if request.auth != null;
  ...
}
```

**Nachher:** (nach Cleanup möglich)
```firebase_rules
// Legacy-Regeln entfernt - alle Daten sind jetzt unter clubs/{clubId}/*
```

Ebenso können die **Legacy-Read-Funktionen** in den Use Cases entfernt werden:
- `loadRatingDocumentsFrom(legacyRoundsCollection)` in `PollUseCases.kt`
- `legacyWinnersCollection`, `legacyStateCollection` in `PotdUseCases.kt`

---

## Troubleshooting

### "Service Account Key nicht gefunden"

```
❌ Service Account Key nicht gefunden: ./serviceAccountKey.json
```

**Lösung:**
1. Stelle sicher, `serviceAccountKey.json` im Projekt-Root liegt
2. Oder setze Umgebungsvariable: `export FIREBASE_KEY_PATH=/path/to/key.json`

### "Permission denied" beim Migrieren

Das Script braucht **Firestore Admin-Zugriff**. Die heruntergeladene Service Account sollte das haben.

Falls trotzdem Fehler:
1. Gehe zu [IAM & Admin](https://console.cloud.google.com/iam-admin)
2. Finde die Service Account (`firebase-adminsdk-...`)
3. Gebe ihr die Rolle **Editor** oder **Firestore Admin**

### "Validierung fehlgeschlagen"

Falls Doc-Count nach Migration nicht stimmt:
1. **Script-Fehler abfangen** - Log ansehen
2. **Manuell prüfen**: Firebase Console → Collections vergleichen
3. Script nochmal ausführen oder Daten manuell korrigieren

---

## Nach der Migration

### In der App:

Die App funktioniert **sofort ohne Änderungen**, da die Legacy-Fallback-Logik weiterhin aktiv ist.

Sobald alte Daten gelöscht sind, kannst du (optional) die Legacy-Code entfernen:

**`PollUseCases.kt`:**
```kotlin
// Entfernen:
private val legacyRoundsCollection get() = db.collection("poll_rounds")
private val shouldReadLegacyOtisData: Boolean get() = ...

// Vereinfache:
private suspend fun loadAllRatingDocumentsForClub(includeLegacy: Boolean = false): List<DocumentSnapshot> {
    return loadRatingDocumentsFrom(roundsCollection)  // Nur noch neue Daten
}
```

**`PotdUseCases.kt`:** Analog

**`firestore.rules`:** Legacy-Regeln entfernen

---

## Fragen?

Falls Problem auftreten, check:
1. ✅ Ist Node.js/npm installiert? `node -v && npm -v`
2. ✅ Ist `firebase-admin` installiert? `npm ls firebase-admin`
3. ✅ Ist die Service Account Key vorhanden? `ls ./serviceAccountKey.json`
4. ✅ Kannst du Firebase Console öffnen? (Internet/Login OK?)

Bei Fehlern: Terminal-Output hier posten!


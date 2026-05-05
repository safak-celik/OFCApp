# 🚀 Quick Start: Otis Pro Clubs Daten-Migration

## TL;DR - Schnelle Zusammenfassung

```bash
# 1. Service Account Key von Firebase Console herunterladen
# → Speichere als: serviceAccountKey.json (im OFCApp Root)

# 2. firebase-admin installieren
npm install

# 3. Migration durchführen (testet erst, löscht nicht)
npm run migrate

# 4. App neu starten und testen
# → Überprüfe SummaryScreen, Spieler-Details, POTD-Zähler

# 5. Nach erfolgreichem Test: Alte Daten löschen
npm run cleanup
```

---

## 📋 Detaillierte Anleitung

### Schritt 1️⃣: Service Account Key herunterladen

1. Öffne [Firebase Console](https://console.firebase.google.com/project/ofcapp/settings/serviceaccounts/adminsdk)
2. Wähle **Neuer privater Schlüssel**
3. Speichere die JSON-Datei als `serviceAccountKey.json` in `/Users/sce/AndroidStudioProjects/OFCApp/`

```bash
# Überprüfung:
ls -lh serviceAccountKey.json
# Sollte ~2KB große Datei sein
```

---

### Schritt 2️⃣: Dependencies installieren

```bash
cd /Users/sce/AndroidStudioProjects/OFCApp
npm install
```

Sollte sagen: `added 1 package` (firebase-admin)

---

### Schritt 3️⃣: Migration durchführen (Test)

```bash
npm run migrate
```

**Erwartete Ausgabe:**
```
🚀 Starte Otis Pro Clubs Daten-Migration...

📦 Migriere poll_rounds -> clubs/otis_pro_clubs/poll_rounds
   Found X Dokumente
   ✅ Migriert: X Dokumente, Y Subcollection-Einträge

📦 Migriere poll_summaries -> clubs/otis_pro_clubs/poll_summaries
   Found X Dokumente
   ✅ Migriert: X Dokumente, 0 Subcollection-Einträge

[...]

✅ Migration erfolgreich abgeschlossen!
```

Falls **Fehler**: check `MIGRATION_GUIDE.md` → Troubleshooting

---

### Schritt 4️⃣: App testen

1. **Android Studio**: App neu starten (oder `Ctrl+K` + `Ctrl+R` in Android Studio)
2. **Login**: Otis Pro Clubs auswählen
3. **SummaryScreen**: Navigiere zu "Auswertung" → alle alten Polls sollten sichtbar sein
4. **Spieler-Details**: Klick auf einen Spieler → POTD-Titel sollten korrekt sein
5. **Host-Test**: "Umfrage starten" → neue Umfrage sollte direkt unter `clubs/otis_pro_clubs/poll_rounds/` gespeichert werden

**Firebase Console prüfen:**
- Firestore → Collections → `clubs/otis_pro_clubs/poll_rounds/` sollte alle Daten enthalten
- Neue Umfragen sollten dort auftauchen, nicht mehr unter globaler `poll_rounds/`

---

### Schritt 5️⃣: Alte Daten löschen (nach erfolgreichem Test!)

⚠️ **NUR nach erfolgreichem Test ausführen!**

```bash
npm run cleanup
```

**Prompt beantwortet mit:**
```
DELETE
```

**Ausgabe:**
```
🗑️  Cleanup: Lösche Legacy Otis Pro Clubs Daten

⚠️  WARNUNG: Dies löscht die alten Otis Pro Clubs Daten!

Zu löschende Collections:
   - poll_rounds
   - poll_summaries
   - potd_rounds
   - potd_winners
   - potd_state

⚠️  Dies kann nicht rückgängig gemacht werden!

🗑️  Lösche poll_rounds...
   Gefunden: X Dokumente
   ✅ X Dokumente gelöscht

[...]

✅ Cleanup abgeschlossen!
```

---

## 🎯 Nach der Migration

### Was hat sich geändert?

**Vorher (mit Legacy-Fallback):**
```
App liest:
  1. clubs/otis_pro_clubs/poll_rounds/* (neue Daten)
  2. poll_rounds/* (alte Daten) ← Fallback
```

**Nachher (nach Cleanup):**
```
App liest:
  1. clubs/otis_pro_clubs/poll_rounds/* (alle Daten)
  ← Legacy-Fallback nicht mehr nötig
```

### Optional: Code aufräumen

Nach Cleanup können folgende Legacy-Teile entfernt werden:

**`composeApp/src/commonMain/kotlin/com/example/ofcapp/firebase/PollUseCases.kt`:**
```kotlin
// Entfernen:
private val legacyRoundsCollection get() = db.collection("poll_rounds")
private val shouldReadLegacyOtisData: Boolean get() = ...

// Vereinfache loadAllRatingDocumentsForClub:
private suspend fun loadAllRatingDocumentsForClub(includeLegacy: Boolean = false): List<DocumentSnapshot> {
    return loadRatingDocumentsFrom(roundsCollection)  // Keine Legacy mehr
}
```

**`PotdUseCases.kt`:** Analog

**`firestore.rules`:**
```firebase_rules
// Entfernen Sie den ganzen Block:
// Legacy root-level collections (für Otis Pro Clubs alte Daten)
match /poll_rounds/{pollId} { ... }
match /potd_*/{ ... }
```

Dann Firebase Rules neu deployen:
```bash
firebase deploy --only firestore:rules --project ofcapp
```

---

## ⚠️ Wichtig

- ✅ **Vor Migration**: Firestore Backup machen (Firestore → Backup)
- ✅ **Nach Migration**: App mindestens 24h vor Cleanup testen
- ✅ **Cleanup bestätigt**: `serviceAccountKey.json` danach löschen (Sicherheit)
- ✅ **Team Schalke**: Wird nicht beeinflusst, da neue Daten direkt im neuen Schema gespeichert

---

## Fragen?

Schau in `MIGRATION_GUIDE.md` für Troubleshooting oder detaillierte Erklärungen!


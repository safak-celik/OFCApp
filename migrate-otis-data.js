#!/usr/bin/env node

/**
 * Migration Script: Otis Pro Clubs Daten von globalen Pfaden zu club-namespaced Pfaden
 *
 * Migriert:
 * 1. poll_rounds/* -> clubs/otis_pro_clubs/poll_rounds/*
 * 2. poll_summaries/* -> clubs/otis_pro_clubs/poll_summaries/*
 * 3. potd_rounds/* -> clubs/otis_pro_clubs/potd_rounds/*
 * 4. potd_winners/* -> clubs/otis_pro_clubs/potd_winners/*
 * 5. potd_state/* -> clubs/otis_pro_clubs/potd_state/*
 *
 * Nutzung:
 *   npm install firebase-admin
 *   node migrate-otis-data.js
 */

const admin = require('firebase-admin');
const fs = require('fs');
const path = require('path');

// Google Service Account JSON laden (von Firebase Console herunterladbar)
const serviceAccountPath = process.env.FIREBASE_KEY_PATH || './serviceAccountKey.json';

if (!fs.existsSync(serviceAccountPath)) {
  console.error(`❌ Service Account Key nicht gefunden: ${serviceAccountPath}`);
  console.error('Bitte Firebase Service Account Key unter ./serviceAccountKey.json speichern');
  console.error('Oder FIREBASE_KEY_PATH Umgebungsvariable setzen');
  process.exit(1);
}

const serviceAccount = require(path.resolve(serviceAccountPath));

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

const db = admin.firestore();
const CLUB_ID = 'otis_pro_clubs';

const COLLECTIONS_TO_MIGRATE = [
  { legacy: 'poll_rounds', target: `clubs/${CLUB_ID}/poll_rounds` },
  { legacy: 'poll_summaries', target: `clubs/${CLUB_ID}/poll_summaries` },
  { legacy: 'potd_rounds', target: `clubs/${CLUB_ID}/potd_rounds` },
  { legacy: 'potd_winners', target: `clubs/${CLUB_ID}/potd_winners` },
  { legacy: 'potd_state', target: `clubs/${CLUB_ID}/potd_state` }
];

let totalDocsMigrated = 0;
let totalSubcollectionsMigrated = 0;

async function migrateCollection(legacyPath, targetPath) {
  console.log(`\n📦 Migriere ${legacyPath} -> ${targetPath}`);

  const legacyDocs = await db.collection(legacyPath).get();
  console.log(`   Found ${legacyDocs.size} Dokumente`);

  let docsMigrated = 0;
  let subcollectionsMigrated = 0;

  for (const legacyDoc of legacyDocs.docs) {
    const docId = legacyDoc.id;
    const docData = legacyDoc.data();

    // Hauptdokument kopieren
    await db.collection(targetPath).doc(docId).set(docData);
    docsMigrated++;
    totalDocsMigrated++;

    // Alle Subcollections des Dokuments migieren
    const subcollections = await legacyDoc.ref.listCollections();
    for (const subCol of subcollections) {
      const subColName = subCol.id;
      console.log(`   ↳ Migiere Subcollection: ${legacyPath}/${docId}/${subColName}`);

      const subDocs = await legacyDoc.ref.collection(subColName).get();
      for (const subDoc of subDocs.docs) {
        const subDocData = subDoc.data();
        await db
          .collection(targetPath)
          .doc(docId)
          .collection(subColName)
          .doc(subDoc.id)
          .set(subDocData);
        subcollectionsMigrated++;
        totalSubcollectionsMigrated++;
      }
    }
  }

  console.log(`   ✅ Migriert: ${docsMigrated} Dokumente, ${subcollectionsMigrated} Subcollection-Einträge`);
}

async function validateMigration() {
  console.log(`\n🔍 Validiere Migration...`);

  let allOk = true;

  for (const { legacy, target } of COLLECTIONS_TO_MIGRATE) {
    const legacyDocs = await db.collection(legacy).get();
    const targetDocs = await db.collection(target).get();

    const legacyCount = legacyDocs.size;
    const targetCount = targetDocs.size;

    // Prüfe ob alle Legacy-IDs im Target vorhanden sind (Target kann mehr haben = neue Daten)
    const legacyIds = new Set(legacyDocs.docs.map(d => d.id));
    const targetIds = new Set(targetDocs.docs.map(d => d.id));
    const missingIds = [...legacyIds].filter(id => !targetIds.has(id));

    if (missingIds.length === 0) {
      const newDocs = targetCount - legacyCount;
      const extra = newDocs > 0 ? ` (+${newDocs} neue Dokumente bereits vorhanden)` : '';
      console.log(`   ✅ ${legacy}: ${legacyCount} Docs alle migriert${extra}`);
    } else {
      console.log(`   ❌ ${legacy}: ${missingIds.length} Dokumente fehlen im Ziel!`);
      console.log(`      Fehlende IDs: ${missingIds.slice(0, 5).join(', ')}${missingIds.length > 5 ? '...' : ''}`);
      allOk = false;
    }
  }

  return allOk;
}

async function deleteOldData() {
  console.log(`\n🗑️  Lösche alte Daten nach Validierung...`);

  for (const { legacy } of COLLECTIONS_TO_MIGRATE) {
    console.log(`   Lösche ${legacy}...`);

    const docs = await db.collection(legacy).get();
    for (const doc of docs.docs) {
      // Alle Subcollections löschen
      const subcols = await doc.ref.listCollections();
      for (const subcol of subcols) {
        const subDocs = await doc.ref.collection(subcol.id).get();
        for (const subDoc of subDocs.docs) {
          await subDoc.ref.delete();
        }
      }
      // Hauptdokument löschen
      await doc.ref.delete();
    }
  }

  console.log(`   ✅ Alte Daten gelöscht`);
}

async function main() {
  console.log('🚀 Starte Otis Pro Clubs Daten-Migration...\n');

  try {
    // 1. Migration durchführen
    for (const { legacy, target } of COLLECTIONS_TO_MIGRATE) {
      await migrateCollection(legacy, target);
    }

    console.log(`\n📊 Migration abgeschlossen:`);
    console.log(`   Dokumente: ${totalDocsMigrated}`);
    console.log(`   Subcollection-Einträge: ${totalSubcollectionsMigrated}`);

    // 2. Validierung
    const validationPassed = await validateMigration();

    if (!validationPassed) {
      console.error(`\n❌ Validierung fehlgeschlagen! Alte Daten werden NICHT gelöscht.`);
      process.exit(1);
    }

    // 3. Alte Daten löschen
    console.log(`\n⚠️  Bereit zum Löschen alter Daten? (Nur eingeben wenn sicher: "DELETE_OLD_DATA")`);
    console.log(`\nHinweis: Die neue App liest jetzt aus ${`clubs/${CLUB_ID}/*`} Pfaden.`);
    console.log(`Legacy-Fallback in der App kann später entfernt werden.`);

    // Für automatisiert: Lösche nach Validierung
    // (Für interaktiv: kommentiere deleteOldData() aus und führe es manuell durch)

    // Uncomment die nächste Zeile zur automatischen Löschung:
    // await deleteOldData();

    console.log(`\n✅ Migration erfolgreich abgeschlossen!`);
    console.log(`\nNächste Schritte:`);
    console.log(`1. App neu starten und testen`);
    console.log(`2. Nach erfolgreichen Tests: 'node migrate-otis-data.js --delete' ausführen`);
    console.log(`   (oder deleteOldData() im Script uncomment)`);

  } catch (error) {
    console.error(`\n❌ Fehler während Migration:`, error);
    process.exit(1);
  }

  process.exit(0);
}

main();


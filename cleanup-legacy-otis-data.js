#!/usr/bin/env node

/**
 * Cleanup Script: Löscht die alten Legacy Otis Pro Clubs Daten
 *
 * Löscht:
 * 1. poll_rounds/* (und alle Subcollections)
 * 2. poll_summaries/*
 * 3. potd_rounds/* (und alle Subcollections)
 * 4. potd_winners/*
 * 5. potd_state/*
 *
 * ⚠️  NUR nach erfolgreicher Migration und Tests ausführen!
 *
 * Nutzung:
 *   node cleanup-legacy-otis-data.js
 */

const admin = require('firebase-admin');
const fs = require('fs');
const path = require('path');
const readline = require('readline');

const serviceAccountPath = process.env.FIREBASE_KEY_PATH || './serviceAccountKey.json';

if (!fs.existsSync(serviceAccountPath)) {
  console.error(`❌ Service Account Key nicht gefunden: ${serviceAccountPath}`);
  process.exit(1);
}

const serviceAccount = require(path.resolve(serviceAccountPath));

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

const db = admin.firestore();

const LEGACY_COLLECTIONS = [
  'poll_rounds',
  'poll_summaries',
  'potd_rounds',
  'potd_winners',
  'potd_state'
];

async function deleteCollection(collectionPath) {
  console.log(`\n🗑️  Lösche ${collectionPath}...`);

  const docs = await db.collection(collectionPath).get();
  console.log(`   Gefunden: ${docs.size} Dokumente`);

  let deletedCount = 0;

  for (const doc of docs.docs) {
    // Alle Subcollections löschen
    const subcols = await doc.ref.listCollections();
    for (const subcol of subcols) {
      console.log(`   ↳ Lösche Subcollection: ${collectionPath}/${doc.id}/${subcol.id}`);
      const subDocs = await doc.ref.collection(subcol.id).get();
      for (const subDoc of subDocs.docs) {
        await subDoc.ref.delete();
      }
    }

    // Hauptdokument löschen
    await doc.ref.delete();
    deletedCount++;

    if (deletedCount % 5 === 0) {
      console.log(`   ... ${deletedCount}/${docs.size} gelöscht`);
    }
  }

  console.log(`   ✅ ${deletedCount} Dokumente gelöscht`);
  return deletedCount;
}

async function confirmDeletion() {
  const rl = readline.createInterface({
    input: process.stdin,
    output: process.stdout
  });

  return new Promise((resolve) => {
    console.log(`\n⚠️  WARNUNG: Dies löscht die alten Otis Pro Clubs Daten!`);
    console.log(`\nZu löschende Collections:`);
    LEGACY_COLLECTIONS.forEach(col => console.log(`   - ${col}`));
    console.log(`\n⚠️  Dies kann nicht rückgängig gemacht werden!`);
    console.log(`Stelle sicher, dass die Daten bereits unter 'clubs/otis_pro_clubs/*' migriert wurden.\n`);

    rl.question('Fortfahren? (Gib "DELETE" ein zum Bestätigen): ', (answer) => {
      rl.close();
      resolve(answer.trim() === 'DELETE');
    });
  });
}

async function main() {
  console.log('🗑️  Cleanup: Lösche Legacy Otis Pro Clubs Daten\n');

  const confirmed = await confirmDeletion();

  if (!confirmed) {
    console.log('\n❌ Abgebrochen.');
    process.exit(0);
  }

  try {
    let totalDeleted = 0;

    for (const collection of LEGACY_COLLECTIONS) {
      const count = await deleteCollection(collection);
      totalDeleted += count;
    }

    console.log(`\n✅ Cleanup abgeschlossen!`);
    console.log(`\n📊 Zusammenfassung:`);
    console.log(`   Legacy Collections: ${LEGACY_COLLECTIONS.length}`);
    console.log(`   Dokumente gelöscht: ${totalDeleted}`);

    console.log(`\n✨ Die App lädt jetzt nur noch Daten aus 'clubs/otis_pro_clubs/*'`);
    console.log(`\nOptional: Entferne Legacy-Code aus der App:`);
    console.log(`   - PollUseCases.kt: legacyRoundsCollection, shouldReadLegacyOtisData`);
    console.log(`   - PotdUseCases.kt: legacyWinnersCollection, legacyStateCollection`);
    console.log(`   - firestore.rules: Legacy Regeln für poll_rounds, potd_* Collections`);

  } catch (error) {
    console.error(`\n❌ Fehler beim Löschen:`, error);
    process.exit(1);
  }

  process.exit(0);
}

main();


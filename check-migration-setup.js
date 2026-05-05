#!/usr/bin/env node

/**
 * Pre-Migration Check Script
 *
 * Prüft ob alles für die Migration vorbereitet ist
 *
 * Nutzung:
 *   npm run check
 *   oder: node check-migration-setup.js
 */

const fs = require('fs');
const path = require('path');

console.log('\n🔍 Prüfe Migration-Setup...\n');

let checksPass = true;
let checklist = [];

// 1. Check: Node.js Version
const nodeVersion = process.versions.node;
const majorVersion = parseInt(nodeVersion.split('.')[0], 10);

if (majorVersion >= 14) {
  console.log('✅ Node.js Version:', nodeVersion);
  checklist.push('✅ Node.js >= v14');
} else {
  console.log('❌ Node.js Version:', nodeVersion, '(mindestens v14 erforderlich)');
  checklist.push('❌ Node.js zu alt');
  checksPass = false;
}

// 2. Check: npm
try {
  const npmVersion = require('child_process')
    .execSync('npm -v')
    .toString()
    .trim();
  console.log('✅ npm Version:', npmVersion);
  checklist.push('✅ npm installiert');
} catch (e) {
  console.log('❌ npm nicht gefunden');
  checklist.push('❌ npm nicht installiert');
  checksPass = false;
}

// 3. Check: firebase-admin
try {
  require.resolve('firebase-admin');
  console.log('✅ firebase-admin installiert');
  checklist.push('✅ firebase-admin vorhanden');
} catch (e) {
  console.log('⚠️  firebase-admin nicht installiert');
  console.log('   → Führe aus: npm install');
  checklist.push('⚠️ firebase-admin fehlt');
  checksPass = false;
}

// 4. Check: Service Account Key
if (fs.existsSync('./serviceAccountKey.json')) {
  const fileSize = fs.statSync('./serviceAccountKey.json').size;
  console.log('✅ serviceAccountKey.json vorhanden (' + fileSize + ' bytes)');
  checklist.push('✅ Service Account Key vorhanden');

  // Prüfe ob es gültiges JSON ist
  try {
    const key = require('./serviceAccountKey.json');
    if (key.project_id && key.private_key) {
      console.log('   ✅ Gültige Service Account Key (project_id: ' + key.project_id + ')');
    } else {
      console.log('   ⚠️  Key scheint ungültig zu sein (fehlende Felder)');
      checklist.push('⚠️ Service Account Key möglicherweise ungültig');
      checksPass = false;
    }
  } catch (e) {
    console.log('   ❌ Kann JSON nicht parsen:', e.message);
    checklist.push('❌ Service Account Key kein gültiges JSON');
    checksPass = false;
  }
} else {
  console.log('❌ serviceAccountKey.json nicht gefunden');
  console.log('   → Download von Firebase Console Projekteinstellungen → Servicekonten');
  checklist.push('❌ Service Account Key fehlt');
  checksPass = false;
}

// 5. Check: Migration Scripts
const scripts = ['migrate-otis-data.js', 'cleanup-legacy-otis-data.js'];
scripts.forEach(script => {
  if (fs.existsSync('./' + script)) {
    console.log('✅ ' + script + ' vorhanden');
  } else {
    console.log('❌ ' + script + ' nicht gefunden');
    checklist.push('❌ ' + script + ' fehlt');
    checksPass = false;
  }
});

// 6. Check: Dokumentation
const docs = ['MIGRATION_QUICKSTART.md', 'MIGRATION_GUIDE.md', 'MIGRATION_CHECKLIST.md'];
docs.forEach(doc => {
  if (fs.existsSync('./' + doc)) {
    console.log('✅ ' + doc);
  } else {
    console.log('⚠️  ' + doc + ' nicht gefunden (keine blocker)');
  }
});

console.log('\n' + '═'.repeat(60));
console.log('\n📊 Zusammenfassung:\n');
checklist.forEach(item => console.log('  ' + item));

console.log('\n' + '═'.repeat(60));

if (checksPass) {
  console.log('\n✅ Setup ist bereit! Migration kann starten.\n');
  console.log('Nächste Schritte:');
  console.log('  1. Firestore Backup erstellen (Firebase Console)');
  console.log('  2. npm run migrate');
  console.log('  3. App testen');
  console.log('  4. npm run cleanup');
  console.log('\nMehr Info: MIGRATION_QUICKSTART.md\n');
  process.exit(0);
} else {
  console.log('\n❌ Setup ist NICHT bereit. Fehler müssen behoben werden.\n');
  console.log('Fehlende Komponenten:');
  checklist
    .filter(item => item.includes('❌'))
    .forEach(item => {
      console.log('  ' + item);
    });
  console.log('\nBehebungsschritte:');
  if (!fs.existsSync('./serviceAccountKey.json')) {
    console.log('  1. Service Account Key von Firebase Console laden');
    console.log('     → Projekteinstellungen → Servicekonten → Neuer Schlüssel');
    console.log('     → Speichern als ./serviceAccountKey.json');
  }
  if (majorVersion < 14) {
    console.log('  2. Node.js aktualisieren (mindestens v14)');
  }
  if (process.env.npm_package_dependencies_firebase_admin === undefined) {
    console.log('  3. npm install ausführen');
  }
  console.log('\n');
  process.exit(1);
}


#!/usr/bin/env node
/**
 * Step 8 of the personal-account migration: removes the data of the former anonymous login after the cutover.
 *
 *   npm run reset:inventory                    read-only; prints a summary and writes local/legacy-reset-inventory.json
 *   npm run reset:delete -- --confirm <token>  deletes exactly what the inventory listed (token printed by inventory)
 *   npm run reset:finalize                     opens team registration (team_registration_control/state)
 *
 * --include-test-teams  also delete teams registered before the cutover (preCutoverTest or old "ea_" ids)
 *
 * Kept: personal teams ("pt_..."), the demo team, personal accounts' data and all Firebase Auth accounts.
 * Credentials: FIREBASE_KEY_PATH (default ./serviceAccountKey.json). With FIRESTORE_EMULATOR_HOST set,
 * the local emulator is used and Remote Config is skipped.
 */
import { createHash } from "node:crypto";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";

const require = createRequire(import.meta.url);
const admin = require("firebase-admin");
const { deleteTeamData } = require("../functions/team-registry.js");

const LEGACY_REMOTE_CONFIG_KEYS = ["clubs_catalog_json", "club_hosts_json", "club_password_overrides_json"];
const DEMO_CLUB_KEYS = ["screenshot_demo_team"];
const REPORT_PATH = path.resolve("local/legacy-reset-inventory.json");

const [mode = "inventory", ...rest] = process.argv.slice(2);
const includeTestTeams = rest.includes("--include-test-teams");
const confirmToken = rest[rest.indexOf("--confirm") + 1];
const emulator = Boolean(process.env.FIRESTORE_EMULATOR_HOST);

function initialize() {
  if (emulator) {
    admin.initializeApp({ projectId: process.env.GCLOUD_PROJECT || "demo-legacy-reset" });
    return;
  }
  const keyPath = path.resolve(process.env.FIREBASE_KEY_PATH || "./serviceAccountKey.json");
  if (!existsSync(keyPath)) throw new Error(`Service account key not found: ${keyPath}`);
  admin.initializeApp({ credential: admin.credential.cert(JSON.parse(readFileSync(keyPath, "utf8"))) });
}

const isDemoClub = (id) => DEMO_CLUB_KEYS.includes(id) || id.startsWith("demo_");

async function hasPersonalAccountData(db, uid) {
  const [memberships, devices] = await Promise.all([
    db.collection(`account_teams/${uid}/memberships`).limit(1).get(),
    db.collection(`account_push/${uid}/devices`).limit(1).get(),
  ]);
  return !memberships.empty || !devices.empty;
}

async function inventory(db) {
  const appSessions = (await db.collection("app_sessions").listDocuments()).map((doc) => doc.id).sort();

  // listDocuments also returns ids that only exist as parents of subcollections.
  const legacyClubs = [];
  for (const doc of await db.collection("clubs").listDocuments()) {
    if (doc.id.startsWith("pt_") || isDemoClub(doc.id)) continue;
    const collections = (await doc.listCollections()).map((collection) => collection.id).sort();
    legacyClubs.push({ id: doc.id, collections });
  }
  legacyClubs.sort((left, right) => left.id.localeCompare(right.id));

  const legacyFavoriteSubscriptions = [];
  for (const doc of await db.collection("favorite_match_subscriptions").listDocuments()) {
    if (!await hasPersonalAccountData(db, doc.id)) legacyFavoriteSubscriptions.push(doc.id);
  }
  legacyFavoriteSubscriptions.sort();

  const testTeams = (await db.collection("team_registry").get()).docs
    .filter((doc) => doc.id.startsWith("ea_") || doc.get("preCutoverTest") === true)
    .map((doc) => ({ id: doc.id, displayName: doc.get("displayName") || "", status: doc.get("status") || "" }))
    .sort((left, right) => left.id.localeCompare(right.id));

  let remoteConfigKeys = [];
  if (!emulator) {
    const template = await admin.remoteConfig().getTemplate();
    remoteConfigKeys = LEGACY_REMOTE_CONFIG_KEYS.filter((key) => key in (template.parameters || {}));
  }

  const otherCollections = (await db.listCollections()).map((collection) => collection.id).sort();
  const items = { appSessions, legacyClubs, legacyFavoriteSubscriptions, testTeams, remoteConfigKeys };
  const token = createHash("sha256").update(JSON.stringify(items)).digest("hex").slice(0, 12);
  return { items, token, otherCollections };
}

function printSummary({ items, token, otherCollections }) {
  console.log("Legacy reset inventory");
  console.log(`  app_sessions documents:          ${items.appSessions.length}`);
  console.log(`  legacy clubs (with all data):    ${items.legacyClubs.length}`);
  for (const club of items.legacyClubs) console.log(`    - ${club.id} [${club.collections.join(", ")}]`);
  console.log(`  legacy favorite subscriptions:   ${items.legacyFavoriteSubscriptions.length}`);
  console.log(`  pre-cutover test teams:          ${items.testTeams.length}${includeTestTeams ? "" : " (kept without --include-test-teams)"}`);
  for (const team of items.testTeams) console.log(`    - ${team.id} "${team.displayName}" (${team.status})`);
  console.log(`  legacy Remote Config parameters: ${items.remoteConfigKeys.join(", ") || (emulator ? "skipped (emulator)" : "none")}`);
  console.log(`  top-level collections (info):    ${otherCollections.join(", ")}`);
  console.log(`\nConfirmation token: ${token}`);
}

async function remove(db, { items }) {
  let deleted = 0;
  const writer = db.bulkWriter();
  for (const id of items.appSessions) writer.delete(db.doc(`app_sessions/${id}`));
  for (const uid of items.legacyFavoriteSubscriptions) writer.delete(db.doc(`favorite_match_subscriptions/${uid}`));
  await writer.close();
  deleted += items.appSessions.length + items.legacyFavoriteSubscriptions.length;

  for (const club of items.legacyClubs) {
    await db.recursiveDelete(db.doc(`clubs/${club.id}`));
    deleted++;
    console.log(`  deleted clubs/${club.id}`);
  }
  if (includeTestTeams) {
    for (const team of items.testTeams) {
      await deleteTeamData(db, team.id);
      console.log(`  deleted team ${team.id}`);
    }
  }
  if (items.remoteConfigKeys.length) {
    const remoteConfig = admin.remoteConfig();
    const template = await remoteConfig.getTemplate();
    for (const key of items.remoteConfigKeys) delete template.parameters[key];
    await remoteConfig.publishTemplate(await remoteConfig.validateTemplate(template));
    console.log(`  removed Remote Config parameters: ${items.remoteConfigKeys.join(", ")}`);
  }
  return deleted;
}

async function main() {
  initialize();
  const db = admin.firestore();

  if (mode === "inventory") {
    const result = await inventory(db);
    printSummary(result);
    mkdirSync(path.dirname(REPORT_PATH), { recursive: true });
    writeFileSync(REPORT_PATH, `${JSON.stringify({ createdAt: new Date().toISOString(), ...result }, null, 2)}\n`);
    console.log(`Report: ${REPORT_PATH}`);
    console.log("Nothing was changed. Review the report, then run: npm run reset:delete -- --confirm <token>");
    return;
  }

  if (mode === "delete") {
    if (!confirmToken) throw new Error("Missing --confirm <token> from the inventory run.");
    // The inventory is taken again: deletion only runs when the data is exactly what was reviewed.
    const result = await inventory(db);
    if (result.token !== confirmToken) {
      throw new Error(`Data changed since the reviewed inventory (token ${result.token}). Run the inventory again.`);
    }
    printSummary(result);
    const deleted = await remove(db, result);
    const logPath = path.resolve(`local/legacy-reset-done-${Date.now()}.json`);
    writeFileSync(logPath, `${JSON.stringify({ deletedAt: new Date().toISOString(), includeTestTeams, ...result }, null, 2)}\n`);
    console.log(`Done: ${deleted} documents/clubs removed. Log: ${logPath}`);
    return;
  }

  if (mode === "finalize") {
    const remaining = await inventory(db);
    if (remaining.items.appSessions.length || remaining.items.legacyClubs.length) {
      throw new Error("Legacy data still exists. Run the delete step first.");
    }
    await db.doc("team_registration_control/state").set({
      enabled: true,
      legacyResetComplete: true,
      legacyAccessDisabled: true,
      testAccountIds: admin.firestore.FieldValue.delete(),
      finalizedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });
    console.log("Team registration is open for all verified personal accounts.");
    return;
  }

  throw new Error(`Unknown mode "${mode}" (inventory | delete | finalize).`);
}

main().then(() => process.exit(0)).catch((error) => {
  console.error(`Failed: ${error.message}`);
  process.exit(1);
});

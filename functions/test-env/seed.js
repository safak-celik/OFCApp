#!/usr/bin/env node
/**
 * Creates the test team "CTR Test FC" with its accounts in the test project, or resets it to that state. The team is
 * built with the same code the app's callables use. Deletes what an earlier run created; never touches another project.
 *
 *   npm run seed                 # against ofcapp-debug, signs in with your gcloud login
 *
 * Also runs against the Auth and Firestore emulators when their environment variables are set.
 */
const { execFileSync } = require("node:child_process");
const { randomBytes } = require("node:crypto");
const fs = require("node:fs");
const path = require("node:path");

const PROJECT_ID = "ofcapp-debug";
// Set before team-registry is loaded: it picks the EA API by project.
process.env.GCLOUD_PROJECT = PROJECT_ID;
process.env.GOOGLE_CLOUD_QUOTA_PROJECT = PROJECT_ID;

const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { Firestore } = require("@google-cloud/firestore");
const registry = require("../team-registry");
const { CLUB, MEMBERS, PLATFORM } = require("./fake-ea");

const TEAM_ID = `pt_${PLATFORM}_${CLUB.id}`;
const DOMAIN = "clubsrating.de";
const ACCOUNTS = [
  { email: `test1@${DOMAIN}`, playerName: "TestHost" },
  ...[1, 2, 3, 4, 5, 6, 7, 8].map((n) => ({ email: `test${n + 1}@${DOMAIN}`, playerName: `TestSpieler${n}` })),
];

const emulated = Boolean(process.env.FIRESTORE_EMULATOR_HOST);
if (emulated !== Boolean(process.env.FIREBASE_AUTH_EMULATOR_HOST)) {
  console.error("Set both emulator variables or neither.");
  process.exit(1);
}

function gcloudToken() {
  return execFileSync("gcloud", ["auth", "print-access-token"], { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] }).trim();
}

function connect() {
  if (emulated) {
    initializeApp({ projectId: PROJECT_ID });
    return { auth: getAuth(), db: new Firestore({ projectId: PROJECT_ID }) };
  }
  const token = gcloudToken();
  initializeApp({
    projectId: PROJECT_ID,
    credential: { getAccessToken: async () => ({ access_token: token, expires_in: 3000 }) },
  });
  // Must be the version Firestore's transport uses; a client from a newer major version is sent without its token.
  const gax = require.resolve("google-gax", { paths: [require.resolve("@google-cloud/firestore")] });
  const { OAuth2Client } = require(require.resolve("google-auth-library", { paths: [gax] }));
  const authClient = new OAuth2Client();
  authClient.setCredentials({ access_token: token });
  authClient.quotaProjectId = PROJECT_ID;
  return { auth: getAuth(), db: new Firestore({ projectId: PROJECT_ID, authClient }) };
}

function password() {
  const file = path.join(__dirname, "..", "..", "local", "test-env-password.txt");
  if (fs.existsSync(file)) return fs.readFileSync(file, "utf8").trim();
  const value = `Ctr-${randomBytes(9).toString("base64url")}1`;
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, `${value}\n`, { mode: 0o600 });
  return value;
}

async function reset(auth, db) {
  const found = await auth.getUsers(ACCOUNTS.map(({ email }) => ({ email })));
  const uids = found.users.map((user) => user.uid);
  for (const uid of uids) {
    for (const collection of ["account_teams", "account_push", "account_favorites"]) {
      await db.recursiveDelete(db.doc(`${collection}/${uid}`));
    }
    await db.doc(`favorite_match_subscriptions/${uid}`).delete();
    await db.doc(`team_invitation_attempts/${uid}`).delete();
  }
  for (const collection of ["team_invitation_codes", "team_registration_owners", "team_registration_emails"]) {
    const docs = await db.collection(collection).where("teamId", "==", TEAM_ID).get();
    for (const doc of docs.docs) await doc.ref.delete();
  }
  await db.recursiveDelete(db.doc(`team_registry/${TEAM_ID}`));
  await db.recursiveDelete(db.doc(`clubs/${TEAM_ID}`));
  await db.doc("test_env/ea").delete();
  for (const uid of uids) await auth.deleteUser(uid);
}

async function main() {
  const { auth, db } = connect();
  const secret = password();
  console.log(`Project: ${PROJECT_ID}${emulated ? " (emulator)" : ""}`);
  console.log("Removing the previous test team ...");
  await reset(auth, db);

  console.log("Creating accounts ...");
  const users = [];
  for (const account of ACCOUNTS) {
    const user = await auth.createUser({ email: account.email, password: secret, emailVerified: true, displayName: account.playerName });
    users.push({ ...account, uid: user.uid });
  }
  // Stands in for ID tokens: the registry code gets the uid as "token" and checks the account itself.
  const identities = {
    verifyIdToken: async (uid) => ({
      uid, email: users.find((user) => user.uid === uid).email, email_verified: true, firebase: { sign_in_provider: "password" },
    }),
    getUser: (uid) => auth.getUser(uid),
  };

  await db.doc("team_registration_control/state").set({ enabled: true, legacyResetComplete: true, legacyAccessDisabled: true });

  console.log(`Registering ${CLUB.name} ...`);
  const [host, ...players] = users;
  await registry.registerTeam(db, identities, host.uid,
    { eaClubId: CLUB.id, platform: PLATFORM, displayName: CLUB.name, playerName: host.playerName },
    { verifyClub: async () => ({ verified: true, name: CLUB.name }) });
  for (const player of players) {
    const { code } = await registry.createTeamInvitation(db, identities, host.uid, { teamId: TEAM_ID, playerName: player.playerName });
    await registry.redeemTeamInvitation(db, identities, player.uid, { code });
  }
  const withAccount = new Set(users.map((user) => user.playerName));
  const withoutAccount = MEMBERS.map((member) => member.name).filter((name) => !withAccount.has(name));
  await registry.importTeamPlayers(db, identities, host.uid, { teamId: TEAM_ID, playerNames: withoutAccount });

  console.log(`\nDone. ${CLUB.name} is ready.\n`);
  for (const user of users) console.log(`  ${user.email.padEnd(28)} ${user.playerName}${user === host ? "  (Host)" : ""}`);
  console.log(`\n  Without an account: ${withoutAccount.join(", ")}`);
  console.log("  Password for all accounts: see local/test-env-password.txt");
}

main().then(() => process.exit(0), (error) => {
  console.error(`\nSeeding failed: ${error.message}`);
  process.exit(1);
});

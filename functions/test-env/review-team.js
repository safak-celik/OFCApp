#!/usr/bin/env node
/**
 * Creates the team that app store reviewers sign in to, in PRODUCTION, or resets it to its initial state. Run it
 * before every submission: calendar events expire, and a reviewer may have changed or deleted things.
 *
 *   npm run review-team              # only shows what would happen
 *   npm run review-team -- --apply   # does it
 *
 * Touches nothing but the review team and accounts this script created itself (custom claim reviewAccount). The
 * password is read from local/review-password.txt, which is not in Git.
 */
const { execFileSync } = require("node:child_process");
const fs = require("node:fs");
const path = require("node:path");

const PROJECT_ID = "ofcapp";
process.env.GCLOUD_PROJECT = PROJECT_ID;
process.env.GOOGLE_CLOUD_QUOTA_PROJECT = PROJECT_ID;

const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { Firestore } = require("@google-cloud/firestore");
const registry = require("../team-registry");
const { CLUB, MEMBERS, PLATFORM } = require("./fake-ea");
const { ratingRounds, potdRounds, DAY_MS } = require("./review-content");

const TEAM_ID = `pt_${PLATFORM}_${CLUB.id}`;
const ACCOUNTS = [
  "TestHost", ...[1, 2, 3, 4, 5, 6, 7, 8].map((n) => `TestSpieler${n}`),
].map((playerName, index) => ({ email: `test${index + 1}@clubsrating.de`, playerName }));

const emulated = Boolean(process.env.FIRESTORE_EMULATOR_HOST);
if (emulated !== Boolean(process.env.FIREBASE_AUTH_EMULATOR_HOST)) {
  console.error("Set both emulator variables or neither.");
  process.exit(1);
}

function connect() {
  if (emulated) {
    initializeApp({ projectId: PROJECT_ID });
    return { auth: getAuth(), db: new Firestore({ projectId: PROJECT_ID }) };
  }
  const token = execFileSync("gcloud", ["auth", "print-access-token"], { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] }).trim();
  initializeApp({ projectId: PROJECT_ID, credential: { getAccessToken: async () => ({ access_token: token, expires_in: 3000 }) } });
  // Must be the version Firestore's transport uses; a client from a newer major version is sent without its token.
  const gax = require.resolve("google-gax", { paths: [require.resolve("@google-cloud/firestore")] });
  const { OAuth2Client } = require(require.resolve("google-auth-library", { paths: [gax] }));
  const authClient = new OAuth2Client();
  authClient.setCredentials({ access_token: token });
  authClient.quotaProjectId = PROJECT_ID;
  return { auth: getAuth(), db: new Firestore({ projectId: PROJECT_ID, authClient }) };
}

function password() {
  const file = path.join(__dirname, "..", "..", "local", "review-password.txt");
  const value = fs.existsSync(file) ? fs.readFileSync(file, "utf8").trim() : "";
  if (value.length < 6) throw new Error(`Put the password for the review accounts into ${file}`);
  return value;
}

/** Refuses to go on if anything with our emails or team id was not created by this script. */
async function findExisting(auth, db) {
  const { users } = await auth.getUsers(ACCOUNTS.map(({ email }) => ({ email })));
  const foreign = users.filter((user) => user.customClaims?.reviewAccount !== true);
  if (foreign.length) throw new Error(`These accounts exist but were not created by this script: ${foreign.map((u) => u.email).join(", ")}`);
  const team = await db.doc(`team_registry/${TEAM_ID}`).get();
  if (team.exists && team.get("reviewTeam") !== true) throw new Error(`${TEAM_ID} exists but was not created by this script`);
  return { uids: users.map((user) => user.uid), teamExists: team.exists };
}

async function remove(auth, db, uids) {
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
  await db.recursiveDelete(db.doc(`clubs/${TEAM_ID}`));
  await db.recursiveDelete(db.doc(`team_registry/${TEAM_ID}`));
  for (const uid of uids) await auth.deleteUser(uid);
}

async function fillWithContent(db, names, now) {
  const club = db.doc(`clubs/${TEAM_ID}`);
  // The last account never takes part, so one player has no ratings at all.
  const rounds = ratingRounds(names, now);
  for (const { pollId, createdAt, ratings, participants } of rounds) {
    await club.collection("poll_rounds").doc(pollId).set({ createdAt, selectedParticipants: participants });
    await club.collection("poll_results").doc(pollId).set({ createdAt, ratings });
  }
  const latest = rounds.at(-1);
  await club.collection("sessions").doc("current_poll").set({
    isActive: false, sessionType: "poll", endTime: 0, pollId: latest.pollId, hostUid: names[0], selectedParticipants: latest.participants,
  });

  const participants = latest.participants;
  const potdRoundList = potdRounds(names, now);
  for (const { potdId, awardedAt, voteCount, playerName } of potdRoundList) {
    const winner = { playerName, potdId, voteCount, awardedAt, awardedAtFormatted: new Date(awardedAt).toISOString() };
    await club.collection("potd_rounds").doc(potdId).set({ createdAt: awardedAt, selectedParticipants: participants });
    await club.collection("potd_winners").doc(potdId).set(winner);
  }
  const current = potdRoundList.at(-1);
  await club.collection("potd_state").doc("current_winner").set({
    playerName: current.playerName, potdId: current.potdId, voteCount: current.voteCount,
    awardedAt: current.awardedAt, awardedAtFormatted: new Date(current.awardedAt).toISOString(),
  });
  await club.collection("sessions").doc("current_potd").set({
    isActive: false, sessionType: "potd", endTime: 0, potdId: current.potdId, creatorPlayerName: names[0], selectedParticipants: participants,
  });

  for (const [inDays, type, hour] of [[5, "TRAINING", 20], [12, "LEAGUE_MATCH", 21]]) {
    const date = new Date(now + inDays * DAY_MS);
    await club.collection("team_events").add({
      type, year: date.getUTCFullYear(), month: date.getUTCMonth() + 1, day: date.getUTCDate(), hour, minute: 0,
      createdByUserId: names[0], createdAt: now, likes: names.slice(0, 4), dislikes: [],
    });
  }

  const positions = { GK: "TW", LB: "LV", LCB: "IV", RCB: "IV", RB: "RV", ST: "ST" };
  const players = [names[1], names[2], names[3], names[6], names[7], names[5]];
  const assignments = Object.fromEntries(Object.entries(positions).map(([position, label], index) => [
    position, [players[index].toLowerCase(), players[index], label].join("|||"),
  ]));
  await club.collection("lineup").doc("current").set({
    formation: "F_4_2_3_1_WIDE", assignments, updatedAt: now, updatedAtFormatted: new Date(now).toISOString(), updatedBy: names[0],
  });
}

async function main() {
  const apply = process.argv.includes("--apply");
  const { auth, db } = connect();
  const secret = password();
  const existing = await findExisting(auth, db);
  console.log(`Project: ${PROJECT_ID}${emulated ? " (emulator)" : "  *** PRODUCTION ***"}`);
  console.log(existing.teamExists || existing.uids.length
    ? `Would reset the review team ${CLUB.name} (${TEAM_ID}) and its ${existing.uids.length} accounts.`
    : `Would create the review team ${CLUB.name} (${TEAM_ID}).`);
  console.log(`Accounts: ${ACCOUNTS[0].email} to ${ACCOUNTS.at(-1).email}, hosts: the first two.`);
  if (!apply) {
    console.log("\nNothing was changed. Run again with --apply to do it.");
    return;
  }

  console.log("\nRemoving the previous review team ...");
  await remove(auth, db, existing.uids);

  console.log("Creating accounts ...");
  const users = [];
  for (const account of ACCOUNTS) {
    const user = await auth.createUser({ email: account.email, password: secret, emailVerified: true, displayName: account.playerName });
    await auth.setCustomUserClaims(user.uid, { reviewAccount: true });
    users.push({ ...account, uid: user.uid });
  }
  // Stands in for ID tokens: the registry code gets the uid as "token" and checks the account itself.
  const identities = {
    verifyIdToken: async (uid) => ({
      uid, email: users.find((user) => user.uid === uid).email, email_verified: true, firebase: { sign_in_provider: "password" },
    }),
    getUser: (uid) => auth.getUser(uid),
  };

  console.log(`Registering ${CLUB.name} ...`);
  const [host, ...players] = users;
  await registry.registerTeam(db, identities, host.uid,
    { eaClubId: CLUB.id, platform: PLATFORM, displayName: CLUB.name, playerName: host.playerName },
    { verifyClub: async () => ({ verified: true, name: CLUB.name }) });
  await db.doc(`team_registry/${TEAM_ID}`).update({ reviewTeam: true });
  for (const player of players) {
    const { code } = await registry.createTeamInvitation(db, identities, host.uid, { teamId: TEAM_ID, playerName: player.playerName });
    await registry.redeemTeamInvitation(db, identities, player.uid, { code });
  }
  // A second host, so the team stays usable when a reviewer tries out account deletion.
  await registry.setTeamMemberRole(db, identities, host.uid, { teamId: TEAM_ID, memberId: players[0].uid, role: "host" });
  const names = users.map((user) => user.playerName);
  const withoutAccount = MEMBERS.map((member) => member.name).filter((name) => !names.includes(name));
  await registry.importTeamPlayers(db, identities, host.uid, { teamId: TEAM_ID, playerNames: withoutAccount });

  console.log("Adding ratings, a player of the day, calendar events and a lineup ...");
  await fillWithContent(db, names, Date.now());
  console.log(`\nDone. ${CLUB.name} is ready for review.`);
}

main().then(() => process.exit(0), (error) => {
  console.error(`\nStopped: ${error.message}`);
  process.exit(1);
});

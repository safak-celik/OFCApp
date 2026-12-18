const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const registry = require("./team-registry");
const { deleteApp, initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

// Team and account deletion against the Firestore emulator. Only Firebase Auth is faked.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const A = "pt_common-gen5_100";
const B = "pt_common-gen5_200";
const C = "pt_common-gen5_300";
const NOW = 1800000000000;
let db;
let app;
let deletedUsers;

const auth = {
  async verifyIdToken(uid) {
    return {
      uid, email: `${uid}@example.test`, email_verified: true,
      auth_time: uid === "stale" ? NOW / 1000 - 301 : NOW / 1000, firebase: { sign_in_provider: "password" },
    };
  },
  async getUser(uid) {
    return { uid, email: `${uid}@example.test`, emailVerified: true, disabled: false };
  },
  async deleteUser(uid) {
    deletedUsers.push(uid);
  },
};

before(() => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  app = initializeApp({ projectId }, "deletion-integration-tests");
  db = getFirestore(app);
});
beforeEach(async () => {
  if (!host) return;
  deletedUsers = [];
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
});
after(async () => {
  if (app) await deleteApp(app);
});

function integration(name, callback, options = {}) {
  test(name, { skip: !host, ...options }, callback);
}

async function seedTeam(id, people) {
  await db.doc(`team_registry/${id}`).set({ status: "active", displayName: id });
  for (const [uid, role] of Object.entries(people)) {
    await db.doc(`team_registry/${id}/members/${uid}`).set({ status: "active", role, playerId: `${uid}Player`, playerName: uid });
    await db.doc(`team_registry/${id}/players/${uid}Player`).set({ name: uid, accountId: uid });
    await db.doc(`account_teams/${uid}/memberships/${id}`).set({ status: "active", role, displayName: id });
  }
  await db.doc(`team_registry/${id}/invitations/inv`).set({ status: "active" });
  await db.doc(`team_invitation_codes/code-${id}`).set({ teamId: id });
  await db.doc(`team_registration_owners/owner_${id}`).set({ teamId: id, accountId: "owner" });
  await db.doc(`team_registration_emails/hash_${id}`).set({ teamId: id });
  await db.doc(`clubs/${id}/poll_rounds/1/user_ratings/someone`).set({ ratings: {} });
  await db.doc(`clubs/${id}/team_events/e1`).set({ type: "TRAINING" });
}

const exists = async (path) => (await db.doc(path).get()).exists;
const teamData = (id) => [
  `team_registry/${id}`, `team_registry/${id}/invitations/inv`, `team_invitation_codes/code-${id}`,
  `team_registration_owners/owner_${id}`, `team_registration_emails/hash_${id}`,
  `clubs/${id}/poll_rounds/1/user_ratings/someone`, `clubs/${id}/team_events/e1`,
];
async function assertGone(id) {
  for (const path of teamData(id)) assert.equal(await exists(path), false, `${path} should be deleted`);
}
async function assertIntact(id) {
  for (const path of teamData(id)) assert.equal(await exists(path), true, `${path} should still exist`);
  assert.equal((await db.doc(`team_registry/${id}`).get()).get("status"), "active");
}

const deleteTeam = (uid, teamId = A, confirmName = teamId, database = db) =>
  registry.deleteTeam(database, auth, uid, { teamId, confirmName });
const deleteAccount = (uid, deleteTeams = [], options = {}, database = db) =>
  registry.deleteAccount(database, auth, uid, { deleteTeams }, { now: () => NOW, ...options });
const rejects = (promise, code) => assert.rejects(promise, { name: "TeamRegistryError", code });

/** The real database, except that the first recursive delete of [path] fails like a dropped connection. */
function failingOnce(path) {
  let armed = true;
  return new Proxy(db, {
    get(target, property) {
      if (property === "recursiveDelete") {
        return async (ref) => {
          if (armed && ref.path === path) {
            armed = false;
            throw new Error("simulated outage");
          }
          return target.recursiveDelete(ref);
        };
      }
      const value = target[property];
      return typeof value === "function" ? value.bind(target) : value;
    },
  });
}

// Deleting a team

integration("deleting a team removes its registry entry, codes, reservations, feature data and membership indexes", async () => {
  await seedTeam(A, { host: "host", sam: "member" });
  await deleteTeam("host");
  await assertGone(A);
  assert.equal(await exists(`account_teams/host/memberships/${A}`), false);
  assert.equal(await exists(`account_teams/sam/memberships/${A}`), false);
});

integration("deleting a team leaves other teams untouched", async () => {
  await seedTeam(A, { host: "host" });
  await seedTeam(B, { host: "host" });
  await deleteTeam("host");
  await assertIntact(B);
  assert.equal(await exists(`account_teams/host/memberships/${B}`), true);
});

integration("only an active host of that team can delete it", async () => {
  await seedTeam(A, { host: "host", sam: "member", former: "host" });
  await seedTeam(B, { other: "host" });
  await db.doc(`team_registry/${A}/members/former`).update({ status: "removed" });
  for (const uid of ["sam", "former", "other", "stranger"]) await rejects(deleteTeam(uid), "not-host");
  await assertIntact(A);
});

integration("a team is not deleted without its exact name as confirmation", async () => {
  await seedTeam(A, { host: "host" });
  for (const name of ["", "wrong", B, null]) await rejects(deleteTeam("host", A, name), "confirmation-mismatch");
  await assertIntact(A);
});

integration("an early ea_ team keeps the club data it shares with legacy clubs until the cutover", async () => {
  const id = "ea_common-gen5_100";
  await seedTeam(id, { host: "host" });
  await deleteTeam("host", id);
  assert.equal(await exists(`team_registry/${id}`), false);
  assert.equal(await exists(`clubs/${id}/team_events/e1`), true);
});

integration("an early ea_ team loses its club data after the cutover", async () => {
  const id = "ea_common-gen5_100";
  await seedTeam(id, { host: "host" });
  await db.doc("team_registration_control/state").set({ legacyAccessDisabled: true });
  await deleteTeam("host", id);
  await assertGone(id);
});

integration("a team deletion that failed while removing club data can be retried", async () => {
  await seedTeam(A, { host: "host" });
  await assert.rejects(deleteTeam("host", A, A, failingOnce(`clubs/${A}`)), /simulated outage/);
  await deleteTeam("host");
  await assertGone(A);
});

for (const collection of ["players", "invitations"]) {
  integration(`a team deletion that failed while removing its ${collection} can be retried`, async () => {
    await seedTeam(A, { host: "host", sam: "member" });
    await assert.rejects(deleteTeam("host", A, A, failingOnce(`team_registry/${A}/${collection}`)), /simulated outage/);
    assert.equal(await exists(`team_registry/${A}/members/host`), true, "the host must stay able to retry");
    await deleteTeam("host");
    await assertGone(A);
    assert.equal(await exists(`account_teams/sam/memberships/${A}`), false);
  });
}

integration("a team that is stuck in deletion can only be finished by one of its hosts, with the confirmation", async () => {
  await seedTeam(A, { host: "host", sam: "member" });
  await db.doc(`team_registry/${A}`).update({ status: "deleting" });
  await rejects(deleteTeam("sam"), "not-host");
  await rejects(deleteTeam("stranger"), "not-host");
  await rejects(deleteTeam("host", A, "wrong"), "confirmation-mismatch");
  assert.equal(await exists(`clubs/${A}/team_events/e1`), true);
  await deleteTeam("host");
  await assertGone(A);
});

// Deleting an account

integration("the preview lists exactly the teams in which the account is the only host", async () => {
  await seedTeam(A, { alex: "host", sam: "member" });
  await seedTeam(B, { alex: "host", kim: "host" });
  await seedTeam(C, { robin: "host", alex: "member" });
  assert.deepEqual(await registry.previewAccountDeletion(db, auth, "alex"), {
    soleHostTeams: [{ teamId: A, displayName: A, memberCount: 2 }], membershipCount: 3,
  });
});

integration("the last host cannot delete their account without confirming the team deletion, and nothing changes", async () => {
  await seedTeam(A, { alex: "host", sam: "member" });
  await rejects(deleteAccount("alex"), "last-host");
  await assertIntact(A);
  assert.equal(await exists(`account_teams/alex/memberships/${A}`), true);
  assert.equal(await exists("account_push_revocations/alex"), false);
  assert.deepEqual(deletedUsers, []);
});

integration("confirming only one of two sole-host teams deletes neither", async () => {
  await seedTeam(A, { alex: "host" });
  await seedTeam(B, { alex: "host" });
  await rejects(deleteAccount("alex", [A]), "last-host");
  await assertIntact(A);
  await assertIntact(B);
});

integration("the last host's confirmed account deletion deletes the team", async () => {
  await seedTeam(A, { alex: "host", sam: "member" });
  await deleteAccount("alex", [A]);
  await assertGone(A);
  assert.equal(await exists(`account_teams/sam/memberships/${A}`), false);
  assert.deepEqual(deletedUsers, ["alex"]);
});

integration("listing a team in deleteTeams does not delete it unless the account is its only host", async () => {
  await seedTeam(A, { alex: "member", host: "host" });
  await seedTeam(B, { alex: "host", kim: "host" });
  await seedTeam(C, { robin: "host" });
  await deleteAccount("alex", [A, B, C]);
  for (const id of [A, B, C]) await assertIntact(id);
});

integration("an account in several teams leaves each of them in the right way", async () => {
  await seedTeam(A, { host: "host", alex: "member" });
  await seedTeam(B, { alex: "host", kim: "host" });
  await seedTeam(C, { alex: "host" });
  await deleteAccount("alex", [C]);
  for (const id of [A, B]) {
    await assertIntact(id);
    assert.equal((await db.doc(`team_registry/${id}/members/alex`).get()).get("status"), "removed");
    assert.equal((await db.doc(`team_registry/${id}/players/alexPlayer`).get()).get("accountId"), null);
  }
  await assertGone(C);
  assert.equal((await db.collection("account_teams/alex/memberships").get()).empty, true);
  assert.deepEqual(deletedUsers, ["alex"]);
});

integration("account deletion removes own disputes, reservations and attempt counters but not those of others", async () => {
  for (const uid of ["alex", "kim"]) {
    await db.doc(`team_disputes/${uid}`).set({ accountId: uid });
    await db.doc(`team_registration_owners/${uid}_team`).set({ accountId: uid });
    await db.doc(`team_invitation_attempts/${uid}`).set({ failures: 1 });
    await db.doc(`favorite_match_subscriptions/${uid}`).set({ clubs: {} });
  }
  await deleteAccount("alex");
  const paths = (uid) => [
    `team_disputes/${uid}`, `team_registration_owners/${uid}_team`, `team_invitation_attempts/${uid}`, `favorite_match_subscriptions/${uid}`,
  ];
  for (const path of paths("alex")) assert.equal(await exists(path), false, path);
  for (const path of paths("kim")) assert.equal(await exists(path), true, path);
});

// Feedback holds the account id, the player name and free text.

const feedback = (team, uid, id = "1") => `clubs/${team}/app_feedback/${id}_${uid}`;
async function writeFeedback(team, uid, id = "1") {
  await db.doc(feedback(team, uid, id)).set({ uid, playerName: uid, wishes: `text from ${uid}` });
}

integration("account deletion removes the feedback the account wrote, in all of its teams", async () => {
  await seedTeam(A, { host: "host", alex: "member" });
  await seedTeam(B, { host: "host", alex: "member" });
  await writeFeedback(A, "alex");
  await writeFeedback(A, "alex", "2");
  await writeFeedback(B, "alex");
  await deleteAccount("alex");
  for (const path of [feedback(A, "alex"), feedback(A, "alex", "2"), feedback(B, "alex")]) {
    assert.equal(await exists(path), false, path);
  }
});

integration("account deletion removes feedback from a team the account had already left", async () => {
  await seedTeam(A, { host: "host", alex: "member" });
  await writeFeedback(A, "alex");
  await registry.removeTeamMember(db, auth, "alex", { teamId: A, memberId: "alex" });
  assert.equal(await exists(`account_teams/alex/memberships/${A}`), false);
  await deleteAccount("alex");
  assert.equal(await exists(feedback(A, "alex")), false);
});

integration("account deletion removes feedback under a club that has no document of its own", async () => {
  await writeFeedback("some_old_club", "alex");
  assert.equal(await exists("clubs/some_old_club"), false);
  await deleteAccount("alex");
  assert.equal(await exists(feedback("some_old_club", "alex")), false);
});

integration("account deletion leaves the feedback of teammates alone", async () => {
  await seedTeam(A, { host: "host", alex: "member", kim: "member" });
  await writeFeedback(A, "alex");
  await writeFeedback(A, "kim");
  await deleteAccount("alex");
  assert.equal(await exists(feedback(A, "kim")), true);
  assert.equal(await exists(feedback(A, "host")), false);
  await assertIntact(A);
});

integration("a refused account deletion keeps the feedback", async () => {
  await seedTeam(A, { alex: "host", sam: "member" });
  await writeFeedback(A, "alex");
  await rejects(deleteAccount("alex"), "last-host");
  assert.equal(await exists(feedback(A, "alex")), true);
});

integration("the sign-in is not deleted while feedback could not be removed, so the deletion can be retried", async () => {
  await seedTeam(A, { host: "host", alex: "member" });
  await writeFeedback(A, "alex");
  let armed = true;
  const failing = new Proxy(db, {
    get(target, property) {
      if (property === "batch" && armed) {
        return () => ({ delete() {}, async commit() { armed = false; throw new Error("simulated outage"); } });
      }
      const value = target[property];
      return typeof value === "function" ? value.bind(target) : value;
    },
  });
  await assert.rejects(deleteAccount("alex", [], {}, failing), /simulated outage/);
  assert.deepEqual(deletedUsers, []);
  assert.equal(await exists(feedback(A, "alex")), true);
  await deleteAccount("alex");
  assert.equal(await exists(feedback(A, "alex")), false);
  assert.deepEqual(deletedUsers, ["alex"]);
});

integration("account deletion requires a sign-in within the last five minutes", async () => {
  await seedTeam(A, { stale: "host" });
  await rejects(deleteAccount("stale", [A]), "recent-sign-in-required");
  await assertIntact(A);
  assert.deepEqual(deletedUsers, []);
});

integration("an account deletion that failed at the auth step can be retried", async () => {
  await seedTeam(A, { host: "host", alex: "member" });
  const failingAuth = { ...auth, async deleteUser() { throw new Error("simulated outage"); } };
  await assert.rejects(registry.deleteAccount(db, failingAuth, "alex", {}, { now: () => NOW }), /simulated outage/);
  await deleteAccount("alex");
  assert.deepEqual(deletedUsers, ["alex"]);
  await assertIntact(A);
});

integration("an account deletion that failed while deleting a sole-host team finishes the team on retry", async () => {
  await seedTeam(A, { alex: "host", sam: "member" });
  await assert.rejects(deleteAccount("alex", [A], {}, failingOnce(`clubs/${A}`)), /simulated outage/);
  assert.deepEqual(deletedUsers, []);
  await deleteAccount("alex", [A]);
  await assertGone(A);
});

integration("a team stuck in deletion is listed for its host and needs confirmation when they delete their account", async () => {
  await seedTeam(A, { alex: "host", kim: "host" });
  await db.doc(`team_registry/${A}`).update({ status: "deleting" });
  assert.deepEqual((await registry.previewAccountDeletion(db, auth, "alex")).soleHostTeams.map((team) => team.teamId), [A]);
  await rejects(deleteAccount("alex"), "last-host");
  await deleteAccount("alex", [A]);
  await assertGone(A);
});

integration("two hosts deleting their accounts at the same time do not leave a team without a host", async () => {
  await seedTeam(A, { alex: "host", kim: "host", sam: "member" });
  let waiting = 0;
  let release;
  const bothArrived = new Promise((resolve) => { release = resolve; });
  // Holds each deletion before its first transaction until both got that far.
  const held = () => {
    let first = true;
    return new Proxy(db, {
      get(target, property) {
        if (property === "runTransaction") {
          return async (callback) => {
            if (first) {
              first = false;
              if (++waiting === 2) release();
              await bothArrived;
            }
            return target.runTransaction(callback);
          };
        }
        const value = target[property];
        return typeof value === "function" ? value.bind(target) : value;
      },
    });
  };
  const uids = ["alex", "kim"];
  const results = await Promise.allSettled(uids.map((uid) => deleteAccount(uid, [], {}, held())));
  const rejected = results.flatMap((result, index) => (result.status === "rejected" ? [[uids[index], result.reason]] : []));
  assert.equal(rejected.length, 1, "exactly one host must stay");
  const [[remaining, error]] = rejected;
  assert.equal(error.code, "last-host");
  assert.deepEqual(deletedUsers, uids.filter((uid) => uid !== remaining));
  // The refused deletion must not have changed anything about the account.
  const member = await db.doc(`team_registry/${A}/members/${remaining}`).get();
  assert.deepEqual([member.get("status"), member.get("role")], ["active", "host"]);
  assert.equal((await db.doc(`team_registry/${A}/players/${remaining}Player`).get()).get("accountId"), remaining);
  assert.equal(await exists(`account_teams/${remaining}/memberships/${A}`), true);
  assert.equal(await exists(`account_push_revocations/${remaining}`), false);
  await assertIntact(A);
});

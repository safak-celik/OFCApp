const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const registry = require("./team-registry");
const { deleteApp, initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

// Invitation and membership flows against the Firestore emulator. Only Firebase Auth is faked.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const teamId = "pt_common-gen5_100";
const otherTeamId = "pt_common-gen5_200";
const NOW = 1800000000000;
const HOUR = 60 * 60 * 1000;
const WEEK = 7 * 24 * HOUR;
const at = (ms) => () => ms;
let db;
let app;

const auth = {
  async verifyIdToken(uid) {
    return { uid, email: `${uid}@example.test`, email_verified: uid !== "unverified", firebase: { sign_in_provider: "password" } };
  },
  async getUser(uid) {
    return { uid, email: `${uid}@example.test`, emailVerified: uid !== "unverified", disabled: uid === "disabled" };
  },
};

before(() => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  app = initializeApp({ projectId }, "team-invitation-integration-tests");
  db = getFirestore(app);
});
beforeEach(async () => {
  if (!host) return;
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  await seedTeam(teamId, "First FC", "host");
  await seedTeam(otherTeamId, "Second FC", "other-host");
});
after(async () => {
  if (app) await deleteApp(app);
});

function integration(name, callback, options = {}) {
  test(name, { skip: !host, ...options }, callback);
}

async function seedTeam(id, displayName, uid) {
  await db.doc(`team_registry/${id}`).set({ status: "active", displayName });
  await db.doc(`team_registry/${id}/players/${uid}Player`).set({ name: uid, accountId: uid });
  await db.doc(`team_registry/${id}/members/${uid}`).set({ status: "active", role: "host", playerId: `${uid}Player`, playerName: uid });
  await db.doc(`account_teams/${uid}/memberships/${id}`).set({ status: "active", role: "host", displayName });
}

const invite = (input = { playerName: "Sam" }, uid = "host", now = NOW) =>
  registry.createTeamInvitation(db, auth, uid, { teamId, ...input }, at(now));
const redeem = (code, uid = "sam", now = NOW) => registry.redeemTeamInvitation(db, auth, uid, { code }, at(now));
const revoke = (invitationId, uid = "host", id = teamId) => registry.revokeTeamInvitation(db, auth, uid, { teamId: id, invitationId });
const remove = (memberId, uid = "host") => registry.removeTeamMember(db, auth, uid, { teamId, memberId }, at(NOW));
const setRole = (memberId, role, uid = "host") => registry.setTeamMemberRole(db, auth, uid, { teamId, memberId, role });
const preview = (code, ip = "10.0.0.1", now = NOW) => registry.previewTeamInvitation(db, { code }, { ip, now: at(now) });
const rejects = (promise, code) => assert.rejects(promise, { name: "TeamRegistryError", code });
const data = async (path) => (await db.doc(path).get()).data();

async function join(uid, playerName) {
  const invitation = await invite({ playerName });
  await redeem(invitation.code, uid);
  return invitation;
}

// Creating

integration("a host invitation creates an unclaimed player and stores the code only as a hash", async () => {
  const result = await invite();
  assert.match(result.code, /^[A-HJ-NP-Z2-9]{10}$/);
  assert.equal(result.expiresAtMs, NOW + WEEK);
  assert.equal((await data(`team_registry/${teamId}/players/${result.playerId}`)).accountId, null);
  const invitation = await data(`team_registry/${teamId}/invitations/${result.invitationId}`);
  assert.equal(invitation.status, "active");
  assert.equal(JSON.stringify(invitation).includes(result.code), false);
  const codes = await db.collection("team_invitation_codes").get();
  assert.equal(codes.size, 1);
  assert.equal(codes.docs[0].id.includes(result.code), false);
  assert.equal(JSON.stringify(codes.docs[0].data()).includes(result.code), false);
});

integration("only an active host of this team can create invitations", async () => {
  await join("sam", "Sam");
  for (const uid of ["sam", "stranger", "other-host"]) {
    await rejects(invite({ playerName: "Intruder" }, uid), "not-host");
  }
});

integration("unverified and disabled accounts can neither create nor redeem", async () => {
  const { code } = await invite();
  for (const uid of ["unverified", "disabled"]) {
    await rejects(invite({ playerName: "Alex" }, uid), "unauthenticated");
    await rejects(redeem(code, uid), "unauthenticated");
  }
});

integration("a team that is being deleted accepts no invitations or redemptions", async () => {
  const { code } = await invite();
  await db.doc(`team_registry/${teamId}`).update({ status: "deleting" });
  await rejects(invite({ playerName: "Alex" }), "team-not-found");
  await rejects(redeem(code), "invitation-invalid");
});

integration("an existing player name cannot be invited as a new player", async () => {
  await invite();
  await rejects(invite(), "player-exists");
});

for (const [existing, attempted] of [["Robin", "robin"], ["robin", "ROBIN"], ["Max Power", "maxpower"], ["MaxPower", "max  power"]]) {
  integration(`"${attempted}" cannot be invited next to "${existing}"`, async () => {
    await invite({ playerName: existing });
    await rejects(invite({ playerName: attempted }), "player-exists");
    assert.equal((await db.collection(`team_registry/${teamId}/players`).where("accountId", "==", null).get()).size, 1);
  });
}

integration("two spellings of one name invited at the same time create one player", async () => {
  await Promise.allSettled(["Robin", "robin", "ROBIN"].map((playerName) => invite({ playerName })));
  assert.equal((await db.collection(`team_registry/${teamId}/players`).where("accountId", "==", null).get()).size, 1);
});

integration("the same name can exist in two different teams", async () => {
  await db.doc(`team_registry/${otherTeamId}/players/foreign`).set({ name: "Robin", accountId: null });
  assert.ok((await invite({ playerName: "Robin" })).code);
});

integration("the roster import skips names that differ only in case or whitespace", async () => {
  await invite({ playerName: "Max Power" });
  const result = await registry.importTeamPlayers(db, auth, "host", { teamId, playerNames: ["maxpower", "MAX POWER", "Kim", "k im"] });
  assert.deepEqual(result, { created: 1, skipped: 3 });
});

integration("a claimed player profile cannot be invited again", async () => {
  const { playerId } = await join("sam", "Sam");
  await rejects(invite({ playerId }), "player-already-claimed");
});

integration("a player id from another team cannot be invited", async () => {
  await rejects(invite({ playerId: "otherhostPlayer" }), "invalid-argument");
  await db.doc(`team_registry/${otherTeamId}/players/foreign`).set({ name: "Foreign", accountId: null });
  await rejects(invite({ playerId: "foreign" }), "invalid-argument");
});

// Redeeming

integration("redeeming joins as member, claims the player and consumes the code", async () => {
  const invitation = await invite();
  assert.deepEqual(await redeem(invitation.code), { teamId, displayName: "First FC", playerName: "Sam" });
  const member = await data(`team_registry/${teamId}/members/sam`);
  assert.deepEqual([member.role, member.status, member.playerId], ["member", "active", invitation.playerId]);
  assert.equal((await data(`account_teams/sam/memberships/${teamId}`)).role, "member");
  assert.equal((await data(`team_registry/${teamId}/players/${invitation.playerId}`)).accountId, "sam");
  assert.equal((await data(`team_registry/${teamId}/invitations/${invitation.invitationId}`)).status, "redeemed");
  assert.equal((await db.collection("team_invitation_codes").get()).empty, true);
  assert.equal(await data(`team_registry/${otherTeamId}/members/sam`), undefined);
});

integration("codes are accepted in lower case and with separators", async () => {
  const { code } = await invite();
  const typed = ` ${code.slice(0, 5).toLowerCase()}-${code.slice(5).toLowerCase()} `;
  assert.equal((await redeem(typed)).teamId, teamId);
});

integration("a code works only once", async () => {
  const { code } = await invite();
  await redeem(code, "sam");
  await rejects(redeem(code, "alex"), "invitation-invalid");
  assert.equal(await data(`team_registry/${teamId}/members/alex`), undefined);
});

integration("of several accounts redeeming the same code at once exactly one joins", async () => {
  const { code } = await invite();
  const uids = ["racer1", "racer2", "racer3", "racer4", "racer5"];
  const results = await Promise.allSettled(uids.map((uid) => redeem(code, uid)));
  assert.equal(results.filter((result) => result.status === "fulfilled").length, 1);
  const members = await db.collection(`team_registry/${teamId}/members`).where("role", "==", "member").get();
  assert.equal(members.size, 1);
});

integration("a code is valid up to its expiry and not a millisecond longer", async () => {
  const first = await invite();
  await rejects(redeem(first.code, "sam", NOW + WEEK + 1), "invitation-expired");
  assert.equal(await data(`team_registry/${teamId}/members/sam`), undefined);
  assert.equal((await redeem(first.code, "sam", NOW + WEEK)).teamId, teamId);
});

integration("a revoked code cannot be redeemed", async () => {
  const { code, invitationId } = await invite();
  await revoke(invitationId);
  await rejects(redeem(code), "invitation-invalid");
});

integration("a new invitation for the same player replaces the old code", async () => {
  const first = await invite();
  const second = await invite({ playerId: first.playerId });
  await rejects(redeem(first.code), "invitation-invalid");
  assert.equal((await redeem(second.code)).playerName, "Sam");
});

integration("an active member cannot take a second player profile, and the code stays usable", async () => {
  await join("sam", "Sam");
  const second = await invite({ playerName: "Alex" });
  await rejects(redeem(second.code, "sam"), "already-member");
  assert.equal((await redeem(second.code, "alex")).playerName, "Alex");
});

integration("a code is rejected if its player was claimed in the meantime", async () => {
  const { code, playerId } = await invite();
  await db.doc(`team_registry/${teamId}/players/${playerId}`).update({ accountId: "someone" });
  await rejects(redeem(code), "invitation-invalid");
});

// Revoking

integration("members and hosts of other teams cannot revoke an invitation", async () => {
  await join("sam", "Sam");
  const { invitationId } = await invite({ playerName: "Alex" });
  await rejects(revoke(invitationId, "sam"), "not-host");
  await rejects(revoke(invitationId, "other-host"), "not-host");
  await rejects(revoke(invitationId, "other-host", otherTeamId), "invitation-invalid");
  assert.equal((await data(`team_registry/${teamId}/invitations/${invitationId}`)).status, "active");
});

// Membership changes

integration("removing a member ends the membership and frees the player for a new invitation", async () => {
  const { playerId } = await join("sam", "Sam");
  await remove("sam");
  assert.equal((await data(`team_registry/${teamId}/members/sam`)).status, "removed");
  assert.equal(await data(`account_teams/sam/memberships/${teamId}`), undefined);
  const again = await invite({ playerId });
  assert.equal((await redeem(again.code, "alex")).playerName, "Sam");
});

integration("a member can leave but cannot remove others", async () => {
  await join("sam", "Sam");
  await join("alex", "Alex");
  await rejects(remove("alex", "sam"), "not-host");
  await remove("sam", "sam");
  assert.equal((await data(`team_registry/${teamId}/members/sam`)).status, "removed");
});

integration("a member cannot promote themselves", async () => {
  await join("sam", "Sam");
  await rejects(setRole("sam", "host", "sam"), "not-host");
  assert.equal((await data(`team_registry/${teamId}/members/sam`)).role, "member");
});

integration("a host of another team cannot change roles or remove members here", async () => {
  await join("sam", "Sam");
  await rejects(setRole("sam", "host", "other-host"), "not-host");
  await rejects(remove("sam", "other-host"), "not-host");
});

integration("the last host can neither leave nor be demoted", async () => {
  await rejects(remove("host"), "last-host");
  await rejects(setRole("host", "member"), "last-host");
});

integration("two hosts demoting each other at once leave one host", async () => {
  await join("sam", "Sam");
  await setRole("sam", "host");
  await Promise.allSettled([setRole("sam", "member", "host"), setRole("host", "member", "sam")]);
  const hosts = await db.collection(`team_registry/${teamId}/members`).where("role", "==", "host").where("status", "==", "active").get();
  assert.equal(hosts.size, 1);
});

integration("a removed host cannot return with an invitation they created before", async () => {
  await join("sam", "Sam");
  await setRole("sam", "host");
  const stashed = await invite({ playerName: "Backdoor" }, "sam");
  await remove("sam");
  await assert.rejects(redeem(stashed.code, "sam"));
  assert.notEqual((await data(`team_registry/${teamId}/members/sam`)).status, "active");
});

integration("a demoted host's invitations stay invalid even after they are promoted again", async () => {
  await join("sam", "Sam");
  await setRole("sam", "host");
  const stashed = await invite({ playerName: "Alex" }, "sam");
  const unaffected = await invite({ playerName: "Kim" });
  await setRole("sam", "member");
  assert.equal((await data(`team_registry/${teamId}/invitations/${stashed.invitationId}`)).status, "revoked");
  await setRole("sam", "host");
  await rejects(redeem(stashed.code, "alex"), "invitation-invalid");
  assert.equal((await redeem(unaffected.code, "kim")).playerName, "Kim");
});

integration("an invitation whose creator is no longer an active host is invalid for redeeming and previewing", async () => {
  await join("sam", "Sam");
  await setRole("sam", "host");
  const { code } = await invite({ playerName: "Alex" }, "sam");
  // Written directly, like invitations left behind before removals started revoking them.
  for (const change of [{ role: "member" }, { role: "host", status: "removed" }]) {
    await db.doc(`team_registry/${teamId}/members/sam`).update(change);
    await rejects(preview(code), "invitation-invalid");
    await rejects(redeem(code, "alex"), "invitation-invalid");
  }
});

integration("deleting a host's account revokes the invitations they created", async () => {
  await join("sam", "Sam");
  await setRole("sam", "host");
  const { invitationId } = await invite({ playerName: "Alex" }, "sam");
  const deletingAuth = {
    async verifyIdToken(uid) {
      return { uid, auth_time: NOW / 1000, firebase: { sign_in_provider: "password" } };
    },
    async deleteUser() {},
  };
  await registry.deleteAccount(db, deletingAuth, "sam", {}, { now: at(NOW) });
  assert.equal((await data(`team_registry/${teamId}/invitations/${invitationId}`)).status, "revoked");
});

// Rate limits

integration("ten failed redemptions lock the account for an hour, even for a valid code", async () => {
  const { code } = await invite();
  for (let i = 0; i < 10; i++) await rejects(redeem("AAAAAAAAAA"), "invitation-invalid");
  await rejects(redeem(code, "sam", NOW + HOUR), "too-many-attempts");
  assert.equal((await redeem(code, "sam", NOW + HOUR + 1)).teamId, teamId);
});

integration("parallel guesses cannot exceed the failed redemption limit", async () => {
  const results = await Promise.allSettled(Array.from({ length: 30 }, () => redeem("AAAAAAAAAA")));
  const evaluated = results.filter((result) => result.reason?.code === "invitation-invalid").length;
  assert.ok(evaluated <= 10, `${evaluated} guesses were evaluated`);
});

integration("successful redemptions and already-member answers do not count as failed attempts", async () => {
  const first = await invite();
  const second = await invite({ playerName: "Alex" });
  for (let i = 0; i < 9; i++) await rejects(redeem("AAAAAAAAAA"), "invitation-invalid");
  await redeem(first.code);
  for (let i = 0; i < 3; i++) await rejects(redeem(second.code), "already-member");
  assert.equal((await data("team_invitation_attempts/sam")).failures, 9);
});

// Preview before sign-in

integration("parallel guesses cannot exceed the failed preview limit", async () => {
  const results = await Promise.allSettled(Array.from({ length: 50 }, () => preview("AAAAAAAAAA")));
  const evaluated = results.filter((result) => result.reason?.code === "invitation-invalid").length;
  assert.ok(evaluated <= 20, `${evaluated} guesses were evaluated`);
});

integration("successful previews do not count as failed attempts", async () => {
  const { code } = await invite();
  for (let i = 0; i < 25; i++) assert.deepEqual(await preview(code), { teamName: "First FC" });
  assert.equal((await db.collection("team_invitation_preview_attempts").get()).empty, true);
});

integration("the preview reveals only the team name and consumes nothing", async () => {
  const { code } = await invite();
  assert.deepEqual(await preview(code), { teamName: "First FC" });
  assert.equal((await redeem(code)).teamId, teamId);
});

integration("the preview rejects expired and revoked codes", async () => {
  const { code, invitationId } = await invite();
  await rejects(preview(code, "10.0.0.1", NOW + WEEK + 1), "invitation-expired");
  await revoke(invitationId);
  await rejects(preview(code), "invitation-invalid");
});

integration("twenty failed previews lock that address only", async () => {
  const { code } = await invite();
  for (let i = 0; i < 20; i++) await rejects(preview("AAAAAAAAAA"), "invitation-invalid");
  await rejects(preview(code), "too-many-attempts");
  assert.deepEqual(await preview(code, "10.0.0.2"), { teamName: "First FC" });
});

// Disputes

const dispute = (uid = "claimant") => registry.reportTeamDispute(db, auth, uid, { eaClubId: "100", platform: "common-gen5", message: "Das ist eigentlich mein Club." });

integration("an account can have three open disputes", async () => {
  for (let i = 0; i < 3; i++) await dispute();
  await rejects(dispute(), "dispute-limit");
  assert.ok((await dispute("someone-else")).disputeId);
});

integration("closed disputes do not count against the limit", async () => {
  for (let i = 0; i < 3; i++) {
    const { disputeId } = await dispute();
    await db.doc(`team_disputes/${disputeId}`).update({ status: "closed" });
  }
  assert.ok((await dispute()).disputeId);
});

integration("parallel disputes cannot exceed the limit", async () => {
  await Promise.allSettled(Array.from({ length: 15 }, () => dispute()));
  assert.equal((await db.collection("team_disputes").get()).size, 3);
});

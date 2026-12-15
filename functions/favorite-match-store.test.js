const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const { FirestoreMatchStore, runOnce, parseMatches } = require("./favorite-match-collector");

const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const now = 1800000000000;
const club = { clubId: "100", platform: "common-gen5", displayName: "First FC", activationId: "activation-1" };
const otherClub = { ...club, clubId: "200", displayName: "Second FC" };
let db;
let app;
let store;
const log = { info() {}, error() {} };

before(async () => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  const admin = require("firebase-admin");
  app = admin.initializeApp({ projectId }, "favorite-match-integration-tests");
  db = app.firestore();
});
beforeEach(async () => {
  if (!host) return;
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  store = new FirestoreMatchStore(db, "collector-1");
});
after(async () => {
  if (app) await app.delete();
});

function integration(name, callback) {
  test(name, { skip: !host }, callback);
}
function rawMatch(id) {
  return {
    matchId: id, timestamp: (now - 1000) / 1000,
    clubs: { "100": { goals: "3", details: { name: "First FC" } }, "200": { goals: "1", details: { name: "Second FC" } } },
  };
}
function values(...clubs) {
  return { clubs: Object.fromEntries(clubs.map((entry) => [`ea_${entry.platform}_${entry.clubId}`, entry])) };
}
const device = "account_push/user/devices/device-1";
async function seed(clubs = [club]) {
  await db.doc(device).set({ token: "token-1", platform: "android", updatedAtMs: 1 });
  await db.doc("favorite_match_subscriptions/user").set(values(...clubs));
}
function jwt(uid, personal = false) {
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString("base64url");
  return `${encode({ alg: "none", typ: "JWT" })}.${encode({
    sub: uid, user_id: uid, aud: projectId, iss: `https://securetoken.google.com/${projectId}`,
    iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600,
    email_verified: personal,
    firebase: { sign_in_provider: personal ? "password" : "anonymous", identities: {} },
  })}.`;
}
function field(value) {
  if (typeof value === "string") return { stringValue: value };
  if (typeof value === "number") return { integerValue: String(value) };
  if (typeof value === "boolean") return { booleanValue: value };
  return { mapValue: { fields: Object.fromEntries(Object.entries(value).map(([key, entry]) => [key, field(entry)])) } };
}
async function writeAs(path, data, uid = "user", personal = true) {
  return fetch(`http://${host}/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
    method: "PATCH",
    headers: { Authorization: `Bearer ${jwt(uid, personal)}`, "Content-Type": "application/json" },
    body: JSON.stringify({ fields: Object.fromEntries(Object.entries(data).map(([key, value]) => [key, field(value)])) }),
  });
}

integration("rules permit only own subscriptions of verified personal accounts", async () => {
  assert.equal((await writeAs("favorite_match_subscriptions/user", values(club), "user", false)).status, 403);
  await seed();
  assert.equal((await writeAs("favorite_match_subscriptions/user", values(club))).status, 200);
  assert.equal((await writeAs("favorite_match_subscriptions/another-user", values(club))).status, 403);
  assert.equal((await writeAs("favorite_match_subscriptions/user", values())).status, 200);
});

integration("rules validate every entry, exact club key and the two-subscription limit", async () => {
  await seed();
  const two = Array.from({ length: 2 }, (_, index) => ({ ...club, clubId: String(index + 1) }));
  assert.equal((await writeAs("favorite_match_subscriptions/user", values(...two))).status, 200);
  assert.equal((await writeAs("favorite_match_subscriptions/user", values(...two, { ...club, clubId: "3" }))).status, 403);
  for (const change of [
    { clubId: "../100" }, { clubId: 100 }, { platform: "unknown" }, { platform: true },
    { activationId: "" }, { activationId: 1 }, { displayName: "" }, { displayName: true }, { displayName: "a".repeat(121) },
    { extra: "invalid" },
  ]) {
    assert.equal((await writeAs("favorite_match_subscriptions/user", values({ ...club, ...change }))).status, 403);
    assert.equal((await writeAs("favorite_match_subscriptions/user", values(two[0], { ...two[1], ...change }))).status, 403);
  }
  assert.equal((await writeAs("favorite_match_subscriptions/user", { clubs: { wrong_key: club } })).status, 403);
  assert.equal((await writeAs("favorite_match_subscriptions/user", { ...values(club), uid: "another-user" })).status, 403);
});

integration("checkpoint, outbox and collector control are inaccessible to clients", async () => {
  await seed();
  for (const collection of ["favorite_match_tracking", "favorite_match_deliveries", "favorite_match_control"]) {
    assert.equal((await writeAs(`${collection}/test`, { enabled: true })).status, 403);
    await db.doc(`${collection}/test`).set({ enabled: true });
    const response = await fetch(`http://${host}/v1/projects/${projectId}/databases/(default)/documents/${collection}/test`, {
      headers: { Authorization: `Bearer ${jwt("user")}` },
    });
    assert.equal(response.status, 403);
  }

  const {
    registerTeam, TeamRegistryError, createTeamInvitation, previewTeamInvitation, teamRegistrationQuota,
    checkTeamAvailability,
  } = require("./team-registry");
  const users = {
    host: "host@example.test", duplicate: "HOST@example.test", another: "another@example.test",
    racer1: "racer1@example.test", racer2: "racer2@example.test",
    same1: "same@example.test", same2: "SAME@example.test",
  };
  const auth = {
    async verifyIdToken(uid, checkRevoked) {
      assert.equal(checkRevoked, true);
      return {
        uid, email: users[uid], email_verified: true, firebase: { sign_in_provider: "password" },
      };
    },
    async getUser(uid) {
      return { uid, email: users[uid], emailVerified: true, disabled: false };
    },
  };
  const teamInput = (id) => ({
    eaClubId: id, platform: "common-gen5", displayName: "Team", playerName: "Player",
  });
  const errorCode = (code) => (error) => error instanceof TeamRegistryError && error.code === code;
  await assert.rejects(registerTeam(db, auth, "host", teamInput("1")), errorCode("registration-unavailable"));
  await db.doc("team_registration_control/state").set({ enabled: true, legacyResetComplete: true });
  await assert.rejects(registerTeam(db, auth, "host", teamInput("1")), errorCode("registration-unavailable"));
  await db.doc("team_registration_control/state").set({
    enabled: true, legacyResetComplete: true, legacyAccessDisabled: true,
  });
  for (const change of [
    { email_verified: false }, { firebase: { sign_in_provider: "anonymous" } }, { email: "other@example.test" },
  ]) {
    const invalidAuth = {
      ...auth,
      async verifyIdToken(uid, checkRevoked) { return { ...await auth.verifyIdToken(uid, checkRevoked), ...change }; },
    };
    await assert.rejects(registerTeam(db, invalidAuth, "host", teamInput("1")), errorCode("unauthenticated"));
  }
  await assert.rejects(registerTeam(db, {
    ...auth,
    async getUser(uid) { return { ...await auth.getUser(uid), disabled: true }; },
  }, "host", teamInput("1")), errorCode("unauthenticated"));
  const registration = await registerTeam(db, auth, "host", teamInput("0001"));
  assert.equal(registration.teamId, "pt_common-gen5_1");
  await assert.rejects(registerTeam(db, auth, "another", teamInput("1")), errorCode("team-already-registered"));
  // Up to two teams per account; the same email address (other account) shares that limit.
  await registerTeam(db, auth, "host", teamInput("2"));
  await assert.rejects(registerTeam(db, auth, "host", teamInput("6")), errorCode("owner-already-registered"));
  await assert.rejects(registerTeam(db, auth, "duplicate", teamInput("6")), errorCode("owner-already-registered"));
  const race = await Promise.allSettled([
    registerTeam(db, auth, "racer1", teamInput("3")),
    registerTeam(db, auth, "racer2", teamInput("3")),
  ]);
  assert.equal(race.filter((result) => result.status === "fulfilled").length, 1);
  assert.equal(race.filter((result) => result.status === "rejected" && errorCode("team-already-registered")(result.reason)).length, 1);
  const emailRace = await Promise.allSettled([
    registerTeam(db, auth, "same1", teamInput("4")),
    registerTeam(db, auth, "same2", teamInput("5")),
    registerTeam(db, auth, "same1", teamInput("7")),
  ]);
  // Three attempts with one email address at the same time: exactly two get through.
  assert.equal(emailRace.filter((result) => result.status === "fulfilled").length, 2);
  assert.equal(emailRace.filter((result) => result.status === "rejected" && errorCode("owner-already-registered")(result.reason)).length, 1);

  // A club that is already registered is known as soon as it is picked.
  const club = (eaClubId) => ({ eaClubId, platform: "common-gen5" });
  assert.deepEqual(await checkTeamAvailability(db, auth, "another", club("1")), { available: false });
  assert.deepEqual(await checkTeamAvailability(db, auth, "another", club("0001")), { available: false });
  assert.deepEqual(await checkTeamAvailability(db, auth, "another", club("987654")), { available: true });
  await assert.rejects(checkTeamAvailability(db, auth, "another", { eaClubId: "x", platform: "common-gen5" }), errorCode("invalid-argument"));

  // Remaining registrations are shown before the wizard starts.
  assert.deepEqual(await teamRegistrationQuota(db, auth, "host"), { used: 2, max: 2 });
  assert.deepEqual(await teamRegistrationQuota(db, auth, "racer1"), { used: 1, max: 2 });
  assert.deepEqual(await teamRegistrationQuota(db, auth, "another"), { used: 0, max: 2 });

  // A code can be looked up without an account; only the team name comes back and nothing is consumed.
  const invitation = await createTeamInvitation(db, auth, "host", { teamId: registration.teamId, playerName: "Sam" });
  assert.deepEqual(await previewTeamInvitation(db, { code: invitation.code }, { ip: "203.0.113.5" }), {
    teamName: "Team",
  });
  assert.deepEqual(await previewTeamInvitation(db, { code: invitation.code }, { ip: "203.0.113.5" }), {
    teamName: "Team",
  });
  await assert.rejects(previewTeamInvitation(db, { code: "AAAAAAAAAA" }), errorCode("invitation-invalid"));
  await assert.rejects(previewTeamInvitation(db, { code: "short" }), errorCode("invitation-invalid"));
  await assert.rejects(
    previewTeamInvitation(db, { code: invitation.code }, { now: () => Date.now() + 8 * 24 * 60 * 60 * 1000 }),
    errorCode("invitation-expired"),
  );
  // Guessing from one address is blocked after too many unknown codes.
  for (let attempt = 0; attempt < 20; attempt += 1) {
    await assert.rejects(previewTeamInvitation(db, { code: "BBBBBBBBBB" }, { ip: "198.51.100.9" }), errorCode("invitation-invalid"));
  }
  await assert.rejects(
    previewTeamInvitation(db, { code: invitation.code }, { ip: "198.51.100.9" }), errorCode("too-many-attempts"),
  );

  const api = `http://${host}/v1/projects/${projectId}/databases/(default)/documents`;
  const requestAs = (method, path, uid, personal = true) => fetch(`${api}/${path}`, {
    method,
    headers: { Authorization: ["Bearer", jwt(uid, personal)].join(" "), "Content-Type": "application/json" },
    ...(method === "PATCH" ? { body: JSON.stringify({ fields: { role: { stringValue: "host" } } }) } : {}),
  });
  const teamPath = `team_registry/${registration.teamId}`;
  const ownIndex = `account_teams/host/memberships/${registration.teamId}`;
  const secondTeam = "team_registry/ea_common-gen4_7";
  await db.doc(secondTeam).set({ status: "active" });
  await db.doc(`${secondTeam}/members/host`).set({ status: "active", role: "member", playerName: "Player" });
  await db.doc("account_teams/host/memberships/ea_common-gen4_7").set({ status: "active" });
  assert.equal((await requestAs("GET", teamPath, "host")).status, 200);
  assert.equal((await requestAs("GET", secondTeam, "host")).status, 200);
  assert.equal((await requestAs("GET", `${teamPath}/members/host`, "host")).status, 200);
  assert.equal((await requestAs("GET", `${teamPath}/players/${registration.playerId}`, "host")).status, 200);
  assert.equal((await requestAs("GET", ownIndex, "host")).status, 200);
  assert.equal((await requestAs("GET", teamPath, "another")).status, 403);
  assert.equal((await requestAs("GET", teamPath, "host", false)).status, 403);
  assert.equal((await requestAs("GET", ownIndex, "another")).status, 403);
  for (const path of [
    teamPath, `${teamPath}/members/host`, `${teamPath}/players/${registration.playerId}`, ownIndex,
    "team_registration_owners/host", "team_registration_control/state", "team_registration_emails/arbitrary",
  ]) {
    assert.equal((await requestAs("PATCH", path, "host")).status, 403);
    assert.equal((await requestAs("DELETE", path, "host")).status, 403);
  }
  assert.equal((await requestAs("GET", "team_registration_owners/host", "host")).status, 403);
  assert.equal((await requestAs("GET", "team_registration_control/state", "host")).status, 403);
  await db.doc(`${teamPath}/members/host`).update({ status: "inactive" });
  assert.equal((await requestAs("GET", teamPath, "host")).status, 403);
});

integration("complete collector cycle baselines history then sends only unseen results", async () => {
  await seed();
  let ids = ["1"];
  const sent = [];
  const options = {
    store, now: () => now, log,
    messaging: { async send(message) { sent.push(message); } },
    fetcher: async (url) => ({
      ok: true,
      json: async () => url.pathname.endsWith("/currentSeasonLeaderboard/search")
        ? [{ clubId: "100", currentDivision: 4 }]
        : url.searchParams.get("matchType") === "leagueMatch" ? ids.map(rawMatch) : [],
    }),
  };
  await runOnce(options);
  assert.equal(sent.length, 0);
  ids = ["1", "2", "3"];
  await runOnce(options);
  assert.equal(sent.length, 2);
  assert.deepEqual(sent.map((message) => message.data.matchId).sort(), ["2", "3"]);
  await runOnce(options);
  assert.equal(sent.length, 2);
  const deliveries = await db.collection("favorite_match_deliveries").get();
  assert.equal(deliveries.size, 2);
  assert.ok(deliveries.docs.every((doc) => doc.data().status === "sent" && doc.data().purgeAfter));
});

integration("two favorited opponents create one queue entry with both authorizations", async () => {
  await seed([club, otherClub]);
  await store.acquireLease(now);
  const watchers = await store.loadWatchers();
  const parsed = parseMatches([rawMatch("1")], "100", "common-gen5", "leagueMatch");
  for (const watcher of watchers) await store.commitPoll(`${watcher.key}_leagueMatch`, [], [watcher], now);
  for (const watcher of watchers) await store.commitPoll(`${watcher.key}_leagueMatch`, parsed, [watcher], now);
  const deliveries = await store.pendingDeliveries(now);
  assert.equal(deliveries.length, 1);
  assert.equal(deliveries[0].subscriptions.length, 2);
  await db.doc("favorite_match_subscriptions/user").set(values(otherClub));
  const claimed = await store.claimDelivery(deliveries[0].id, now);
  assert.equal(claimed.subscription.key, "ea_common-gen5_200");
});

integration("division changes share the durable outbox, survive retries and cancel after muting", async () => {
  await seed();
  await store.acquireLease(now);
  const watchers = await store.loadWatchers();
  await store.commitDivisionPoll(watchers[0].key, 4, watchers, now);
  assert.equal((await store.pendingDeliveries(now)).length, 0);
  await store.commitDivisionPoll(watchers[0].key, 3, watchers, now + 1);
  await store.commitDivisionPoll(watchers[0].key, 3, watchers, now + 2);
  const queued = await store.pendingDeliveries(now + 2);
  assert.equal(queued.length, 1);
  assert.equal(queued[0].divisionChange.previousDivision, 4);
  const claimed = await store.claimDelivery(queued[0].id, now + 2);
  assert.deepEqual(claimed.tokens, ["token-1"]);
  await store.completeDelivery(claimed, "pending", now + 2, "messaging/server-unavailable");
  const retryAt = (await db.doc(`favorite_match_deliveries/${queued[0].id}`).get()).data().nextAttemptAt;
  await store.acquireLease(retryAt);
  assert.ok(await store.claimDelivery(queued[0].id, retryAt));
  await store.commitDivisionPoll(watchers[0].key, 1, watchers, retryAt);
  await db.doc("favorite_match_subscriptions/user").set(values());
  const elite = (await store.pendingDeliveries(retryAt)).find(entry => entry.divisionChange.currentDivision === 1);
  assert.equal(await store.claimDelivery(elite.id, retryAt), null);
  assert.equal((await db.doc(`favorite_match_deliveries/${elite.id}`).get()).data().status, "cancelled");
});

integration("invalid division responses preserve checkpoints while match processing continues", async () => {
  await seed();
  await store.acquireLease(now);
  const watchers = await store.loadWatchers();
  await store.commitDivisionPoll(watchers[0].key, 4, watchers, now);
  await store.releaseLease();
  await assert.rejects(runOnce({
    store, now: () => now + 1, log,
    messaging: { async send() { assert.fail("No event should be sent"); } },
    fetcher: async () => ({ ok: true, json: async () => [] }),
  }), /1 favorite match operation/);
  const checkpoint = (await db.doc(`favorite_match_tracking/${watchers[0].key}_division`).get()).data();
  assert.equal(checkpoint.currentDivision, 4);
  assert.equal(checkpoint.lastSuccessfulPollAt, now);
  assert.ok((await db.doc(`favorite_match_tracking/${watchers[0].key}_leagueMatch`).get()).exists);
});

integration("division collector cycle sends promotion and Elite once using the existing message pipeline", async () => {
  await seed();
  let division = 4;
  const sent = [];
  const options = {
    store, now: () => now, log,
    messaging: { async send(message) { sent.push(message); } },
    fetcher: async url => ({
      ok: true, json: async () => url.pathname.endsWith("/currentSeasonLeaderboard/search")
        ? [{ clubId: "100", currentDivision: division }] : [],
    }),
  };
  await runOnce(options);
  assert.equal(sent.length, 0);
  division = 3;
  await runOnce(options);
  await runOnce(options);
  assert.equal(sent.length, 1);
  assert.equal(sent[0].notification.body, "First FC ist in die Division 2 aufgestiegen");
  division = 1;
  await runOnce(options);
  assert.equal(sent.length, 2);
  assert.equal(sent[1].notification.body, "First FC hat Elite erreicht. Herzlichen Glückwunsch");
});

async function queueResult() {
  await seed();
  await store.acquireLease(now);
  const watchers = await store.loadWatchers();
  await store.commitPoll("ea_common-gen5_100_leagueMatch", [], watchers, now);
  await store.commitPoll("ea_common-gen5_100_leagueMatch", parseMatches([rawMatch("1")], "100", "common-gen5", "leagueMatch"), watchers, now);
  return (await store.pendingDeliveries(now))[0];
}

integration("removed favorites and logout cancel already queued deliveries", async () => {
  for (const logout of [false, true]) {
    const result = await queueResult();
    if (logout) await db.doc(device).delete();
    else await db.doc("favorite_match_subscriptions/user").set(values());
    assert.equal(await store.claimDelivery(result.id, now), null);
    assert.equal((await db.doc(`favorite_match_deliveries/${result.id}`).get()).data().status, "cancelled");
    await db.doc(`favorite_match_deliveries/${result.id}`).delete();
    await db.doc("favorite_match_tracking/ea_common-gen5_100_leagueMatch").delete();
  }
});

integration("delivery uses the current token and old-token failures cannot erase a rotated token", async () => {
  const result = await queueResult();
  await db.doc(device).update({ token: "token-2" });
  const delivery = await store.claimDelivery(result.id, now);
  assert.deepEqual(delivery.tokens, ["token-2"]);
  await db.doc(device).update({ token: "token-3" });
  await store.completeDelivery(delivery, "cancelled", now, "messaging/registration-token-not-registered", ["token-2"]);
  assert.equal((await db.doc(device).get()).data().token, "token-3");
});

integration("unregistered current tokens are cleared and transient failures get a retry time", async () => {
  const result = await queueResult();
  const delivery = await store.claimDelivery(result.id, now);
  await store.completeDelivery(delivery, "pending", now, "messaging/server-unavailable");
  assert.ok((await db.doc(`favorite_match_deliveries/${result.id}`).get()).data().nextAttemptAt > now);
  await db.doc(`favorite_match_deliveries/${result.id}`).update({ nextAttemptAt: now });
  const retry = await store.claimDelivery(result.id, now);
  await store.completeDelivery(retry, "cancelled", now, "messaging/registration-token-not-registered", ["token-1"]);
  assert.equal((await db.doc(device).get()).exists, false);
  await db.doc(device).set({ token: "invalid-token", platform: "android", updatedAtMs: 1 });
  await db.doc(`favorite_match_deliveries/${result.id}`).update({ status: "pending", nextAttemptAt: now });
  const invalid = await store.claimDelivery(result.id, now);
  await store.completeDelivery(invalid, "cancelled", now, "messaging/invalid-registration-token", ["invalid-token"]);
  assert.equal((await db.doc(device).get()).exists, false);
});

integration("malformed subscriptions are logged and do not stop valid subscribers", async (context) => {
  await seed();
  await db.doc("account_push/invalid-user/devices/device-1").set({ token: "token-x", platform: "ios", updatedAtMs: 1 });
  const errors = [];
  context.mock.method(console, "error", (...args) => errors.push(args));
  for (const malformed of [{}, { clubs: [] }, values({ ...club, platform: "unknown" })]) {
    await db.doc("favorite_match_subscriptions/invalid-user").set(malformed);
    const watchers = await store.loadWatchers();
    assert.equal(watchers.length, 1);
    assert.equal(watchers[0].uid, "user");
  }
  assert.equal(errors.length, 3);
});

integration("leases exclude other collectors and expired send claims can be recovered", async () => {
  const result = await queueResult();
  const second = new FirestoreMatchStore(db, "collector-2");
  assert.equal(await second.acquireLease(now), false);
  const claimed = await store.claimDelivery(result.id, now);
  assert.ok(claimed);
  assert.equal(await store.claimDelivery(result.id, now), null);
  await store.releaseLease();
  assert.equal(await second.acquireLease(now + 61000), true);
  const recovered = await second.claimDelivery(result.id, now + 61000);
  assert.equal(recovered.attempts, 2);
  await store.completeDelivery(claimed, "sent", now + 61000);
  assert.equal((await db.doc(`favorite_match_deliveries/${result.id}`).get()).data().status, "pending");
  await second.completeDelivery(recovered, "sent", now + 61000);
  assert.equal((await db.doc(`favorite_match_deliveries/${result.id}`).get()).data().status, "sent");
});

integration("disabled collector and dry run never poll or send", async () => {
  await seed();
  await db.doc("favorite_match_control/collector").set({ enabled: false });
  await runOnce({
    store, now: () => now, log,
    messaging: { async send() { assert.fail("disabled"); } },
    fetcher: async () => { assert.fail("disabled"); },
  });
  await runOnce({
    store, now: () => now, log, dryRun: true,
    messaging: { async send() { assert.fail("dry run"); } },
    fetcher: async (url) => ({
      ok: true, json: async () => url.pathname.endsWith("/currentSeasonLeaderboard/search") ? [{ clubId: "100", currentDivision: 4 }] : [],
    }),
  });
  assert.equal((await db.collection("favorite_match_tracking").get()).size, 0);
  assert.equal((await db.collection("favorite_match_deliveries").get()).size, 0);
  assert.deepEqual((await db.doc("favorite_match_control/collector").get()).data(), { enabled: false });
});

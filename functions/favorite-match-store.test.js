const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const { FirestoreMatchStore, runOnce, parseMatches } = require("./favorite-match-collector");
const { revokeDevice, sendTeamPush } = require("./push-devices");
const { deleteAccount } = require("./team-registry");
const { updateFavorites } = require("./account-favorites");
const { buildTeamEventNotification } = require("./team-event-notification");
const { deleteApp, initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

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
  app = initializeApp({ projectId }, "favorite-match-integration-tests");
  db = getFirestore(app);
});
beforeEach(async () => {
  if (!host) return;
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  store = new FirestoreMatchStore(db, "collector-1");
});
after(async () => {
  if (app) await deleteApp(app);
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
function jwt(uid, personal = false, authTime = Math.floor(Date.now() / 1000)) {
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString("base64url");
  return `${encode({ alg: "none", typ: "JWT" })}.${encode({
    sub: uid, user_id: uid, aud: projectId, iss: `https://securetoken.google.com/${projectId}`,
    iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600, auth_time: authTime,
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
async function writeAs(path, data, uid = "user", personal = true, authTime) {
  return fetch(`http://${host}/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
    method: "PATCH",
    headers: { Authorization: `Bearer ${jwt(uid, personal, authTime)}`, "Content-Type": "application/json" },
    body: JSON.stringify({ fields: Object.fromEntries(Object.entries(data).map(([key, value]) => [key, field(value)])) }),
  });
}

integration("push logout is server-confirmed and prevents writes from the old sign-in", async () => {
  const time = Math.floor(Date.now() / 1000);
  const data = { token: "token-1", platform: "android", updatedAtMs: 1 };
  assert.equal((await writeAs(device, data, "user", true, time)).status, 200);
  await revokeDevice(db, "user", time, "device-1");
  await revokeDevice(db, "user", time, "device-1");
  assert.equal((await db.doc(device).get()).exists, false);
  assert.equal((await writeAs(device, data, "user", true, time)).status, 403);
  assert.equal((await writeAs(device, data, "user", true, time + 1)).status, 200);
  const newDevice = "account_push/user/devices/device-2";
  assert.equal((await writeAs(newDevice, data, "user", true, time)).status, 200);
  await revokeDevice(db, "user", time, "device-1");
  assert.equal((await db.doc(newDevice).get()).exists, true);
  await db.doc("account_push_revocations/user").set({ deleting: true });
  assert.equal((await writeAs(newDevice, data, "user", true, time + 2)).status, 403);
});

integration("team pushes only target current active members and preserve rotated tokens", async () => {
  await db.doc("team_registry/team-1").set({ status: "active" });
  await db.doc("team_registry/team-1/members/user").set({ status: "active" });
  await db.doc("team_registry/team-1/members/removed").set({ status: "removed" });
  await db.doc(device).set({ token: "old-token", platform: "android", updatedAtMs: 1 });
  await db.doc("account_push/user/devices/device-2").set({ token: "good-token", platform: "ios", updatedAtMs: 1 });
  await db.doc("account_push/removed/devices/device-3").set({ token: "removed-token", platform: "ios", updatedAtMs: 1 });
  const sent = [];
  const messaging = { async send(message) {
    sent.push(message.token);
    if (message.token === "old-token") {
      await db.doc(device).update({ token: "rotated-token" });
      throw Object.assign(new Error("unregistered"), { code: "messaging/registration-token-not-registered" });
    }
  } };
  assert.equal(await sendTeamPush(db, messaging, "team-1", { data: {} }, log), 1);
  assert.deepEqual(sent.sort(), ["good-token", "old-token"]);
  assert.equal((await db.doc(device).get()).get("token"), "rotated-token");
  await db.doc("team_registry/team-1").update({ status: "deleting" });
  assert.equal(await sendTeamPush(db, messaging, "team-1", { data: {} }, log), 0);
});

integration("calendar pushes carry the correct team and event for each active membership", async () => {
  const teams = [
    { id: "pt_nx_1", name: "Team A", event: "event-a" },
    { id: "pt_nx_2", name: "Team B", event: "event-b" },
  ];
  await db.doc(device).set({ token: "member-token", platform: "android", updatedAtMs: 1 });
  await db.doc("account_push/removed/devices/device-2").set({ token: "removed-token", platform: "ios", updatedAtMs: 1 });
  for (const team of teams) {
    await db.doc(`team_registry/${team.id}`).set({ status: "active", displayName: team.name });
    await db.doc(`team_registry/${team.id}/members/user`).set({ status: "active" });
    await db.doc(`team_registry/${team.id}/members/removed`).set({ status: "removed" });
  }
  const sent = [];
  const messaging = { async send(message) { sent.push(message); } };
  for (const team of teams) {
    const payload = buildTeamEventNotification(team.name, "Training", "19:00", team.id, team.event, "training");
    assert.equal(await sendTeamPush(db, messaging, team.id, payload, log), 1);
  }
  assert.equal(sent.length, 2);
  for (const [index, message] of sent.entries()) {
    assert.equal(message.token, "member-token");
    assert.equal(message.notification.title, `${teams[index].name}: Training`);
    assert.equal(message.data.clubId, teams[index].id);
    assert.equal(message.data.eventId, teams[index].event);
  }
  await db.doc(`team_registry/${teams[1].id}/members/user`).update({ status: "removed" });
  const payload = buildTeamEventNotification("Team B", "Training", "19:00", teams[1].id, "event-c", "training");
  assert.equal(await sendTeamPush(db, messaging, teams[1].id, payload, log), 0);
  assert.equal(sent.length, 2);
});

integration("account deletion prevents delayed token writes until the temporary revocation expires", async () => {
  const timestamp = Date.now();
  const authTime = Math.floor(timestamp / 1000);
  const data = { token: "token-1", platform: "android", updatedAtMs: 1 };
  await db.doc(device).set(data);
  await updateFavorites(db, "user", { id: "add", type: "favorite", enabled: true, club });
  let deleted = false;
  const auth = {
    async verifyIdToken() { return { uid: "user", auth_time: authTime, firebase: { sign_in_provider: "password" } }; },
    async deleteUser(uid) { assert.equal(uid, "user"); deleted = true; },
  };
  await deleteAccount(db, auth, "id-token", {}, { now: () => timestamp });
  assert.equal(deleted, true);
  assert.equal((await db.doc(device).get()).exists, false);
  assert.equal((await db.doc("account_favorites/user").get()).exists, false);
  assert.equal((await db.doc("account_favorites/user/operations/add").get()).exists, false);
  assert.equal((await writeAs(device, data, "user", true, authTime)).status, 403);
  const marker = await db.doc("account_push_revocations/user").get();
  assert.equal(marker.get("purgeAfter").toMillis(), timestamp + 24 * 60 * 60 * 1000);
});

integration("rules permit only own subscriptions of verified personal accounts", async () => {
  assert.equal((await writeAs("favorite_match_subscriptions/user", values(club), "user", false)).status, 403);
  await seed();
  assert.equal((await writeAs("favorite_match_subscriptions/user", values(club))).status, 200);
  assert.equal((await writeAs("favorite_match_subscriptions/another-user", values(club))).status, 403);
  assert.equal((await writeAs("favorite_match_subscriptions/user", values())).status, 200);
  assert.equal((await writeAs("account_favorites/user", { clubs: {} })).status, 403);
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

integration("favorite operations preserve subscriptions, enforce limits and deduplicate retries", async () => {
  await seed();
  const initial = await updateFavorites(db, "user", null);
  assert.equal(initial.subscriptions["ea_common-gen5_100"].activationId, "activation-1");
  assert.equal(initial.favorites["ea_common-gen5_100"].displayName, "First FC");
  const second = { clubId: "200", platform: "common-gen5", displayName: "Second" };
  const add = { id: "add-second", type: "favorite", enabled: true, club: second };
  const bell = { id: "bell-second", type: "notification", enabled: true, club: second };
  await updateFavorites(db, "user", add);
  const activated = await updateFavorites(db, "user", bell);
  assert.equal(Object.keys(activated.subscriptions).length, 2);
  const mute = { ...bell, id: "mute-second", enabled: false };
  await updateFavorites(db, "user", mute);
  assert.equal((await updateFavorites(db, "user", bell)).subscriptions["ea_common-gen5_200"], undefined);
  await assert.rejects(updateFavorites(db, "user", { ...bell, enabled: false }), { code: "operation-id-reused" });
  const reactivated = await updateFavorites(db, "user", { ...bell, id: "bell-again" });
  assert.notEqual(reactivated.subscriptions["ea_common-gen5_200"].activationId, activated.subscriptions["ea_common-gen5_200"].activationId);
  assert.equal((await updateFavorites(db, "other-user", null)).favorites["ea_common-gen5_100"], undefined);
  const bad = { ...add, id: "bad", club: { ...second, clubId: "../1" } };
  await assert.rejects(updateFavorites(db, "user", bad), { code: "invalid-argument" });
});

integration("concurrent devices cannot exceed favorite and notification limits", async () => {
  const makeClub = (id) => ({ clubId: String(id), platform: "common-gen5", displayName: `Team ${id}` });
  const op = (id, type, enabled, team) => ({ id, type, enabled, club: makeClub(team) });
  await Promise.all([1, 2, 3, 4].map((id) => updateFavorites(db, "user", op(`add-${id}`, "favorite", true, id))));
  const additions = await Promise.allSettled([5, 6].map((id) => updateFavorites(db, "user", op(`add-${id}`, "favorite", true, id))));
  assert.equal(additions.filter((result) => result.status === "fulfilled").length, 1);
  assert.equal(additions.find((result) => result.status === "rejected").reason.code, "favorites-limit");
  await updateFavorites(db, "user", op("bell-1", "notification", true, 1));
  const subscriptions = await Promise.allSettled([2, 3].map((id) => updateFavorites(db, "user", op(`bell-${id}`, "notification", true, id))));
  assert.equal(subscriptions.filter((result) => result.status === "fulfilled").length, 1);
  assert.equal(subscriptions.find((result) => result.status === "rejected").reason.code, "notifications-limit");
  await db.doc("account_push_revocations/user").set({ deleting: true });
  await assert.rejects(updateFavorites(db, "user", op("blocked", "favorite", false, 1)), { code: "account-deleting" });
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
  const winner = race[0].status === "fulfilled" ? "racer1" : "racer2";
  const loser = winner === "racer1" ? "racer2" : "racer1";
  assert.deepEqual(await teamRegistrationQuota(db, auth, winner), { used: 1, max: 2 });
  assert.deepEqual(await teamRegistrationQuota(db, auth, loser), { used: 0, max: 2 });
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

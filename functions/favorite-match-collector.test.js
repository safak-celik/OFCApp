const { test } = require("node:test");
const assert = require("node:assert/strict");
const {
  POLL_INTERVAL_MS, MATCH_TYPES, validateSubscriptions, parseMatches, planPoll,
  eligibleSubscription, buildMessage, fetchMatches, runOnce,
  MAX_SUBSCRIPTIONS, parseDivision, fetchDivision, planDivisionPoll,
} = require("./favorite-match-collector");

const now = 1800000000000;
const watcher = {
  uid: "user", key: "ea_common-gen5_100", clubId: "100", platform: "common-gen5",
  displayName: "First FC", activationId: "activation-1", loginEpoch: "123",
};
function rawMatch(id = "1", time = now - 1000) {
  return {
    matchId: id, timestamp: time / 1000,
    clubs: { "100": { goals: "3", details: { name: "First FC" } }, "200": { goals: "1", details: { name: "Second FC" } } },
  };
}
function matches(...entries) {
  return parseMatches(entries, "100", "common-gen5", "leagueMatch");
}
const log = { info() {}, error() {} };

function eaResponse(url, entries = []) {
  return url.pathname.endsWith("/currentSeasonLeaderboard/search")
    ? { clubs: [{ clubId: "100", currentDivision: "4" }] } : entries;
}

test("division parser matches exact club IDs and EA division mapping without guessing", () => {
  for (let division = 1; division <= 6; division++) {
    assert.equal(parseDivision({ clubs: [{ clubId: "other", currentDivision: "1" }, { clubId: "100", currentDivision: String(division) }] }, "100"), division);
    assert.equal(parseDivision({ "100": { currentDivision: division } }, "100"), division);
  }
  for (const value of [0, 7, null, "", true, "2.0"]) {
    assert.throws(() => parseDivision([{ clubId: "100", currentDivision: value }], "100"));
  }
  assert.throws(() => parseDivision([{ clubId: "200", currentDivision: 2 }], "100"));
});

test("division baseline, unchanged results, and new subscribers never generate historical pushes", () => {
  const baseline = planDivisionPoll(null, 4, [watcher], now);
  assert.equal(baseline.deliveries.length, 0);
  assert.equal(planDivisionPoll(baseline.checkpoint, 4, [watcher], now + 1).deliveries.length, 0);
  for (const change of [{ uid: "new" }, { activationId: "new" }, { loginEpoch: "new" }]) {
    assert.equal(planDivisionPoll(baseline.checkpoint, 3, [{ ...watcher, ...change }], now + 1).deliveries.length, 0);
  }
});

test("promotion, relegation and Elite use requested text and separate repeatable event IDs", () => {
  let checkpoint = planDivisionPoll(null, 4, [watcher], now).checkpoint;
  const texts = [
    [3, "First FC ist in die Division 2 aufgestiegen"],
    [4, "First FC ist in die Division 3 abgestiegen"],
    [3, "First FC ist in die Division 2 aufgestiegen"],
    [1, "First FC hat Elite erreicht. Herzlichen Glückwunsch"],
    [2, "First FC ist in die Division 1 abgestiegen"],
  ];
  const ids = new Set();
  for (const [division, text] of texts) {
    const plan = planDivisionPoll(checkpoint, division, [watcher], checkpoint.lastSuccessfulPollAt + 1);
    const delivery = plan.deliveries[0];
    assert.equal(plan.deliveries.length, 1);
    assert.equal(buildMessage(delivery, delivery.subscription, "token").notification.body, text);
    assert.equal(buildMessage(delivery, delivery.subscription, "token").data.type, "favorite_division_changed");
    assert.equal(buildMessage(delivery, delivery.subscription, "token").data.clubId, "100");
    assert.equal(ids.has(delivery.id), false);
    ids.add(delivery.id);
    assert.equal(planDivisionPoll(plan.checkpoint, division, [watcher], now + 10).deliveries.length, 0);
    checkpoint = plan.checkpoint;
  }
});

test("division request uses the existing leaderboard search and explicit club name/platform", async () => {
  await fetchDivision(watcher, async (url, options) => {
    assert.equal(url.pathname, "/api/fc/currentSeasonLeaderboard/search");
    assert.equal(url.searchParams.get("clubName"), watcher.displayName);
    assert.equal(url.searchParams.get("platform"), watcher.platform);
    assert.equal(options.headers.Cookie, undefined);
    return { ok: true, json: async () => eaResponse(url) };
  });
});

test("poll interval is exactly ten minutes and all three match types are included", () => {
  assert.equal(POLL_INTERVAL_MS, 600000);
  assert.deepEqual(MATCH_TYPES, ["leagueMatch", "playoffMatch", "friendlyMatch"]);
});

test("subscriptions validate IDs, platforms, activation IDs, uniqueness and limit", () => {
  assert.equal(validateSubscriptions([watcher])[0].key, watcher.key);
  assert.equal(MAX_SUBSCRIPTIONS, 2);
  assert.throws(() => validateSubscriptions([
    watcher, { ...watcher, clubId: "200" }, { ...watcher, clubId: "300" },
  ]));
  assert.throws(() => validateSubscriptions([watcher, watcher]));
  for (const change of [{ clubId: "../100" }, { platform: "other" }, { displayName: "" }, { activationId: "" }]) {
    assert.throws(() => validateSubscriptions([{ ...watcher, ...change }]));
  }
  assert.equal(validateSubscriptions([watcher, { ...watcher, platform: "nx" }]).length, 2);
});

test("incomplete and malformed results are errors rather than an empty success", () => {
  assert.throws(() => parseMatches({}, "100", "common-gen5", "leagueMatch"));
  for (const change of [{ matchId: "" }, { timestamp: "bad" }, { clubs: {} }]) {
    assert.throws(() => matches({ ...rawMatch(), ...change }));
  }
  const invalid = rawMatch();
  invalid.clubs["100"].goals = "-1";
  assert.throws(() => matches(invalid));
  assert.deepEqual(matches(), []);
});

test("first successful poll creates a baseline and sends no history", () => {
  const plan = planPoll(null, matches(rawMatch("1"), rawMatch("2")), [watcher], now);
  assert.equal(plan.deliveries.length, 0);
  assert.deepEqual(plan.checkpoint.seenMatchIds, ["1", "2"]);
  assert.equal(plan.checkpoint.subscriberGenerations.user, "activation-1:123");
});

test("all new matches are queued and repeated responses are deduplicated", () => {
  const baseline = planPoll(null, matches(rawMatch()), [watcher], now).checkpoint;
  const plan = planPoll(baseline, matches(rawMatch(), rawMatch("2"), rawMatch("3")), [watcher], now);
  assert.deepEqual(plan.deliveries.map((entry) => entry.match.matchId), ["2", "3"]);
  assert.equal(planPoll(plan.checkpoint, matches(rawMatch("3"), rawMatch("2")), [watcher], now).deliveries.length, 0);
});

test("new subscribers, re-enabled subscriptions and new login sessions get their own baseline", () => {
  const baseline = planPoll(null, matches(rawMatch()), [watcher], now).checkpoint;
  for (const change of [{ uid: "new-user" }, { activationId: "new-activation" }, { loginEpoch: "456" }]) {
    assert.equal(planPoll(baseline, matches(rawMatch("2")), [{ ...watcher, ...change }], now).deliveries.length, 0);
  }
  const emptyBaseline = planPoll(null, [], [watcher], now).checkpoint;
  assert.equal(planPoll(emptyBaseline, matches(rawMatch("2")), [watcher], now).deliveries.length, 1);
});

test("removed subscriptions are pruned and results older than a day are not pushed", () => {
  const baseline = planPoll(null, [], [watcher], now).checkpoint;
  assert.deepEqual(planPoll(baseline, [], [], now).checkpoint.subscriberGenerations, {});
  assert.equal(planPoll(baseline, matches(rawMatch("old", now - 25 * 60 * 60 * 1000)), [watcher], now).deliveries.length, 0);
});

test("two favorited opponents yield one delivery ID per user but platforms stay distinct", () => {
  const first = planPoll(planPoll(null, [], [watcher], now).checkpoint, matches(rawMatch()), [watcher], now).deliveries[0];
  const other = { ...watcher, key: "ea_common-gen5_200", clubId: "200" };
  const second = planPoll(planPoll(null, [], [other], now).checkpoint, matches(rawMatch()), [other], now).deliveries[0];
  assert.equal(first.id, second.id);
  const platformMatches = parseMatches([rawMatch()], "100", "nx", "leagueMatch");
  const third = planPoll(planPoll(null, [], [watcher], now).checkpoint, platformMatches, [watcher], now).deliveries[0];
  assert.notEqual(first.id, third.id);
});

test("send authorization is rechecked after removal, logout, re-enable and login changes", () => {
  const delivery = { subscriptions: [{ key: watcher.key, activationId: watcher.activationId, loginEpoch: watcher.loginEpoch }] };
  const session = { playerName: "Player", clubId: "own-club", updatedAt: 123 };
  assert.ok(eligibleSubscription(delivery, [watcher], session));
  assert.equal(eligibleSubscription(delivery, [], session), undefined);
  assert.equal(eligibleSubscription(delivery, [watcher], null), null);
  assert.equal(eligibleSubscription(delivery, [{ ...watcher, activationId: "new" }], session), undefined);
  assert.equal(eligibleSubscription(delivery, [watcher], { ...session, updatedAt: 456 }), undefined);
});

test("push includes the correct score, opponent, navigation data and per-match identifiers", () => {
  const plan = planPoll(planPoll(null, [], [watcher], now).checkpoint, matches(rawMatch()), [watcher], now);
  const delivery = plan.deliveries[0];
  const message = buildMessage(delivery, delivery.subscription, "device-token");
  assert.equal(message.notification.body, "First FC 3:1 Second FC");
  assert.equal(message.data.type, "favorite_match_finished");
  assert.equal(message.data.clubId, "100");
  assert.equal(message.data.opponentName, "Second FC");
  assert.equal(message.android.notification.channelId, "favorite_match_updates");
  assert.equal(message.android.notification.tag, delivery.id);
  assert.equal(message.apns.headers["apns-collapse-id"], delivery.id);
  const reversed = buildMessage(delivery, { key: "ea_common-gen5_200" }, "token");
  assert.equal(reversed.notification.body, "Second FC 1:3 First FC");
});

test("EA failure is explicit and requests use the existing endpoint and ordinary headers", async () => {
  await assert.rejects(fetchMatches(watcher, "leagueMatch", async () => ({ ok: false, status: 403 })), /HTTP 403/);
  await fetchMatches(watcher, "leagueMatch", async (url, options) => {
    assert.equal(url.hostname, "proclubs.ea.com");
    assert.equal(url.searchParams.get("clubIds"), "100");
    assert.equal(url.searchParams.get("maxResultCount"), "50");
    assert.equal(options.headers["User-Agent"], "Mozilla/5.0 (OFCApp)");
    assert.equal(options.headers.Cookie, undefined);
    return { ok: true, json: async () => [rawMatch()] };
  });
});

function fakeStore() {
  return {
    committed: [], completed: [], released: 0, acquired: 0,
    async acquireLease() { this.acquired++; return true; },
    async releaseLease() { this.released++; },
    async loadWatchers() { return [watcher, { ...watcher, uid: "second" }]; },
    async commitPoll(...args) { this.committed.push(args); },
    async commitDivisionPoll(...args) { this.divisionCommitted = args; },
    async pendingDeliveries() { return [{ id: "delivery" }]; },
    async claimDelivery() {
      const entry = planPoll(planPoll(null, [], [watcher], now).checkpoint, matches(rawMatch()), [watcher], now).deliveries[0];
      return { ...entry, token: "current-token", attempts: 1 };
    },
    async completeDelivery(...args) { this.completed.push(args); },
  };
}

test("collector fetches once per unique club/type, commits before sending, and releases its lease", async () => {
  const store = fakeStore();
  let requests = 0;
  await runOnce({
    store, now: () => now, log,
    fetcher: async (url) => { requests++; return { ok: true, json: async () => eaResponse(url, [rawMatch()]) }; },
    messaging: { async send(message) { assert.equal(store.committed.length, 3); assert.equal(message.token, "current-token"); } },
  });
  assert.equal(requests, 4);
  assert.equal(store.divisionCommitted[1], 4);
  assert.equal(store.completed[0][1], "sent");
  assert.equal(store.released, 1);
});

test("blocked EA requests retain checkpoints but do not prevent queued push delivery", async () => {
  const store = fakeStore();
  await assert.rejects(runOnce({
    store, now: () => now, log,
    fetcher: async () => ({ ok: false, status: 403 }),
    messaging: { async send() {} },
  }), /4 favorite match/);
  assert.equal(store.committed.length, 0);
  assert.equal(store.completed[0][1], "sent");
  assert.equal(store.released, 1);
});

test("transient push errors remain pending; unregistered tokens are terminal", async () => {
  for (const [code, status] of [["messaging/server-unavailable", "pending"], ["messaging/registration-token-not-registered", "cancelled"]]) {
    const store = fakeStore();
    await assert.rejects(runOnce({
      store, now: () => now, log,
      fetcher: async (url) => ({ ok: true, json: async () => eaResponse(url) }),
      messaging: { async send() { throw Object.assign(new Error("failure"), { code }); } },
    }));
    assert.equal(store.completed[0][1], status);
    assert.equal(store.completed[0][3], code);
    assert.equal(store.released, 1);
  }
});

test("dry run performs no writes, leases or sends", async () => {
  const store = fakeStore();
  await runOnce({
    store, now: () => now, log, dryRun: true,
    fetcher: async (url) => ({ ok: true, json: async () => eaResponse(url) }),
    messaging: { async send() { assert.fail("dry run must not send"); } },
  });
  assert.equal(store.acquired, 0);
  assert.equal(store.committed.length, 0);
  assert.equal(store.completed.length, 0);
  assert.equal(store.released, 0);
});

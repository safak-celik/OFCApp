const { test } = require("node:test");
const assert = require("node:assert/strict");
const { parseMatch, fetchMatches, archiveMatch, clubsFromTemplate, runMatchHistoryImport } = require("./match-history");

function match(id = "m1", players = { p1: { playername: " Alex ", goals: "0", assists: "2", passesmade: "8", passattempts: "10" } }) {
  return { matchId: id, timestamp: "1760000000", clubs: { "900": {} }, players: { "900": players } };
}

function template(count = 1) {
  return {
    parameters: {
      clubs_catalog_json: {
        defaultValue: {
          value: JSON.stringify({
            clubs: Array.from({ length: count }, (_, index) => ({ key: `team_${index}`, eaClubId: "900", platform: "common-gen5" })),
          }),
        },
      },
    },
  };
}

function database() {
  const documents = new Map();
  let writes = 0;
  const reference = (path) => ({
    path,
    collection: (name) => ({ doc: (id) => reference(`${path}/${name}/${id}`) }),
    get: async () => ({ exists: documents.has(path), data: () => documents.get(path) }),
    set: async (data) => {
      documents.set(path, data);
      writes++;
    },
  });
  return {
    documents,
    get writes() { return writes; },
    collection: (name) => ({ doc: (id) => reference(`${name}/${id}`) }),
    async runTransaction(action) {
      const pending = [];
      const result = await action({
        get: async (ref) => ({ exists: documents.has(ref.path), data: () => documents.get(ref.path) }),
        set: (ref, data, options) => pending.push({ ref, data, options }),
      });
      for (const { ref, data, options } of pending) {
        documents.set(ref.path, options?.merge ? { ...documents.get(ref.path), ...data } : data);
        writes++;
      }
      return result;
    },
  };
}

const logger = { info() {}, error() {} };

test("parses real appearances, preserves zero and omits unavailable/invalid statistics", () => {
  const parsed = parseMatch(match(), "900");
  assert.equal(parsed.appearances.length, 1);
  assert.deepEqual(parsed.appearances[0].data, {
    matchId: "m1", playerId: "p1", playerName: "Alex", playerNameKey: "alex",
    playedAt: 1760000000000, goals: 0, assists: 2, passesMade: 8, passAttempts: 10, passSuccessRate: 80,
  });
  const missing = parseMatch(match("m2", {
    p2: { playername: "Sam", goals: -1, assists: "", passesmade: 3, passattempts: 2 },
    p3: { playername: "Kim", goals: null, passesmade: 0, passattempts: 0 },
  }), "900");
  assert.equal(missing.appearances.length, 2);
  for (const appearance of missing.appearances) {
    assert.equal("goals" in appearance.data, false);
    assert.equal("passSuccessRate" in appearance.data, false);
  }
  assert.throws(() => parseMatch({ ...match(), timestamp: 0 }, "900"));
  assert.throws(() => parseMatch({ ...match(), matchId: "" }, "900"));
  assert.throws(() => parseMatch({ ...match(), players: {} }, "900"));
});

test("deduplicates matches and merge updates never erase valid statistics or absent players", async () => {
  const db = database();
  const original = parseMatch(match(), "900");
  await archiveMatch(db, "team", original);
  assert.equal(await archiveMatch(db, "team", original), 0);
  assert.equal(db.writes, 2);
  await archiveMatch(db, "team", parseMatch(match("m1", { p1: { playername: "Alex", goals: 3 } }), "900"));
  const appearance = db.documents.get(`clubs/team/player_match_stats/${original.appearances[0].id}`);
  assert.equal(appearance.goals, 3);
  assert.equal(appearance.assists, 2);
  assert.equal(appearance.passSuccessRate, 80);

  for (let index = 2; index <= 12; index++) {
    await archiveMatch(db, "team", parseMatch(match(`m${index}`, { p2: { playername: "Sam", goals: 1 } }), "900"));
  }
  assert.equal([...db.documents.values()].filter((data) => data.playerId === "p1").length, 1);
  assert.equal([...db.documents.values()].filter((data) => data.playerId === "p2").length, 11);
});

test("an interrupted transaction does not commit an import marker", async () => {
  const db = database();
  const baseTransaction = db.runTransaction.bind(db);
  db.runTransaction = (action) => baseTransaction(async (transaction) => {
    await action(transaction);
    throw new Error("commit failed");
  });
  await assert.rejects(archiveMatch(db, "team", parseMatch(match(), "900")), /commit failed/);
  assert.equal(db.documents.size, 0);
  db.runTransaction = baseTransaction;
  assert.equal(await archiveMatch(db, "team", parseMatch(match(), "900")), 1);
});

test("reads registered clubs once, excludes blocked clubs and rejects malformed configuration", () => {
  const config = template(3);
  config.parameters.blocked_clubs_json = { defaultValue: { value: '{"blocked":["TEAM_1"]}' } };
  assert.deepEqual(clubsFromTemplate(config).map((club) => club.key), ["team_0", "team_2"]);
  config.parameters.blocked_clubs_json.defaultValue.value = "team_0, team_2";
  assert.deepEqual(clubsFromTemplate(config).map((club) => club.key), ["team_1"]);
  config.parameters.clubs_catalog_json.defaultValue.value = '{"clubs":[{"key":"invalid"}]}';
  assert.throws(() => clubsFromTemplate(config));
});

test("EA failures and unexpected payloads are explicit, not empty successful histories", async () => {
  const club = { eaClubId: "900", platform: "common-gen5" };
  await assert.rejects(fetchMatches(club, "leagueMatch", async () => ({ ok: false, status: 403 })), /403/);
  await assert.rejects(fetchMatches(club, "leagueMatch", async () => ({
    ok: true, json: async () => ({ error: "blocked" }),
  })), /not an array/);
});

test("200 clubs use 600 requests with at most four requests in flight, not 200 function jobs", async () => {
  let active = 0;
  let maximum = 0;
  const requests = [];
  await runMatchHistoryImport({
    db: database(), template: template(200), logger,
    fetchFn: async (url, options) => {
      requests.push(url);
      assert.equal(options.headers.Origin, "https://www.ea.com");
      assert.ok(options.signal);
      active++;
      maximum = Math.max(maximum, active);
      await new Promise((resolve) => setImmediate(resolve));
      active--;
      return { ok: true, json: async () => [] };
    },
  });
  assert.equal(requests.length, 600);
  assert.equal(maximum, 4);
  for (const type of ["leagueMatch", "playoffMatch", "friendlyMatch"]) {
    assert.equal(requests.filter((url) => url.searchParams.get("matchType") === type).length, 200);
  }
});

test("one failed request does not stop other imports and does not erase existing history", async () => {
  const db = database();
  await archiveMatch(db, "team_0", parseMatch(match(), "900"));
  const errors = [];
  await assert.rejects(runMatchHistoryImport({
    db, template: template(2),
    logger: { info() {}, error: (message, detail) => errors.push(detail) },
    fetchFn: async (url) => {
      if (url.searchParams.get("matchType") === "leagueMatch") return { ok: false, status: 403 };
      return { ok: true, json: async () => [match("new")] };
    },
  }), /2 failures/);
  assert.equal(errors.length, 2);
  assert.ok([...db.documents.values()].some((data) => data.matchId === "m1"));
  assert.ok([...db.documents.keys()].some((path) => path.startsWith("clubs/team_1/player_match_stats/")));
});

test("unchanged hourly responses skip per-match transactions and perform no writes", async () => {
  const db = database();
  const input = {
    db, template: template(), logger,
    fetchFn: async () => ({ ok: true, json: async () => [match()] }),
  };
  await runMatchHistoryImport(input);
  const writes = db.writes;
  db.runTransaction = () => { throw new Error("Unchanged matches must not be read individually."); };
  await runMatchHistoryImport(input);
  assert.equal(db.writes, writes);
});

test("failed snapshots do not prevent importing corrected responses next hour", async () => {
  const db = database();
  let matches = [{ ...match(), timestamp: null }, match("valid")];
  const input = {
    db, template: template(), logger,
    fetchFn: async () => ({ ok: true, json: async () => matches }),
  };
  await assert.rejects(runMatchHistoryImport(input), /3 failures/);
  assert.equal([...db.documents.keys()].filter((path) => path.includes("/snapshot_")).length, 0);
  assert.ok([...db.documents.values()].some((data) => data.matchId === "valid"));
  matches = [match(), match("valid")];
  await runMatchHistoryImport(input);
  assert.equal([...db.documents.keys()].filter((path) => path.includes("/snapshot_")).length, 3);
  assert.ok([...db.documents.values()].some((data) => data.matchId === "m1"));
});

const { test } = require("node:test");
const assert = require("node:assert/strict");
const admin = require("firebase-admin");
const { parseMatch, archiveMatch } = require("./match-history");

test("Firestore archive retains last ten personal appearances and enforces club read/backend write rules", {
  skip: !process.env.FIRESTORE_EMULATOR_HOST,
}, async () => {
  const host = process.env.FIRESTORE_EMULATOR_HOST;
  assert.ok(["localhost", "127.0.0.1", "[::1]"].includes(new URL(`http://${host}`).hostname));
  const project = process.env.GCLOUD_PROJECT;
  assert.ok(project?.startsWith("demo-"), "Never run archive integration tests against production.");
  const app = admin.initializeApp({ projectId: project }, "match-history-test");
  const db = app.firestore();
  const clubKey = `history-test-${process.pid}`;
  const uid = `history-member-${process.pid}`;
  const base = `http://${host}/v1/projects/${project}/databases/(default)/documents`;
  const encode = (data) => Buffer.from(JSON.stringify(data)).toString("base64url");
  const token = (userId) => `${encode({ alg: "none", typ: "JWT" })}.${encode({
    sub: userId, user_id: userId, aud: project,
    iss: `https://securetoken.google.com/${project}`,
    iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600,
    firebase: { sign_in_provider: "custom" },
  })}.`;
  const request = (path, userId, method = "GET", body) => fetch(`${base}/${path}`, {
    method,
    headers: {
      ...(userId ? { Authorization: `Bearer ${token(userId)}` } : {}),
      "Content-Type": "application/json",
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  try {
    await db.collection("app_sessions").doc(uid).set({ playerName: "Alex", clubId: clubKey, isHost: true });
    for (let index = 1; index <= 25; index++) {
      await archiveMatch(db, clubKey, parseMatch({
        matchId: `m${index}`, timestamp: 1760000000 + index,
        clubs: { "900": {} },
        players: {
          "900": index <= 15
            ? { p1: { playername: "Alex", goals: index, assists: 0 } }
            : { p2: { playername: "Sam", goals: 1 } },
        },
      }, "900"));
    }

    const query = {
      structuredQuery: {
        from: [{ collectionId: "player_match_stats" }],
        where: { fieldFilter: { field: { fieldPath: "playerNameKey" }, op: "EQUAL", value: { stringValue: "alex" } } },
        orderBy: [{ field: { fieldPath: "playedAt" }, direction: "DESCENDING" }],
        limit: 10,
      },
    };
    const response = await request(`clubs/${clubKey}:runQuery`, uid, "POST", query);
    assert.equal(response.status, 200, await response.clone().text());
    const documents = (await response.json()).filter((row) => row.document).map((row) => row.document);
    assert.deepEqual(documents.map((document) => Number(document.fields.goals.integerValue)), [15, 14, 13, 12, 11, 10, 9, 8, 7, 6]);
    const documentPath = documents[0].name.split("/documents/")[1];
    assert.equal((await request(documentPath)).status, 403);
    assert.equal((await request(documentPath, "outside-club")).status, 403);
    assert.equal((await request(documentPath, uid, "PATCH", { fields: { goals: { integerValue: "99" } } })).status, 403);
    assert.equal((await request(documentPath, uid, "DELETE")).status, 403);
    assert.equal((await request(`clubs/${clubKey}/match_imports`, uid)).status, 403);
  } finally {
    await db.recursiveDelete(db.collection("clubs").doc(clubKey));
    await db.collection("app_sessions").doc(uid).delete();
    await app.delete();
  }
});

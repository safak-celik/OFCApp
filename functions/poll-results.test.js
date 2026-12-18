const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const results = require("./poll-results");
const { deleteApp, getApp, getApps, initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

// Anonymous poll results: what the server publishes, and what clients may read before and after the switch.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const clubId = "pt_common-gen5_100";
const club = `clubs/${clubId}`;
const session = `${club}/sessions/current_poll`;
const round = `${club}/poll_rounds/1000`;
const result = `${club}/poll_results/1000`;
const participants = ["Alex", "Sam", "Kim", "Robin"];
let db;
let handlers;

before(() => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  process.env.GCLOUD_PROJECT = projectId;
  initializeApp({ projectId });
  db = getFirestore();
  handlers = require("./index");
  require("firebase-functions").logger.info = () => {};
});
beforeEach(async () => {
  if (!host) return;
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  for (const [uid, playerName, role] of [["alex", "Alex", "host"], ["sam", "Sam", "member"], ["kim", "Kim", "member"]]) {
    await db.doc(`team_registry/${clubId}/members/${uid}`).set({ playerName, role, status: "active" });
  }
  await db.doc(session).set({ isActive: true, pollId: "1000", endTime: 0, selectedParticipants: participants });
  await db.doc(round).set({ createdAt: 1000, selectedParticipants: participants });
  await ballot("Alex", { Sam: 4, Kim: 9 });
  await ballot("Kim", { Sam: 10, Alex: 6 });
  await ballot("Robin", { Sam: 7, Kim: 8 });
});
after(async () => {
  if (getApps().length) await deleteApp(getApp());
});

function integration(name, callback) {
  test(name, { skip: !host }, callback);
}
function ballot(voterName, ratings, path = round) {
  return db.doc(`${path}/user_ratings/${voterName}`).set({ voterName, ratings, createdAt: Date.now() });
}
const data = async (path) => (await db.doc(path).get()).data();
const exists = async (path) => (await db.doc(path).get()).exists;

/** Applies a write to the poll session and runs the trigger for it. */
async function sessionBecomes(afterData) {
  const ref = db.doc(session);
  const before = await ref.get();
  if (afterData) await ref.set(afterData); else await ref.delete();
  await handlers.publishPollResultsWhenRoundEnds.run({ params: { clubId }, data: { before, after: await ref.get() } });
}
const end = () => sessionBecomes({ isActive: false, pollId: "1000", endTime: 0, selectedParticipants: participants });

// What is published

integration("nothing is published while the round is running", async () => {
  await sessionBecomes({ isActive: true, pollId: "1000", endTime: 5, selectedParticipants: participants });
  assert.equal(await exists(result), false);
});

integration("the result holds the sorted ratings per player and nothing else", async () => {
  await end();
  assert.deepEqual(await data(result), { createdAt: 1000, ratings: { Alex: [6], Kim: [9, 8], Sam: [10, 7, 4] } });
});

integration("no voter name and no time of a ballot appears in the result", async () => {
  await ballot("Zed", { Robin: 3 });
  await end();
  const published = await data(result);
  assert.deepEqual(Object.keys(published).sort(), ["createdAt", "ratings"]);
  assert.equal(JSON.stringify(published).includes("Zed"), false);
  assert.equal(published.createdAt, 1000);
});

integration("a round between two players publishes both ratings", async () => {
  await db.doc(`${round}/user_ratings/Robin`).delete();
  await ballot("Alex", { Kim: 9 });
  await ballot("Kim", { Alex: 6 });
  await end();
  assert.deepEqual((await data(result)).ratings, { Alex: [6], Kim: [9] });
});

integration("a single ballot is published", () => {
  assert.deepEqual(results.anonymousRatings([{ ratings: { Sam: 8 } }]), { Sam: [8] });
});

integration("a player nobody gave a valid rating is left out", () => {
  assert.deepEqual(results.anonymousRatings([{ ratings: { Sam: 8, Kim: 999 } }]), { Sam: [8] });
});

integration("starting the next round publishes the one before it", async () => {
  await sessionBecomes({ isActive: true, pollId: "2000", endTime: 0, selectedParticipants: participants });
  assert.equal(await exists(result), true);
  assert.equal(await exists(`${club}/poll_results/2000`), false);
});

integration("a published result does not change when a ballot is removed afterwards", async () => {
  await end();
  await db.doc(`${round}/user_ratings/Alex`).delete();
  assert.equal(await results.publishRound(db, clubId, "1000"), false);
  assert.deepEqual((await data(result)).ratings, { Alex: [6], Kim: [9, 8], Sam: [10, 7, 4] });
});

integration("a round that was deleted gets no result", async () => {
  await db.doc(round).delete();
  await end();
  assert.equal(await exists(result), false);
});

integration("two runs at the same time publish once", async () => {
  const runs = await Promise.all([1, 2, 3].map(() => results.publishRound(db, clubId, "1000")));
  assert.equal(runs.filter(Boolean).length, 1);
});

integration("values that are no valid rating are ignored", () => {
  const ballots = [{ ratings: { Sam: 999 } }, { ratings: { Sam: "x" } }, { ratings: null }, {}, { ratings: { Sam: 5 } }, { ratings: { Sam: 6 } }, { ratings: { Sam: 7 } }];
  assert.deepEqual(results.anonymousRatings(ballots), { Sam: [7, 6, 5] });
});

integration("deleting a round removes its ballots, its result and its old summary", async () => {
  await end();
  await db.doc(`${club}/poll_summaries/1000`).set({ entries: [] });
  await db.doc(round).delete();
  await handlers.cleanUpDeletedPollRound.run({ params: { clubId, pollId: "1000" } });
  for (const path of [`${round}/user_ratings/Alex`, result, `${club}/poll_summaries/1000`]) assert.equal(await exists(path), false, path);
});

// Rounds from before

integration("the backfill writes nothing in a dry run", async () => {
  await db.doc(session).update({ isActive: false });
  assert.deepEqual(await results.backfill(db), { published: 1, alreadyPublished: 0, stillRunning: 0 });
  assert.equal(await exists(result), false);
});

integration("the backfill publishes finished rounds, skips the running one and can be repeated", async () => {
  await db.doc(`${club}/poll_rounds/500`).set({ createdAt: 500 });
  for (const voter of ["A", "B", "C"]) await ballot(voter, { Kim: 5 }, `${club}/poll_rounds/500`);
  assert.deepEqual(await results.backfill(db, { apply: true }), { published: 1, alreadyPublished: 0, stillRunning: 1 });
  assert.deepEqual(await data(`${club}/poll_results/500`), { createdAt: 500, ratings: { Kim: [5, 5, 5] } });
  assert.equal(await exists(result), false);
  assert.deepEqual(await results.backfill(db, { apply: true }), { published: 0, alreadyPublished: 1, stillRunning: 1 });
});

// What clients may do

function token(uid) {
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString("base64url");
  const now = Math.floor(Date.now() / 1000);
  return `${encode({ alg: "none", typ: "JWT" })}.${encode({
    sub: uid, user_id: uid, aud: projectId, iss: `https://securetoken.google.com/${projectId}`,
    iat: now, exp: now + 3600, auth_time: now, email_verified: true, firebase: { sign_in_provider: "password", identities: {} },
  })}.`;
}
async function request(uid, method, path, body) {
  const response = await fetch(`http://${host}/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
    method,
    headers: { Authorization: `Bearer ${token(uid)}`, "Content-Type": "application/json" },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  await response.text();
  return response.status;
}
const read = (uid, path) => request(uid, "GET", path);
const remove = (uid, path) => request(uid, "DELETE", path);
const collectionGroup = (uid) => fetch(`http://${host}/v1/projects/${projectId}/databases/(default)/documents/${club}:runQuery`, {
  method: "POST",
  headers: { Authorization: `Bearer ${token(uid)}`, "Content-Type": "application/json" },
  body: JSON.stringify({ structuredQuery: { from: [{ collectionId: "user_ratings", allDescendants: true }] } }),
}).then(async (response) => { await response.text(); return response.status; });
const castVote = (uid, voterName) => request(uid, "PATCH", `${round}/user_ratings/${voterName}`, { fields: {
  voterName: { stringValue: voterName }, ratings: { mapValue: { fields: { Alex: { integerValue: "7" } } } },
} });
const makePrivate = () => db.doc("server_flags/anonymous_ratings").set({ since: "test" });

integration("before the switch the current app keeps working: ballots and summaries are readable", async () => {
  await db.doc(`${club}/poll_summaries/1000`).set({ entries: [] });
  assert.equal(await read("kim", `${round}/user_ratings/Alex`), 200);
  assert.equal(await read("kim", `${round}/user_ratings`), 200);
  assert.equal(await read("kim", `${club}/poll_summaries/1000`), 200);
});

integration("after the switch nobody can read the ballot of somebody else, hosts included", async () => {
  await makePrivate();
  assert.equal(await read("kim", `${round}/user_ratings/Alex`), 403);
  assert.equal(await read("alex", `${round}/user_ratings/Kim`), 403);
});

integration("after the switch ballots cannot be listed, neither per round nor as a collection group", async () => {
  await makePrivate();
  for (const uid of ["kim", "alex"]) {
    assert.equal(await read(uid, `${round}/user_ratings`), 403);
    assert.equal(await collectionGroup(uid), 403);
  }
});

integration("after the switch one's own ballot is readable while the round runs", async () => {
  await makePrivate();
  assert.equal(await read("kim", `${round}/user_ratings/Kim`), 200);
  assert.equal(await read("sam", `${round}/user_ratings/Sam`), 404);
});

integration("after the round has a result not even the own name opens a ballot", async () => {
  await makePrivate();
  await end();
  assert.equal(await read("kim", `${round}/user_ratings/Kim`), 403);
});

integration("after the switch a host cannot remove a single ballot", async () => {
  await makePrivate();
  assert.equal(await remove("alex", `${round}/user_ratings/Kim`), 403);
  assert.equal(await exists(`${round}/user_ratings/Kim`), true);
});

integration("a cast ballot is final: before the switch as well nobody can remove or change it, hosts and the voter included", async () => {
  for (const uid of ["alex", "kim", "sam"]) {
    assert.equal(await remove(uid, `${round}/user_ratings/Kim`), 403);
    assert.equal(await remove(uid, `${round}/user_ratings/Alex`), 403);
  }
  assert.equal(await castVote("kim", "Kim"), 403);
  assert.equal(await exists(`${round}/user_ratings/Kim`), true);
  assert.equal(await exists(`${round}/user_ratings/Alex`), true);
});

integration("a round is final: a host cannot delete it, with the switch off as well, and its ballots stay", async () => {
  for (const uid of ["alex", "kim", "stranger"]) assert.equal(await remove(uid, round), 403);
  assert.equal(await exists(round), true);
  assert.equal(await exists(`${round}/user_ratings/Kim`), true);
});

integration("after the switch a host cannot delete a round either", async () => {
  await makePrivate();
  assert.equal(await remove("alex", round), 403);
  assert.equal(await exists(round), true);
});

integration("after the switch the old summaries are closed", async () => {
  await db.doc(`${club}/poll_summaries/1000`).set({ entries: [] });
  await makePrivate();
  assert.equal(await read("kim", `${club}/poll_summaries/1000`), 403);
});

integration("after the switch members can still vote", async () => {
  await makePrivate();
  assert.equal(await castVote("sam", "Sam"), 200);
});

integration("a round that has a result takes no more ballots, even if a host reopens it", async () => {
  await end();
  await db.doc(session).update({ isActive: true });
  assert.equal(await castVote("sam", "Sam"), 403);
});

integration("results are readable for members, closed for outsiders and writable by nobody", async () => {
  await end();
  await makePrivate();
  assert.equal(await read("kim", result), 200);
  assert.equal(await read("kim", `${club}/poll_results`), 200);
  assert.equal(await read("stranger", result), 403);
  assert.equal(await request("alex", "PATCH", result, { fields: {} }), 403);
  assert.equal(await remove("alex", result), 403);
});

integration("no client can flip the switch", async () => {
  assert.equal(await request("alex", "PATCH", "server_flags/anonymous_ratings", { fields: {} }), 403);
  await makePrivate();
  assert.equal(await remove("alex", "server_flags/anonymous_ratings"), 403);
});

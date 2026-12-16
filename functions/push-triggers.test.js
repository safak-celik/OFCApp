const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");

// Runs the real push triggers from index.js against the Firestore emulator. Only FCM is faked; each test invokes
// the handler with the event Firestore would deliver.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const clubId = "pt_common-gen5_100";
const otherId = "pt_common-gen5_200";
let admin;
let db;
let handlers;
let sent;

before(() => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  process.env.GCLOUD_PROJECT = projectId;
  admin = require("firebase-admin");
  admin.initializeApp({ projectId });
  Object.defineProperty(admin, "messaging", {
    configurable: true,
    value: () => ({ async send(message) { sent.push(message); } }),
  });
  db = admin.firestore();
  handlers = require("./index");
  require("firebase-functions").logger.info = () => {};
});
beforeEach(async () => {
  if (!host) return;
  sent = [];
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  await seedTeam(clubId, { alex: "active", sam: "active", former: "removed" });
  await seedTeam(otherId, { robin: "active" });
});
after(async () => {
  if (admin) await admin.app().delete();
});

function integration(name, callback) {
  test(name, { skip: !host }, callback);
}

async function seedTeam(id, statusByUid) {
  await db.doc(`team_registry/${id}`).set({ status: "active", displayName: "First FC" });
  for (const [uid, status] of Object.entries(statusByUid)) {
    await db.doc(`team_registry/${id}/members/${uid}`).set({ status });
    await db.doc(`account_push/${uid}/devices/phone`).set({ token: `token-${uid}` });
  }
}

/** Takes [path] from [beforeData] to [afterData] (null = no document) and runs the trigger for that write. */
async function write(trigger, path, params, beforeData, afterData) {
  const ref = db.doc(path);
  if (beforeData) await ref.set(beforeData); else await ref.delete();
  const before = await ref.get();
  if (afterData) await ref.set(afterData); else await ref.delete();
  const after = await ref.get();
  await handlers[trigger].run({ params, data: { before, after } });
}
const tokens = () => sent.map((message) => message.token).sort();
const members = ["token-alex", "token-sam"];

// Calendar events

const training = { type: "TRAINING", year: 2030, month: 1, day: 15, hour: 19, minute: 30, likes: [], dislikes: [] };
const event = (beforeData, afterData) => write(
  "notifyTeamEventCreated", `clubs/${clubId}/team_events/e1`, { clubId, eventId: "e1" }, beforeData, afterData,
);

integration("event: a new event is pushed to the active members of its team only", async () => {
  await event(null, training);
  assert.deepEqual(tokens(), members);
});

integration("event: the push names the team and the time and links to the event", async () => {
  await event(null, training);
  const [message] = sent;
  assert.match(message.notification.title, /First FC/);
  assert.match(message.notification.title, /Training/);
  assert.match(JSON.stringify(message.notification), /15\.01\.2030 um 19:30 Uhr/);
  assert.equal(message.data.clubId, clubId);
  assert.equal(message.data.eventId, "e1");
});

integration("event: a reaction on an existing event sends nothing", async () => {
  await event(training, { ...training, likes: ["Sam"] });
  assert.deepEqual(sent, []);
});

integration("event: deleting an event sends nothing", async () => {
  await event(training, null);
  assert.deepEqual(sent, []);
});

integration("event: a team that is being deleted gets nothing", async () => {
  await db.doc(`team_registry/${clubId}`).update({ status: "deleting" });
  await event(null, training);
  assert.deepEqual(sent, []);
});

integration("event: a team that does not exist gets nothing", async () => {
  await db.doc(`team_registry/${clubId}`).delete();
  await event(null, training);
  assert.deepEqual(sent, []);
});

integration("event: a member who logged out on their device gets nothing there", async () => {
  await db.doc("account_push/sam/devices/phone").delete();
  await event(null, training);
  assert.deepEqual(tokens(), ["token-alex"]);
});

// Availability

const round = { isActive: true, roundId: "round1", scheduledTimeLabel: "15.01.2030 20:00" };
const availability = (beforeData, afterData) => write(
  "notifyAvailabilityStarted", `clubs/${clubId}/sessions/current_availability`, { clubId }, beforeData, afterData,
);

integration("availability: the first round is pushed to the active members of its team only", async () => {
  await availability(null, round);
  assert.deepEqual(tokens(), members);
});

integration("availability: the push carries what the app needs to open the round", async () => {
  await availability(null, round);
  const { data, notification } = sent[0];
  assert.deepEqual([data.type, data.clubId, data.roundId], ["availability_started", clubId, "round1"]);
  assert.equal(notification.title, "Zocken?");
  assert.equal(notification.body, "Treffpunkt: 15.01.2030 um 20:00 Uhr?");
});

integration("availability: title and text chosen by the host are used", async () => {
  await availability(null, { ...round, notificationTitle: "Heute Abend?", notificationBody: "Liga" });
  assert.deepEqual(sent[0].notification, { title: "Heute Abend?", body: "Liga" });
});

integration("availability: reactivating the session is pushed", async () => {
  await availability({ ...round, isActive: false }, round);
  assert.deepEqual(tokens(), members);
});

integration("availability: a new round replacing an active one is pushed", async () => {
  await availability(round, { ...round, roundId: "round2" });
  assert.deepEqual(tokens(), members);
});

integration("availability: editing the running round sends nothing", async () => {
  await availability(round, { ...round, scheduledTimeLabel: "15.01.2030 21:00" });
  assert.deepEqual(sent, []);
});

integration("availability: ending the round sends nothing", async () => {
  await availability(round, { ...round, isActive: false });
  assert.deepEqual(sent, []);
});

integration("availability: deleting the session sends nothing", async () => {
  await availability(round, null);
  assert.deepEqual(sent, []);
});

integration("availability: a team that is being deleted gets nothing", async () => {
  await db.doc(`team_registry/${clubId}`).update({ status: "deleting" });
  await availability(null, round);
  assert.deepEqual(sent, []);
});

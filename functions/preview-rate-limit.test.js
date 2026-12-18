const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const { deleteApp, getApp, getApps, initializeApp } = require("firebase-admin/app");

// Who the invitation preview counts failed attempts against. Runs the real callable from index.js, because the
// caller's address is read from the request there.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
let handlers;

before(() => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  process.env.GCLOUD_PROJECT = projectId;
  initializeApp({ projectId });
  handlers = require("./index");
  require("firebase-functions").logger.info = () => {};
});
beforeEach(async () => {
  if (!host) return;
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
});
after(async () => {
  if (getApps().length) await deleteApp(getApp());
});

function integration(name, callback) {
  test(name, { skip: !host }, callback);
}

/** Guesses a wrong code and returns what the caller is told. */
async function guess(rawRequest) {
  try {
    await handlers.previewTeamInvitation.run({ data: { code: "AAAAAAAAAA" }, rawRequest });
    return "ok";
  } catch (error) {
    return error.message;
  }
}
const via = (forwardedFor) => ({ headers: { "x-forwarded-for": forwardedFor } });
async function exhaust(request) {
  for (let i = 0; i < 20; i++) assert.equal(await guess(request(i)), "invitation-invalid");
}

integration("twenty wrong codes from one address lock that address", async () => {
  await exhaust(() => via("203.0.113.7"));
  assert.equal(await guess(via("203.0.113.7")), "too-many-attempts");
});

integration("a different forged header on every request does not escape the limit", async () => {
  await exhaust((i) => via(`10.9.${i}.1, 203.0.113.7`));
  assert.equal(await guess(via("10.9.99.1, 203.0.113.7")), "too-many-attempts");
  assert.equal(await guess(via("1.1.1.1, 2.2.2.2,203.0.113.7")), "too-many-attempts");
});

integration("a caller cannot lock out somebody else by forging their address", async () => {
  await exhaust(() => via("198.51.100.4, 203.0.113.7"));
  assert.equal(await guess(via("198.51.100.4")), "invitation-invalid");
});

integration("different callers do not share a limit", async () => {
  await exhaust(() => via("203.0.113.7"));
  assert.equal(await guess(via("203.0.113.8")), "invitation-invalid");
});

integration("without the header the connection address is used", async () => {
  await exhaust(() => ({ headers: {}, ip: "203.0.113.7" }));
  assert.equal(await guess({ headers: {}, ip: "203.0.113.7" }), "too-many-attempts");
  assert.equal(await guess({ headers: {}, ip: "203.0.113.8" }), "invitation-invalid");
});

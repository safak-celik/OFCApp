import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";
import test from "node:test";

const host = process.env.FIRESTORE_EMULATOR_HOST;
assert.ok(host, "Run this test through firebase emulators:exec --only firestore.");
assert.ok(["localhost", "127.0.0.1", "[::1]"].includes(new URL(`http://${host}`).hostname),
    "Only a local emulator may be used.");
const project = process.env.GCLOUD_PROJECT || "demo-ofc-lineup";
assert.ok(project.startsWith("demo-"), "Use a demo-* project, never a live Firebase project.");
const base = `http://${host}/v1/projects/${project}/databases/(default)/documents`;

function token(uid) {
  const encode = (data) => Buffer.from(JSON.stringify(data)).toString("base64url");
  return `${encode({alg: "none", typ: "JWT"})}.${encode({
    sub: uid, user_id: uid, aud: project,
    iss: `https://securetoken.google.com/${project}`,
    iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600,
    email_verified: true,
    firebase: {sign_in_provider: "password"},
  })}.`;
}

function value(data) {
  if (typeof data === "string") return {stringValue: data};
  if (typeof data === "boolean") return {booleanValue: data};
  if (typeof data === "number") return {integerValue: String(data)};
  return {mapValue: {fields: fields(data)}};
}

function fields(data) {
  return Object.fromEntries(Object.entries(data).map(([key, data]) => [key, value(data)]));
}

async function request(method, path, auth, data) {
  const response = await fetch(`${base}/${path}`, {
    method,
    headers: {
      ...(auth ? {Authorization: `Bearer ${auth}`} : {}),
      "Content-Type": "application/json",
    },
    ...(data ? {body: JSON.stringify({fields: fields(data)})} : {}),
  });
  const body = await response.text();
  return {status: response.status, body};
}

async function allowed(method, path, auth, data) {
  const response = await request(method, path, auth, data);
  assert.ok(response.status >= 200 && response.status < 300, `${method} ${path}: ${response.status} ${response.body}`);
  return response;
}

async function denied(method, path, auth, data) {
  const response = await request(method, path, auth, data);
  assert.equal(response.status, 403, `${method} ${path}: ${response.status} ${response.body}`);
}

const hostAuth = token("lineup-host");
const memberAuth = token("lineup-member");
const otherAuth = token("lineup-other");
const path = "clubs/lineup-test-a/lineup_presets/standard";
const player = {id: "alex", name: "Alex", position: "ST"};
const preset = {
  name: "Standard", formation: "F_4_3_3", assignments: {ST: player},
  revision: 1, createdAt: 1, createdBy: "Alex", updatedAt: 1, updatedBy: "Alex",
};

test("team lineup presets enforce membership, host rights, schema and revisions", async () => {
  for (const [uid, playerName, clubId, isHost] of [
    ["lineup-host", "Alex", "lineup-test-a", true],
    ["lineup-member", "Sam", "lineup-test-a", false],
    ["lineup-other", "Robin", "lineup-test-b", true],
  ]) {
    await allowed("PATCH", `team_registry/${clubId}/members/${uid}`, "owner", {
      playerName, role: isHost ? "host" : "member", status: "active",
    });
  }
  await allowed("PATCH", "clubs/lineup-test-a/lineup_visibility/current", "owner", {isPublic: true});
  await allowed("PATCH", "clubs/lineup-test-a/lineup/current", "owner", {
    formation: "F_4_2_3_1_WIDE", assignments: {}, updatedAt: 1, updatedAtFormatted: "test", updatedBy: "Alex",
  });
  await allowed("PATCH", path, hostAuth, preset);
  await allowed("GET", path, memberAuth);
  await allowed("GET", "clubs/lineup-test-a/lineup_presets", memberAuth);
  await denied("GET", path, otherAuth);
  await denied("GET", "clubs/lineup-test-a/lineup_presets", otherAuth);
  await denied("GET", path);
  await denied("PATCH", path, memberAuth, {...preset, revision: 2, updatedBy: "Sam"});
  await denied("DELETE", path, memberAuth);
  await denied("PATCH", path, otherAuth, {...preset, revision: 2, updatedBy: "Robin"});
  await denied("DELETE", path, otherAuth);
  await denied("PATCH", path, hostAuth, {...preset, name: "Stale"});
  for (const invalid of [
    {name: ""}, {name: "   "}, {name: "x".repeat(61)}, {formation: "unknown"},
    {assignments: {INVALID: player}}, {assignments: {ST: "not-a-player"}},
    {assignments: {ST: {...player, id: ""}}}, {assignments: {ST: {...player, name: 7}}},
    {assignments: {ST: {...player, extra: "unexpected"}}}, {updatedBy: "Sam"},
    {createdAt: 2}, {createdBy: "Sam"}, {extra: "unexpected"},
  ]) {
    await denied("PATCH", path, hostAuth, {...preset, revision: 2, ...invalid});
  }
  await denied("PATCH", "clubs/lineup-test-a/lineup_presets/spoofed", hostAuth, {...preset, createdBy: "Sam"});
  await allowed("PATCH", path, hostAuth, {...preset, name: "Attacke", revision: 2, updatedAt: 2});

  const models = await readFile(new URL("../shared/src/commonMain/kotlin/com/example/clubsrating/presentation/lineup/LineupModels.kt", import.meta.url), "utf8");
  const formations = [...models.matchAll(/^\s+(F_[A-Z0-9_]+)\("/gm)].map((match) => match[1]);
  assert.equal(formations.length, 30);
  for (const formation of formations) {
    await allowed("PATCH", `clubs/lineup-test-a/lineup_presets/${formation}`, hostAuth, {...preset, formation});
  }
  const full = {
    GK: player, LB: player, LCB: player, RCB: player, RB: player,
    LCM: player, CM: player, RCM: player, LW: player, ST: player, RW: player,
  };
  await allowed("PATCH", "clubs/lineup-test-a/lineup_presets/full", hostAuth, {...preset, assignments: full});
  await denied("PATCH", "clubs/lineup-test-a/lineup_presets/too-many", hostAuth, {...preset, assignments: {...full, CAM: player}});
  await allowed("DELETE", path, hostAuth);
  const active = await allowed("GET", "clubs/lineup-test-a/lineup/current", memberAuth);
  assert.equal(JSON.parse(active.body).fields.formation.stringValue, "F_4_2_3_1_WIDE");
});

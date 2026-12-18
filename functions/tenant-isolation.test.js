const { test, before, beforeEach } = require("node:test");
const assert = require("node:assert/strict");

// Runs firestore.rules in the emulator: two teams, each with its own host and data.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const root = `http://${host}/v1/projects/${projectId}/databases/(default)/documents`;
const A = "pt_common-gen5_100";
const B = "pt_common-gen5_200";
const clubA = `clubs/${A}`;

function token(uid, { verified = true, provider = "password" } = {}) {
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString("base64url");
  const now = Math.floor(Date.now() / 1000);
  return `${encode({ alg: "none", typ: "JWT" })}.${encode({
    sub: uid, user_id: uid, aud: projectId, iss: `https://securetoken.google.com/${projectId}`,
    iat: now, exp: now + 3600, auth_time: now,
    email_verified: verified, firebase: { sign_in_provider: provider, identities: {} },
  })}.`;
}

const hostA = token("host-a");
const memberA = token("member-a");
const hostB = token("host-b");
const outsiders = {
  "a host of another team": hostB,
  "a removed member": token("removed-a"),
  "an account without any team": token("stranger"),
  "a member with an unverified email": token("member-a", { verified: false }),
  "an anonymous session": token("member-a", { provider: "anonymous" }),
  "a signed-out client": null,
};

function field(value) {
  if (typeof value === "string") return { stringValue: value };
  if (typeof value === "number") return Number.isInteger(value) ? { integerValue: String(value) } : { doubleValue: value };
  if (typeof value === "boolean") return { booleanValue: value };
  if (Array.isArray(value)) return { arrayValue: { values: value.map(field) } };
  return { mapValue: { fields: fields(value) } };
}
function fields(data) {
  return Object.fromEntries(Object.entries(data).map(([key, value]) => [key, field(value)]));
}

async function call(method, path, auth, data, query = "") {
  const response = await fetch(`${root}/${path}${query}`, {
    method,
    headers: { ...(auth ? { Authorization: `Bearer ${auth}` } : {}), "Content-Type": "application/json" },
    ...(data ? { body: JSON.stringify({ fields: fields(data) }) } : {}),
  });
  return { status: response.status, body: await response.text() };
}
async function allowed(method, path, auth, data, query) {
  const { status, body } = await call(method, path, auth, data, query);
  assert.ok(status >= 200 && status < 300, `expected ${method} ${path} to be allowed: ${status} ${body}`);
}
async function denied(method, path, auth, data, query) {
  const { status, body } = await call(method, path, auth, data, query);
  assert.equal(status, 403, `expected ${method} ${path} to be denied: ${status} ${body}`);
}
const seed = (path, data) => allowed("PATCH", path, "owner", data);

const members = [
  [A, "host-a", "Alex", "host", "active"],
  [A, "member-a", "Sam", "member", "active"],
  [A, "removed-a", "Kim", "host", "removed"],
  [B, "host-b", "Robin", "host", "active"],
];
const participants = ["Alex", "Sam", "Kim", "Robin"];
const readable = [
  `team_registry/${A}`, `team_registry/${A}/members/host-a`, `team_registry/${A}/players/p1`,
  clubA, `${clubA}/sessions/current_poll`, `${clubA}/sessions/current_potd`,
  `${clubA}/poll_rounds/poll1`, `${clubA}/poll_rounds/poll1/user_ratings/Alex`, `${clubA}/poll_summaries/poll1`,
  `${clubA}/potd_rounds/potd1`, `${clubA}/potd_rounds/potd1/user_votes/Alex`,
  `${clubA}/potd_winners/potd1`, `${clubA}/potd_state/current`,
  `${clubA}/lineup/current`, `${clubA}/lineup_presets/standard`, `${clubA}/team_events/event1`,
];
const collections = [
  `team_registry/${A}/members`, `team_registry/${A}/players`, `${clubA}/poll_rounds`, `${clubA}/poll_summaries`,
  `${clubA}/potd_rounds`, `${clubA}/potd_winners`, `${clubA}/lineup_presets`, `${clubA}/team_events`,
];

beforeEach(async () => {
  if (!host) return;
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  for (const [team, uid, playerName, role, status] of members) {
    await seed(`team_registry/${team}/members/${uid}`, { playerName, role, status });
  }
  for (const path of readable.filter((entry) => !entry.includes("/members/"))) await seed(path, { seeded: true });
  await seed(`${clubA}/sessions/current_poll`, { isActive: true, pollId: "poll1", endTime: 0, selectedParticipants: participants });
  await seed(`${clubA}/sessions/current_potd`, { isActive: true, potdId: "potd1", endTime: 0 });
  await seed(`${clubA}/potd_rounds/potd1`, { selectedParticipants: participants });
  await seed(`${clubA}/team_events/event1`, { type: "training", likes: ["Alex"], dislikes: [] });
  await seed(`team_registry/${A}/invitations/inv1`, { status: "active" });
  await seed(`${clubA}/app_feedback/feedback1`, { seeded: true });
});

function rules(name, callback, options = {}) {
  test(name, { skip: !host, ...options }, callback);
}

// Reads

rules("an active member can read the data of their own team", async () => {
  for (const path of [...readable, ...collections]) await allowed("GET", path, memberA);
});

for (const [who, auth] of Object.entries(outsiders)) {
  rules(`${who} cannot read or list any team data`, async () => {
    for (const path of [...readable, ...collections]) await denied("GET", path, auth);
  });
}

rules("invitations and feedback are readable by the team's hosts only", async () => {
  for (const path of [`team_registry/${A}/invitations/inv1`, `${clubA}/app_feedback/feedback1`]) {
    await allowed("GET", path, hostA);
    await denied("GET", path, memberA);
    await denied("GET", path, hostB);
  }
});

rules("the membership index is private to its account", async () => {
  const path = `account_teams/member-a/memberships/${A}`;
  await seed(path, { status: "active" });
  await allowed("GET", path, memberA);
  await denied("GET", path, hostA);
  await denied("GET", path, hostB);
});

rules("a public lineup opens only the lineup itself to other accounts", async () => {
  await seed(`${clubA}/lineup_visibility/current`, { isPublic: true });
  await allowed("GET", `${clubA}/lineup/current`, hostB);
  await denied("GET", `${clubA}/lineup_presets/standard`, hostB);
  await denied("GET", `team_registry/${A}/members`, hostB);
  await seed(`${clubA}/lineup_visibility/current`, { isPublic: false });
  await denied("GET", `${clubA}/lineup/current`, hostB);
});

// Server-only data

rules("not even a host can write the team registry directly", async () => {
  for (const [path, data] of [
    [`team_registry/${A}`, { status: "active" }],
    [`team_registry/${A}/members/host-b`, { role: "host", status: "active" }],
    [`team_registry/${A}/players/p2`, { name: "Injected" }],
    [`team_registry/${A}/invitations/inv2`, { status: "active" }],
    [`account_teams/host-a/memberships/${B}`, { status: "active" }],
  ]) {
    await denied("PATCH", path, hostA, data);
  }
  await denied("DELETE", `team_registry/${A}/members/member-a`, hostA);
});

rules("invitation codes, attempt counters and registration data are closed to clients", async () => {
  for (const path of [
    "team_invitation_codes/hash", "team_invitation_attempts/host-a", "team_invitation_preview_attempts/key",
    "team_registration_owners/host-a", "team_registration_emails/hash", "team_registration_control/state", "team_disputes/d1",
  ]) {
    await seed(path, { seeded: true });
    await denied("GET", path, hostA);
    await denied("PATCH", path, hostA, { seeded: false });
    await denied("DELETE", path, hostA);
  }
});

rules("the paths of the removed availability poll are closed, also for hosts", async () => {
  for (const path of [`${clubA}/sessions/current_availability`, `${clubA}/availability_rounds/round1`]) {
    await seed(path, { isActive: true });
    await denied("GET", path, hostA);
    await denied("PATCH", path, hostA, { isActive: true });
  }
});

// Host-only writes

const hostWrites = [
  [`${clubA}/sessions/current_poll`, { isActive: false }],
  [`${clubA}/sessions/current_potd`, { isActive: false }],
  [`${clubA}/poll_rounds/new`, { selectedParticipants: ["Sam"] }],
  [`${clubA}/poll_summaries/new`, { entries: [] }],
  [`${clubA}/potd_rounds/new`, { selectedParticipants: ["Sam"] }],
  [`${clubA}/potd_winners/new`, { playerName: "Sam" }],
  [`${clubA}/potd_state/new`, { playerName: "Sam" }],
  [`${clubA}/lineup_visibility/current`, { isPublic: true }],
];

rules("a host can write the host-managed documents of their own team", async () => {
  for (const [path, data] of hostWrites) await allowed("PATCH", path, hostA, data);
});

rules("members, removed hosts and hosts of another team cannot write host-managed documents", async () => {
  for (const auth of [memberA, outsiders["a removed member"], hostB]) {
    for (const [path, data] of hostWrites) await denied("PATCH", path, auth, data);
  }
});

rules("only a host of the team can delete its rounds, results, votes and events", async () => {
  const paths = [
    `${clubA}/poll_summaries/poll1`,
    `${clubA}/potd_rounds/potd1/user_votes/Alex`, `${clubA}/potd_rounds/potd1`, `${clubA}/potd_winners/potd1`,
    `${clubA}/potd_state/current`,
    `${clubA}/team_events/event1`,
  ];
  for (const path of paths) {
    await denied("DELETE", path, memberA);
    await denied("DELETE", path, hostB);
  }
  for (const path of paths) await allowed("DELETE", path, hostA);
});

rules("a cast poll ballot and its round cannot be deleted by anybody, hosts included", async () => {
  for (const path of [`${clubA}/poll_rounds/poll1/user_ratings/Alex`, `${clubA}/poll_rounds/poll1`]) {
    for (const caller of [memberA, hostB, hostA]) await denied("DELETE", path, caller);
  }
});

// Voting identity

const votes = {
  "poll rating": [(name) => `${clubA}/poll_rounds/poll1/user_ratings/${name}`, (name) => ({ voterName: name, ratings: { Alex: 7 } })],
  "POTD vote": [(name) => `${clubA}/potd_rounds/potd1/user_votes/${name}`, () => ({ selectedPlayer: "Alex" })],
};

for (const [kind, [path, data]] of Object.entries(votes)) {
  rules(`a member can submit a ${kind} under their own name`, async () => {
    await allowed("PATCH", path("Sam"), memberA, data("Sam"));
  });

  rules(`nobody can submit a ${kind} under the name of a teammate`, async () => {
    await denied("PATCH", path("Kim"), memberA, data("Kim"));
    await denied("PATCH", path("Sam"), hostA, data("Sam"));
  });

  rules(`outsiders cannot submit a ${kind}, even under a selected name`, async () => {
    await denied("PATCH", path("Robin"), hostB, data("Robin"));
    await denied("PATCH", path("Kim"), outsiders["a removed member"], data("Kim"));
    await denied("PATCH", path("Sam"), outsiders["a member with an unverified email"], data("Sam"));
  });
}

rules("a POTD vote for oneself is rejected", async () => {
  await denied("PATCH", `${clubA}/potd_rounds/potd1/user_votes/Sam`, memberA, { selectedPlayer: "Sam" });
});

const rating = `${clubA}/poll_rounds/poll1/user_ratings/Sam`;
const rate = (ratings) => ({ voterName: "Sam", ratings });

rules("a ballot may carry its time, as a whole number and a short text", async () => {
  await allowed("PATCH", rating, memberA, { ...rate({ Alex: 7 }), createdAt: 1_700_000_000_000, createdAtFormatted: "2026-12-18T14:35:12.000Z" });
});

for (const [what, extra] of Object.entries({
  "a time that is not a number": { createdAt: "yesterday" },
  "a time as a decimal number": { createdAt: 1.5 },
  "a formatted time that is not a text": { createdAtFormatted: 12345 },
  "a formatted time longer than 64 characters": { createdAtFormatted: "x".repeat(65) },
})) {
  rules(`a ballot with ${what} is refused`, async () => {
    await denied("PATCH", rating, memberA, { ...rate({ Alex: 7 }), ...extra });
  });
}

rules("a member can rate any of the other participants from 1 to 10", async () => {
  await allowed("PATCH", rating, memberA, rate({ Alex: 1, Kim: 10, Robin: 5 }));
});

for (const [what, ratings] of Object.entries({
  "a rating above 10": { Alex: 11 },
  "a rating of 999": { Alex: 999 },
  "a rating of 0": { Alex: 0 },
  "a negative rating": { Alex: -3 },
  "a fractional rating": { Alex: 7.5 },
  "a rating that is text": { Alex: "10" },
  "one invalid rating among valid ones": { Alex: 7, Kim: 999 },
  "a rating for oneself": { Sam: 8 },
  "a rating for oneself among others": { Alex: 7, Sam: 10 },
  "a rating for someone who is not a participant": { Stranger: 8 },
  "an empty ballot": {},
  "ratings that are not a map": "Alex",
})) {
  rules(`${what} is rejected`, async () => {
    await denied("PATCH", rating, memberA, rate(ratings));
  });
}

rules("a ballot without ratings is rejected", async () => {
  await denied("PATCH", rating, memberA, { voterName: "Sam" });
});

rules("valid ratings cannot be replaced by invalid ones later", async () => {
  await allowed("PATCH", rating, memberA, rate({ Alex: 7 }));
  await denied("PATCH", rating, memberA, rate({ Alex: 999 }));
});

rules("a poll ballot cannot be changed after it was cast", async () => {
  await allowed("PATCH", rating, memberA, rate({ Alex: 7 }));
  await denied("PATCH", rating, memberA, rate({ Alex: 2 }));
  await denied("PATCH", rating, memberA, rate({ Alex: 7, Kim: 4 }));
  await denied("PATCH", rating, hostA, rate({ Alex: 2 }));
});

rules("a member cannot rate again: a host cannot remove the ballot, so it stays as it was cast", async () => {
  await allowed("PATCH", rating, memberA, rate({ Alex: 7 }));
  await denied("DELETE", rating, hostA);
  await denied("PATCH", rating, memberA, rate({ Alex: 2 }));
});

const potdVote = `${clubA}/potd_rounds/potd1/user_votes/Sam`;

rules("a POTD vote cannot be changed after it was cast", async () => {
  await allowed("PATCH", potdVote, memberA, { selectedPlayer: "Alex" });
  await denied("PATCH", potdVote, memberA, { selectedPlayer: "Kim" });
  await denied("PATCH", potdVote, memberA, { createdAt: 1 }, "?updateMask.fieldPaths=createdAt");
});

rules("a host cannot change a member's POTD vote", async () => {
  await allowed("PATCH", potdVote, memberA, { selectedPlayer: "Alex" });
  await denied("PATCH", potdVote, hostA, { selectedPlayer: "Kim" });
});

rules("a member can vote again after a host has removed their POTD vote", async () => {
  await allowed("PATCH", potdVote, memberA, { selectedPlayer: "Alex" });
  await allowed("DELETE", potdVote, hostA);
  await allowed("PATCH", potdVote, memberA, { selectedPlayer: "Kim" });
});

rules("votes are rejected once the round is closed", async () => {
  await seed(`${clubA}/sessions/current_poll`, { isActive: false, pollId: "poll1", endTime: 0, selectedParticipants: participants });
  await seed(`${clubA}/sessions/current_potd`, { isActive: false, potdId: "potd1", endTime: 0 });
  for (const [path, data] of Object.values(votes)) await denied("PATCH", path("Sam"), memberA, data("Sam"));
});

rules("poll and POTD votes are rejected after the deadline", async () => {
  await seed(`${clubA}/sessions/current_poll`, { isActive: true, pollId: "poll1", endTime: 1, selectedParticipants: participants });
  await seed(`${clubA}/sessions/current_potd`, { isActive: true, potdId: "potd1", endTime: 1 });
  for (const kind of ["poll rating", "POTD vote"]) {
    const [path, data] = votes[kind];
    await denied("PATCH", path("Sam"), memberA, data("Sam"));
  }
});

// Calendar reactions

const event = `${clubA}/team_events/event1`;
const onlyLikes = "?updateMask.fieldPaths=likes";

rules("a member can add their own reaction to an event", async () => {
  await allowed("PATCH", event, memberA, { likes: ["Alex", "Sam"] }, onlyLikes);
});

rules("a member cannot change other fields of an event", async () => {
  await denied("PATCH", event, memberA, { type: "match" }, "?updateMask.fieldPaths=type");
});

rules("a host of another team cannot react to an event", async () => {
  await denied("PATCH", event, hostB, { likes: ["Alex", "Robin"] }, onlyLikes);
});

rules("a member cannot remove or invent reactions of teammates", async () => {
  await denied("PATCH", event, memberA, { likes: [] }, onlyLikes);
  await denied("PATCH", event, memberA, { likes: ["Alex", "Kim"] }, onlyLikes);
});

const bothLists = "?updateMask.fieldPaths=likes&updateMask.fieldPaths=dislikes";

rules("a member can switch and withdraw their own reaction", async () => {
  await allowed("PATCH", event, memberA, { likes: ["Alex", "Sam"], dislikes: [] }, bothLists);
  await allowed("PATCH", event, memberA, { likes: ["Alex"], dislikes: ["Sam"] }, bothLists);
  await allowed("PATCH", event, memberA, { likes: ["Alex"], dislikes: [] }, bothLists);
});

rules("a member cannot remove or invent declines of teammates", async () => {
  await seed(event, { likes: [], dislikes: ["Alex"] });
  await denied("PATCH", event, memberA, { likes: [], dislikes: [] }, bothLists);
  await denied("PATCH", event, memberA, { likes: [], dislikes: ["Alex", "Kim"] }, bothLists);
  await denied("PATCH", event, memberA, { likes: ["Alex"], dislikes: [] }, bothLists);
});

rules("a host cannot forge reactions of teammates either", async () => {
  await denied("PATCH", event, hostA, { likes: ["Alex", "Sam"] }, onlyLikes);
});

rules("reactions must stay lists without duplicates", async () => {
  await denied("PATCH", event, memberA, { likes: ["Alex", "Sam", "Sam"] }, onlyLikes);
  await denied("PATCH", event, memberA, { likes: "Sam" }, onlyLikes);
  await denied("PATCH", event, memberA, { likes: { a: "Alex", b: "Sam" } }, onlyLikes);
});

rules("events that still store reactions as maps can be migrated by a reaction", async () => {
  await seed(event, { likes: { a: "Alex" }, dislikes: { b: "Kim" } });
  await denied("PATCH", event, memberA, { likes: ["Sam"], dislikes: ["Kim"] }, bothLists);
  await allowed("PATCH", event, memberA, { likes: ["Alex", "Sam"], dislikes: ["Kim"] }, bothLists);
});

// Creating events

const newEvent = `${clubA}/team_events/new`;
const eventData = (reactions) => ({
  type: "TRAINING", year: 2030, month: 1, day: 1, hour: 20, minute: 0, createdByUserId: "Alex", createdAt: 1,
  likes: ["Alex"], dislikes: [], ...reactions,
});

rules("a host can create an event with their own acceptance, as the app does", async () => {
  await allowed("PATCH", newEvent, hostA, eventData({}));
});

rules("a host can create an event without any reactions", async () => {
  await allowed("PATCH", newEvent, hostA, eventData({ likes: [] }));
});

rules("a host cannot create an event with invented reactions", async () => {
  for (const reactions of [
    { likes: ["Alex", "Sam"] }, { likes: ["Sam"] }, { likes: ["Alex", "Alex"] },
    { likes: [], dislikes: ["Sam"] }, { likes: [], dislikes: ["Alex"] }, { dislikes: ["Alex"] },
  ]) {
    await denied("PATCH", newEvent, hostA, eventData(reactions));
  }
});

rules("a member cannot create an event", async () => {
  await denied("PATCH", newEvent, memberA, { ...eventData({ likes: ["Sam"] }), createdByUserId: "Sam" });
});

// Feedback: the player name has to be the member's own

const feedback = (extra = {}) => ({
  designRating: 4, functionalityRating: 5, overallRating: 4, wishes: "Mehr Statistiken", wishesLength: 16,
  submittedAtMs: 1_700_000_000_000, installedAtMs: 1_690_000_000_000, clubKey: A, uid: "member-a", ...extra,
});

rules("a member can send feedback under their own player name or without one", async () => {
  await allowed("PATCH", `${clubA}/app_feedback/own-name`, memberA, feedback({ playerName: "Sam" }));
  await allowed("PATCH", `${clubA}/app_feedback/no-name`, memberA, feedback());
});

rules("feedback cannot be sent under the name of a teammate", async () => {
  await denied("PATCH", `${clubA}/app_feedback/other-name`, memberA, feedback({ playerName: "Alex" }));
  await denied("PATCH", `${clubA}/app_feedback/empty-name`, memberA, feedback({ playerName: "" }));
});

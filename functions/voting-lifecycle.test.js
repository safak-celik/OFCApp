const { test, before, beforeEach, after } = require("node:test");
const assert = require("node:assert/strict");
const { deleteApp, getApp, getApps, initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

// Runs the real poll and POTD handlers from index.js against the Firestore emulator. The emulator does not fire
// the triggers itself here; each test invokes them with the event Firestore would deliver.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const club = "clubs/pt_common-gen5_100";
const clubId = "pt_common-gen5_100";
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
});
after(async () => {
  if (getApps().length) await deleteApp(getApp());
});

function integration(name, callback, options = {}) {
  test(name, { skip: !host, ...options }, callback);
}

const data = async (path) => (await db.doc(path).get()).data();

const kinds = {
  poll: {
    session: `${club}/sessions/current_poll`, idField: "pollId", votes: (id) => `${club}/poll_rounds/${id}/user_ratings`,
    trigger: "autoEndPollWhenAllParticipantsVoted",
  },
  potd: {
    session: `${club}/sessions/current_potd`, idField: "potdId", votes: (id) => `${club}/potd_rounds/${id}/user_votes`,
    trigger: "autoEndPotdWhenAllParticipantsVoted",
  },
};

function start(kind, overrides = {}) {
  return db.doc(kind.session).set({
    isActive: true, [kind.idField]: "round1", endTime: 0, selectedParticipants: ["Alex", "Sam", "Kim"], ...overrides,
  });
}

async function members(statusByName) {
  for (const [index, [playerName, status]] of Object.entries(statusByName).entries()) {
    await db.doc(`team_registry/${clubId}/members/uid${index}`).set({ playerName, status });
  }
}

/** Stores a vote and runs the trigger for that write. */
async function vote(kind, voter, roundId = "round1") {
  await db.doc(`${kind.votes(roundId)}/${voter}`).set({ createdAt: 1 });
  await fireVote(kind, voter, roundId);
}
async function fireVote(kind, voter, roundId = "round1") {
  const after = await db.doc(`${kind.votes(roundId)}/${voter}`).get();
  await handlers[kind.trigger].run({
    params: { clubId, pollId: roundId, potdId: roundId, voterId: voter }, data: { after },
  });
}

// Auto-end, identical for poll and POTD

for (const [name, kind] of Object.entries(kinds)) {
  integration(`${name}: stays open while a participant has not voted`, async () => {
    await start(kind);
    await vote(kind, "Alex");
    await vote(kind, "Sam");
    assert.equal((await data(kind.session)).isActive, true);
  });

  integration(`${name}: ends with the last participant's vote`, async () => {
    await start(kind, { endTime: Date.now() + 60000 });
    for (const voter of ["Alex", "Sam", "Kim"]) await vote(kind, voter);
    const session = await data(kind.session);
    assert.deepEqual([session.isActive, session.endTime], [false, 0]);
  });

  integration(`${name}: voting again does not count as another participant`, async () => {
    await start(kind);
    for (const voter of ["Alex", "Alex", "Alex", "Sam"]) await vote(kind, voter);
    assert.equal((await data(kind.session)).isActive, true);
  });

  integration(`${name}: duplicate and blank participant names are not waited for`, async () => {
    await start(kind, { selectedParticipants: ["Alex", " Alex ", "", "Sam"] });
    await vote(kind, "Alex");
    await vote(kind, "Sam");
    assert.equal((await data(kind.session)).isActive, false);
  });

  integration(`${name}: a round without participants is never auto-ended`, async () => {
    await start(kind, { selectedParticipants: [] });
    await vote(kind, "Alex");
    assert.equal((await data(kind.session)).isActive, true);
  });

  integration(`${name}: a late event from a previous round does not end the current one`, async () => {
    await start(kind, { [kind.idField]: "round2", selectedParticipants: ["Alex"] });
    await vote(kind, "Alex", "round1");
    assert.equal((await data(kind.session)).isActive, true);
  });

  integration(`${name}: deleting a vote does nothing`, async () => {
    await start(kind, { selectedParticipants: ["Alex"] });
    await db.doc(`${kind.votes("round1")}/Sam`).set({ createdAt: 1 });
    await fireVote(kind, "Alex");
    assert.equal((await data(kind.session)).isActive, true);
  });

  integration(`${name}: the last votes arriving at the same time end the round`, async () => {
    await start(kind);
    const voters = ["Alex", "Sam", "Kim"];
    await Promise.all(voters.map((voter) => db.doc(`${kind.votes("round1")}/${voter}`).set({ createdAt: 1 })));
    await Promise.all(voters.map((voter) => fireVote(kind, voter)));
    assert.equal((await data(kind.session)).isActive, false);
  });

  integration(`${name}: a vote from someone who is no longer a participant does not stand in for a missing one`, async () => {
    await start(kind);
    await vote(kind, "Kim");
    await db.doc(kind.session).update({ selectedParticipants: ["Alex", "Sam"] });
    await vote(kind, "Alex");
    assert.equal((await data(kind.session)).isActive, true, "Sam has not voted yet");
  });

  // Who is expected to vote; mirrors VotingQuorumPolicy in the app.

  integration(`${name}: participants without an account are not waited for`, async () => {
    await members({ Alex: "active", Sam: "active" });
    await start(kind);
    await vote(kind, "Alex");
    assert.equal((await data(kind.session)).isActive, true);
    await vote(kind, "Sam");
    assert.equal((await data(kind.session)).isActive, false);
  });

  integration(`${name}: a participant who has left the team is not waited for`, async () => {
    await members({ Alex: "active", Sam: "active", Kim: "removed" });
    await start(kind);
    await vote(kind, "Alex");
    await vote(kind, "Sam");
    assert.equal((await data(kind.session)).isActive, false);
  });

  integration(`${name}: a team member who was not selected is not waited for`, async () => {
    await members({ Alex: "active", Sam: "active", Robin: "active" });
    await start(kind, { selectedParticipants: ["Alex", "Sam"] });
    await vote(kind, "Alex");
    await vote(kind, "Sam");
    assert.equal((await data(kind.session)).isActive, false);
  });

  integration(`${name}: names are matched without regard to case and whitespace`, async () => {
    await members({ "alex m": "active", SAM: "active" });
    await start(kind, { selectedParticipants: ["Alex M", "Sam", "Kim"] });
    await vote(kind, "alex m");
    assert.equal((await data(kind.session)).isActive, true);
    await vote(kind, "SAM");
    assert.equal((await data(kind.session)).isActive, false);
  });

  integration(`${name}: a round in which no participant has an account does not end by itself`, async () => {
    await members({ Robin: "active" });
    await start(kind);
    await vote(kind, "Robin");
    assert.equal((await data(kind.session)).isActive, true);
  });

  integration(`${name}: members of another team do not change who is waited for`, async () => {
    await db.doc("team_registry/pt_common-gen5_999/members/u1").set({ playerName: "Alex", status: "active" });
    await start(kind);
    await vote(kind, "Alex");
    assert.equal((await data(kind.session)).isActive, true);
  });
}

// Deadline

const expire = () => handlers.endExpiredVotingSessions.run({});
const session = (id, type, overrides) => db.doc(`${club}/sessions/${id}`).set({
  sessionType: type, isActive: true, [`${type}Id`]: "round1", endTime: Date.now() - 1000, ...overrides,
});

for (const type of ["poll", "potd"]) {
  const id = `current_${type}`;
  integration(`${type}: a session past its deadline is ended`, async () => {
    await session(id, type, {});
    await expire();
    const after = await data(`${club}/sessions/${id}`);
    assert.deepEqual([after.isActive, after.endTime], [false, 0]);
  });

  integration(`${type}: a session before its deadline stays open`, async () => {
    await session(id, type, { endTime: Date.now() + 60000 });
    await expire();
    assert.equal((await data(`${club}/sessions/${id}`)).isActive, true);
  });

  integration(`${type}: a session without a deadline stays open`, async () => {
    await session(id, type, { endTime: 0 });
    await expire();
    assert.equal((await data(`${club}/sessions/${id}`)).isActive, true);
  });
}

integration("one run ends the expired sessions of several teams", async () => {
  await session("current_poll", "poll", {});
  await db.doc("clubs/other/sessions/current_potd").set({ sessionType: "potd", isActive: true, potdId: "x", endTime: 1 });
  await expire();
  assert.equal((await data(`${club}/sessions/current_poll`)).isActive, false);
  assert.equal((await data("clubs/other/sessions/current_potd")).isActive, false);
});

integration("an already ended session is not touched", async () => {
  await session("current_poll", "poll", { isActive: false, endTime: 123 });
  await expire();
  assert.equal((await data(`${club}/sessions/current_poll`)).endTime, 123);
});

// POTD winner

const sessionPath = kinds.potd.session;
const winnerPath = `${club}/potd_winners/round1`;
const currentWinnerPath = `${club}/potd_state/current_winner`;

async function ballots(entries) {
  for (const [voter, selectedPlayer, createdAt] of entries) {
    await db.doc(`${kinds.potd.votes("round1")}/${voter}`).set({ selectedPlayer, createdAt });
  }
}
async function transition(beforeFields = {}, afterFields = {}) {
  await db.doc(sessionPath).set({ isActive: true, potdId: "round1", ...beforeFields });
  const before = await db.doc(sessionPath).get();
  await db.doc(sessionPath).set({ isActive: false, potdId: "round1", ...afterFields });
  const after = await db.doc(sessionPath).get();
  return { params: { clubId }, data: { before, after } };
}
const finalize = (event) => handlers.finalizePotdWinnerWhenSessionEnds.run(event);

integration("the player with the most votes becomes the winner", async () => {
  await ballots([["Alex", "Sam", 1], ["Kim", "Sam", 2], ["Sam", "Alex", 3]]);
  await finalize(await transition());
  const winner = await data(winnerPath);
  assert.deepEqual([winner.playerName, winner.voteCount, winner.potdId], ["Sam", 2, "round1"]);
  assert.deepEqual(await data(currentWinnerPath), winner);
});

integration("a tie goes to the player who received a vote first", async () => {
  await ballots([["Alex", "Sam", 20], ["Sam", "Kim", 10]]);
  await finalize(await transition());
  assert.equal((await data(winnerPath)).playerName, "Kim");
});

integration("a round without votes has no winner", async () => {
  await finalize(await transition());
  assert.equal(await data(winnerPath), undefined);
  assert.equal(await data(currentWinnerPath), undefined);
});

integration("a write that does not end the session awards nothing", async () => {
  await ballots([["Alex", "Sam", 1]]);
  await finalize(await transition({ isActive: false }));
  await finalize(await transition({}, { isActive: true }));
  await finalize(await transition({ potdId: "round0" }));
  assert.equal(await data(winnerPath), undefined);
});

integration("a redelivered event keeps the winner that was already awarded", async () => {
  await ballots([["Alex", "Sam", 1]]);
  const event = await transition();
  await finalize(event);
  const awarded = await data(winnerPath);
  await ballots([["Kim", "Alex", 2], ["Sam", "Alex", 3]]);
  await finalize(event);
  assert.deepEqual(await data(winnerPath), awarded);
});

integration("a late event for an old round does not replace the current winner once a new round runs", async () => {
  await ballots([["Alex", "Sam", 1]]);
  const event = await transition();
  await db.doc(sessionPath).set({ isActive: true, potdId: "round2" });
  await db.doc(currentWinnerPath).set({ playerName: "Robin", potdId: "round0" });
  await finalize(event);
  assert.equal((await data(winnerPath)).playerName, "Sam");
  assert.equal((await data(currentWinnerPath)).playerName, "Robin");
});

integration("a winner saved by someone else while the trigger was counting is not overwritten", async () => {
  await ballots([["Alex", "Sam", 1]]);
  const event = await transition();
  const saved = { playerName: "Kim", potdId: "round1", voteCount: 2, awardedAt: 1, awardedAtFormatted: "first" };
  // Another run (or the host's app) stores the winner after this run saw none and before it writes its own.
  const original = db.collection;
  db.collection = function (path) {
    const collection = original.call(this, path);
    if (path !== kinds.potd.votes("round1")) return collection;
    return {
      get: async () => {
        const votes = await collection.get();
        await db.doc(winnerPath).set(saved);
        return votes;
      },
    };
  };
  try {
    await finalize(event);
  } finally {
    db.collection = original;
  }
  assert.deepEqual(await data(winnerPath), saved);
  assert.deepEqual(await data(currentWinnerPath), saved);
});

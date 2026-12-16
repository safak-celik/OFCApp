const { test } = require("node:test");
const assert = require("node:assert/strict");
const { registerTeam } = require("./team-registry");

// The registration switch after the cutover. The other registration invariants are in favorite-match-store.test.js.
const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-favorite-matches";
const auth = {
  async verifyIdToken(uid) {
    return { uid, email: `${uid}@example.test`, email_verified: true, firebase: { sign_in_provider: "password" } };
  },
  async getUser(uid) {
    return { uid, email: `${uid}@example.test`, emailVerified: true, disabled: false };
  },
};
const input = { eaClubId: "100", platform: "common-gen5", displayName: "First FC", playerName: "Alex" };

test("switching registration off after the cutover closes it again, without leaving data behind", { skip: !host }, async () => {
  assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
  const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  assert.equal(response.ok, true);
  const app = require("firebase-admin").initializeApp({ projectId }, "team-registration-integration-tests");
  const db = app.firestore();
  try {
    const control = db.doc("team_registration_control/state");
    await control.set({ enabled: false, legacyResetComplete: true, legacyAccessDisabled: true });
    await assert.rejects(registerTeam(db, auth, "alex", input), { code: "registration-unavailable" });
    for (const collection of ["team_registry", "team_registration_owners", "team_registration_emails", "account_teams"]) {
      assert.equal((await db.collection(collection).listDocuments()).length, 0, collection);
    }
    await control.update({ enabled: true });
    assert.equal((await registerTeam(db, auth, "alex", input)).teamId, "pt_common-gen5_100");
  } finally {
    await app.delete();
  }
});

// The limit counts the teams an account registered and is still a member of.

const registry = require("./team-registry");

function slotTest(name, callback) {
  test(name, { skip: !host }, async () => {
    assert.match(host, /^(127\.0\.0\.1|localhost):8089$/);
    const response = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
    assert.equal(response.ok, true);
    const app = require("firebase-admin").initializeApp({ projectId }, "team-slot-integration-tests");
    const db = app.firestore();
    // Accounts share an address when their ids only differ after a "+", to test the per-address limit.
    const identity = (uid) => `${uid.split("+")[0]}@example.test`;
    const slotAuth = {
      async verifyIdToken(uid) {
        return { uid, email: identity(uid), email_verified: true, auth_time: Math.floor(Date.now() / 1000), firebase: { sign_in_provider: "password" } };
      },
      async getUser(uid) {
        return { uid, email: identity(uid), emailVerified: true, disabled: false };
      },
      async deleteUser() {},
    };
    const register = (id, uid = "alex") => registry.registerTeam(db, slotAuth, uid, { ...input, eaClubId: id });
    const team = (id) => `pt_common-gen5_${id}`;
    const api = {
      db,
      register,
      team,
      refused: (id, uid) => assert.rejects(register(id, uid), { code: "owner-already-registered" }),
      used: async (uid = "alex") => (await registry.teamRegistrationQuota(db, slotAuth, uid)).used,
      addHost: async (id, uid = "heir") => {
        const invitation = await registry.createTeamInvitation(db, slotAuth, "alex", { teamId: team(id), playerName: uid });
        await registry.redeemTeamInvitation(db, slotAuth, uid, { code: invitation.code });
        await registry.setTeamMemberRole(db, slotAuth, "alex", { teamId: team(id), memberId: uid, role: "host" });
      },
      leave: (id, uid = "alex") => registry.removeTeamMember(db, slotAuth, uid, { teamId: team(id), memberId: uid }),
      kick: (id, by = "heir") => registry.removeTeamMember(db, slotAuth, by, { teamId: team(id), memberId: "alex" }),
      demote: (id) => registry.setTeamMemberRole(db, slotAuth, "alex", { teamId: team(id), memberId: "alex", role: "member" }),
      deleteAccount: (uid) => registry.deleteAccount(db, slotAuth, uid, {}),
    };
    try {
      await db.doc("team_registration_control/state").set({ enabled: true, legacyResetComplete: true, legacyAccessDisabled: true });
      await callback(api);
    } finally {
      await app.delete();
    }
  });
}

slotTest("handing over both registered teams frees both places", async (t) => {
  for (const id of ["1", "2"]) {
    await t.register(id);
    await t.addHost(id);
  }
  await t.refused("3");
  await t.leave("1");
  await t.leave("2");
  assert.equal(await t.used(), 0);
  await t.register("3");
  await t.register("4");
  await t.refused("5");
});

slotTest("handing over one of two teams frees exactly one place", async (t) => {
  await t.register("1");
  await t.register("2");
  await t.addHost("1");
  await t.leave("1");
  assert.equal(await t.used(), 1);
  await t.register("3");
  await t.refused("4");
});

slotTest("a founder who was removed by another host gets the place back", async (t) => {
  await t.register("1");
  await t.register("2");
  await t.addHost("1");
  await t.kick("1");
  assert.equal(await t.used(), 1);
  await t.register("3");
});

slotTest("a founder who stays in the team as a member keeps using the place", async (t) => {
  await t.register("1");
  await t.register("2");
  await t.addHost("1");
  await t.demote("1");
  assert.equal(await t.used(), 2);
  await t.refused("3");
});

slotTest("a second account with the same address does not get extra places", async (t) => {
  await t.register("1");
  await t.register("2");
  assert.equal(await t.used("alex+second"), 2);
  await t.refused("3", "alex+second");
});

slotTest("a team that lives on after its founder deleted their account does not block the address", async (t) => {
  await t.register("1");
  await t.register("2");
  await t.addHost("1");
  await t.addHost("2");
  await t.deleteAccount("alex");
  assert.equal(await t.used("alex+new"), 0);
  await t.register("3", "alex+new");
});

slotTest("a reservation from the time of the one-team limit counts while the founder is in the team", async (t) => {
  await t.register("1");
  const reservations = [
    ...(await t.db.collection("team_registration_owners").get()).docs,
    ...(await t.db.collection("team_registration_emails").get()).docs,
  ];
  // Rewrite both into the old shape: no team suffix in the id, and no account id on the owner document.
  for (const doc of reservations) {
    const isOwner = doc.ref.parent.id === "team_registration_owners";
    const id = doc.id.replace(`_${t.team("1")}`, "");
    await t.db.doc(`${doc.ref.parent.id}/${id}`).set(isOwner ? { teamId: t.team("1") } : { teamId: t.team("1"), accountId: "alex" });
    await doc.ref.delete();
  }
  assert.equal(await t.used(), 1);
  await t.addHost("1");
  await t.leave("1");
  assert.equal(await t.used(), 0);
});

slotTest("parallel registrations after a handover still respect the limit", async (t) => {
  await t.register("1");
  await t.register("2");
  await t.addHost("1");
  await t.leave("1");
  const results = await Promise.allSettled(["3", "4", "5"].map((id) => t.register(id)));
  assert.equal(results.filter((result) => result.status === "fulfilled").length, 1);
  assert.equal(await t.used(), 2);
});

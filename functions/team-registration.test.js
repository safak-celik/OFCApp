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

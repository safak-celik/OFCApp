const { createHash } = require("node:crypto");
const { FieldValue } = require("firebase-admin/firestore");

class TeamRegistryError extends Error {
  constructor(code) {
    super(code);
    this.name = "TeamRegistryError";
    this.code = code;
  }
}

function fail(code) {
  throw new TeamRegistryError(code);
}

function normalizeTeam(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) fail("invalid-argument");
  const { eaClubId, platform, displayName, playerName } = input;
  if (typeof eaClubId !== "string" || !/^\d{1,20}$/.test(eaClubId) ||
      typeof platform !== "string" || !["common-gen5", "common-gen4", "nx"].includes(platform) ||
      typeof displayName !== "string" || !displayName.trim() || displayName.trim().length > 120 ||
      typeof playerName !== "string" || !playerName.trim() || playerName.trim().length > 120 ||
      /[\u0000-\u001f\u007f]/.test(displayName + playerName)) {
    fail("invalid-argument");
  }
  const canonicalClubId = eaClubId.replace(/^0+(?=\d)/, "");
  return {
    id: `ea_${platform}_${canonicalClubId}`,
    eaClubId: canonicalClubId,
    platform,
    displayName: displayName.trim(),
    playerName: playerName.trim(),
  };
}

async function verifiedIdentity(auth, idToken) {
  if (typeof idToken !== "string" || !idToken || idToken.length > 16384) fail("unauthenticated");
  const token = await auth.verifyIdToken(idToken, true);
  if (typeof token.uid !== "string" || !token.uid || token.uid.includes("/") ||
      typeof token.email !== "string" || !token.email.trim() || token.email_verified !== true ||
      !token.firebase?.sign_in_provider || token.firebase.sign_in_provider === "anonymous") {
    fail("unauthenticated");
  }
  const user = await auth.getUser(token.uid);
  if (user.uid !== token.uid || user.disabled || user.emailVerified !== true ||
      typeof user.email !== "string" || !user.email.trim() ||
      user.email.trim().toLowerCase() !== token.email.trim().toLowerCase()) {
    fail("unauthenticated");
  }
  return { uid: token.uid, email: user.email.trim().toLowerCase() };
}

// Internal only. Do not expose until EA verification and the legacy cutover are complete.
async function registerTeam(db, auth, idToken, input) {
  const identity = await verifiedIdentity(auth, idToken);
  const team = normalizeTeam(input);
  const emailHash = createHash("sha256").update(identity.email).digest("hex");
  const controlRef = db.doc("team_registration_control/state");
  const teamRef = db.doc(`team_registry/${team.id}`);
  const ownerRef = db.doc(`team_registration_owners/${identity.uid}`);
  const emailRef = db.doc(`team_registration_emails/${emailHash}`);
  const memberRef = teamRef.collection("members").doc(identity.uid);
  const playerRef = teamRef.collection("players").doc();
  const membershipRef = db.doc(`account_teams/${identity.uid}/memberships/${team.id}`);

  await db.runTransaction(async (transaction) => {
    const [control, existingTeam, existingOwner, existingEmail] = await transaction.getAll(
      controlRef, teamRef, ownerRef, emailRef,
    );
    if (!control.exists || control.get("enabled") !== true ||
        control.get("legacyResetComplete") !== true || control.get("legacyAccessDisabled") !== true) {
      fail("registration-unavailable");
    }
    if (existingTeam.exists) fail("team-already-registered");
    if (existingOwner.exists || existingEmail.exists) fail("owner-already-registered");
    const now = FieldValue.serverTimestamp();
    transaction.create(teamRef, {
      eaClubId: team.eaClubId, platform: team.platform, displayName: team.displayName,
      status: "active", createdAt: now,
    });
    transaction.create(ownerRef, { teamId: team.id, createdAt: now });
    transaction.create(emailRef, { teamId: team.id, accountId: identity.uid, createdAt: now });
    transaction.create(playerRef, {
      name: team.playerName, accountId: identity.uid, createdAt: now,
    });
    transaction.create(memberRef, {
      playerId: playerRef.id, playerName: team.playerName, role: "host", status: "active", createdAt: now,
    });
    transaction.create(membershipRef, { status: "active", createdAt: now });
  });
  return { teamId: team.id, playerId: playerRef.id };
}

module.exports = { TeamRegistryError, normalizeTeam, registerTeam };

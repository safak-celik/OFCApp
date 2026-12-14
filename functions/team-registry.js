const { createHash } = require("node:crypto");

const PLATFORMS = ["common-gen5", "common-gen4", "nx"];
const MAX_OPEN_DISPUTES_PER_ACCOUNT = 3;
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
      typeof platform !== "string" || !PLATFORMS.includes(platform) ||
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

function normalizeClubReference(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) fail("invalid-argument");
  const { eaClubId, platform } = input;
  if (typeof eaClubId !== "string" || !/^\d{1,20}$/.test(eaClubId) ||
      typeof platform !== "string" || !PLATFORMS.includes(platform)) {
    fail("invalid-argument");
  }
  const canonicalClubId = eaClubId.replace(/^0+(?=\d)/, "");
  return { id: `ea_${platform}_${canonicalClubId}`, eaClubId: canonicalClubId, platform };
}

/**
 * Looks the club up at EA. Returns { verified: true, name } when EA knows it, { verified: false } when EA is
 * unreachable (403/timeouts are common), and fails with "ea-club-not-found" when EA answers without the club.
 * Existence does not prove membership; contested clubs go through reportTeamDispute.
 */
async function verifyEaClub(eaClubId, platform, fetcher = fetch) {
  let payload;
  try {
    const url = new URL("https://proclubs.ea.com/api/fc/clubs/info");
    url.searchParams.set("platform", platform);
    url.searchParams.set("clubIds", eaClubId);
    const response = await fetcher(url, {
      headers: {
        Accept: "application/json",
        "User-Agent": "Mozilla/5.0 (OFCApp)",
        Referer: `https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${eaClubId}&platform=${platform}`,
        Origin: "https://www.ea.com",
      },
      signal: AbortSignal.timeout(10000),
    });
    if (!response.ok) return { verified: false };
    payload = await response.json();
  } catch {
    return { verified: false };
  }
  const entry = payload && typeof payload === "object" ? payload[eaClubId] : null;
  const name = typeof entry?.name === "string" ? entry.name.trim() : "";
  if (!name) fail("ea-club-not-found");
  return { verified: true, name: name.slice(0, 120) };
}

function registrationMode(control, uid) {
  if (!control.exists) return null;
  if (control.get("enabled") === true && control.get("legacyResetComplete") === true &&
      control.get("legacyAccessDisabled") === true) {
    return "live";
  }
  // Before the cutover only explicitly listed test accounts may register; their teams are marked for cleanup.
  const testAccounts = control.get("testAccountIds");
  if (Array.isArray(testAccounts) && testAccounts.includes(uid)) return "pre-cutover-test";
  return null;
}

async function registerTeam(db, auth, idToken, input, { verifyClub = null } = {}) {
  const identity = await verifiedIdentity(auth, idToken);
  const team = normalizeTeam(input);
  const ea = verifyClub ? await verifyClub(team.eaClubId, team.platform) : { verified: false };
  if (ea.verified) team.displayName = ea.name;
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
    const mode = registrationMode(control, identity.uid);
    if (!mode) fail("registration-unavailable");
    if (existingTeam.exists) fail("team-already-registered");
    if (existingOwner.exists || existingEmail.exists) fail("owner-already-registered");
    const now = FieldValue.serverTimestamp();
    transaction.create(teamRef, {
      eaClubId: team.eaClubId, platform: team.platform, displayName: team.displayName,
      eaVerified: ea.verified === true, registeredBy: identity.uid,
      preCutoverTest: mode === "pre-cutover-test", status: "active", createdAt: now,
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
  return { teamId: team.id, playerId: playerRef.id, displayName: team.displayName };
}

/** Manual review path for a club that is already registered by someone else. Stored server-only. */
async function reportTeamDispute(db, auth, idToken, input) {
  const identity = await verifiedIdentity(auth, idToken);
  const club = normalizeClubReference(input);
  const message = typeof input.message === "string" ? input.message.replace(/[\u0000-\u0009\u000b-\u001f\u007f]/g, "").trim() : "";
  if (message.length < 10 || message.length > 1000) fail("invalid-argument");

  const openDisputes = await db.collection("team_disputes")
    .where("accountId", "==", identity.uid)
    .where("status", "==", "open")
    .limit(MAX_OPEN_DISPUTES_PER_ACCOUNT)
    .get();
  if (openDisputes.size >= MAX_OPEN_DISPUTES_PER_ACCOUNT) fail("dispute-limit");

  const team = await db.doc(`team_registry/${club.id}`).get();
  const dispute = await db.collection("team_disputes").add({
    teamId: club.id, eaClubId: club.eaClubId, platform: club.platform, teamExists: team.exists,
    accountId: identity.uid, email: identity.email, message, status: "open",
    createdAt: FieldValue.serverTimestamp(),
  });
  return { disputeId: dispute.id };
}

module.exports = { TeamRegistryError, normalizeTeam, registerTeam, reportTeamDispute, verifyEaClub };

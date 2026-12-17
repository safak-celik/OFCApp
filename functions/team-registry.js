const { createHash, randomBytes } = require("node:crypto");

const PLATFORMS = ["common-gen5", "common-gen4", "nx"];
const MAX_OPEN_DISPUTES_PER_ACCOUNT = 3;
// Teams one account (and one email address) may have registered at the same time.
const MAX_TEAMS_PER_OWNER = 2;
// 32 symbols without 0/O/1/I; 10 symbols = 50 bits. 256 is a multiple of 32, so byte & 31 is uniform.
const CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
const CODE_LENGTH = 10;
const INVITATION_TTL_MS = 7 * 24 * 60 * 60 * 1000;
const REDEEM_WINDOW_MS = 60 * 60 * 1000;
const MAX_FAILED_REDEEMS_PER_WINDOW = 10;
// Looking a code up before sign-in is limited per caller address, not per account.
const MAX_FAILED_PREVIEWS_PER_WINDOW = 20;
const { FieldValue } = require("firebase-admin/firestore");

// The test project asks its own fake EA API, every other project asks EA.
const EA_API_BASE_URL = process.env.GCLOUD_PROJECT === "ofcapp-debug"
  ? "https://us-central1-ofcapp-debug.cloudfunctions.net/fakeEa/api/fc"
  : "https://proclubs.ea.com/api/fc";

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
  // "pt_" keeps personal teams apart from legacy club keys ("ea_..."), which share the clubs/{id} namespace.
  return {
    id: `pt_${platform}_${canonicalClubId}`,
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
  return { id: `pt_${platform}_${canonicalClubId}`, eaClubId: canonicalClubId, platform };
}

/**
 * Looks the club up at EA. Returns { verified: true, name } when EA knows it, { verified: false } when EA is
 * unreachable (403/timeouts are common), and fails with "ea-club-not-found" when EA answers without the club.
 * Existence does not prove membership; contested clubs go through reportTeamDispute.
 */
async function verifyEaClub(eaClubId, platform, fetcher = fetch) {
  let payload;
  try {
    const url = new URL(`${EA_API_BASE_URL}/clubs/info`);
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

/**
 * Teams the account or its email address has registered and whose founding account is still a member; handing a team
 * over frees the place. There is one reservation document per team. Documents without a team suffix are from the time
 * of the one-team limit; the owner documents among them carry the account only in their id. [read] is
 * `transaction.get` inside a transaction, or a plain read outside of one.
 */
async function registeredTeamCount(read, db, uid, emailHash) {
  const [legacyOwner, legacyEmail, ownedByAccount, ownedByEmail] = await Promise.all([
    read(db.doc(`team_registration_owners/${uid}`)),
    read(db.doc(`team_registration_emails/${emailHash}`)),
    read(db.collection("team_registration_owners").where("accountId", "==", uid)),
    read(db.collection("team_registration_emails").where("emailHash", "==", emailHash)),
  ]);
  const stillCounts = async (reservation, founder) => {
    const teamId = reservation.get("teamId");
    if (typeof teamId !== "string" || !teamId || typeof founder !== "string" || !founder) return true;
    const member = await read(db.doc(`team_registry/${teamId}/members/${founder}`));
    return member.exists && member.get("status") === "active";
  };
  const count = async (reservations) => (await Promise.all(reservations)).filter(Boolean).length;
  const [byAccount, byEmail] = await Promise.all([
    count([
      ...ownedByAccount.docs.map((doc) => stillCounts(doc, uid)),
      ...(legacyOwner.exists ? [stillCounts(legacyOwner, uid)] : []),
    ]),
    count([
      ...ownedByEmail.docs.map((doc) => stillCounts(doc, doc.get("accountId"))),
      ...(legacyEmail.exists ? [stillCounts(legacyEmail, legacyEmail.get("accountId"))] : []),
    ]),
  ]);
  return Math.max(byAccount, byEmail);
}

/** How many teams the signed-in account may still register, so the app can show it before the wizard starts. */
async function teamRegistrationQuota(db, auth, idToken) {
  const identity = await verifiedIdentity(auth, idToken);
  const emailHash = createHash("sha256").update(identity.email).digest("hex");
  const used = await registeredTeamCount((target) => target.get(), db, identity.uid, emailHash);
  return { used: Math.min(used, MAX_TEAMS_PER_OWNER), max: MAX_TEAMS_PER_OWNER };
}

async function registerTeam(db, auth, idToken, input, { verifyClub = null } = {}) {
  const identity = await verifiedIdentity(auth, idToken);
  const team = normalizeTeam(input);
  const ea = verifyClub ? await verifyClub(team.eaClubId, team.platform) : { verified: false };
  if (ea.verified) team.displayName = ea.name;
  const emailHash = createHash("sha256").update(identity.email).digest("hex");
  const controlRef = db.doc("team_registration_control/state");
  const teamRef = db.doc(`team_registry/${team.id}`);
  const ownerRef = db.doc(`team_registration_owners/${identity.uid}_${team.id}`);
  const emailRef = db.doc(`team_registration_emails/${emailHash}_${team.id}`);
  const memberRef = teamRef.collection("members").doc(identity.uid);
  const playerRef = teamRef.collection("players").doc();
  const membershipRef = db.doc(`account_teams/${identity.uid}/memberships/${team.id}`);

  await db.runTransaction(async (transaction) => {
    const [control, existingTeam] = await transaction.getAll(controlRef, teamRef);
    const registeredTeams = await registeredTeamCount((target) => transaction.get(target), db, identity.uid, emailHash);
    const mode = registrationMode(control, identity.uid);
    if (!mode) fail("registration-unavailable");
    if (existingTeam.exists) fail("team-already-registered");
    if (registeredTeams >= MAX_TEAMS_PER_OWNER) fail("owner-already-registered");
    const now = FieldValue.serverTimestamp();
    transaction.create(teamRef, {
      eaClubId: team.eaClubId, platform: team.platform, displayName: team.displayName,
      eaVerified: ea.verified === true, registeredBy: identity.uid,
      preCutoverTest: mode === "pre-cutover-test", status: "active", createdAt: now,
    });
    transaction.create(ownerRef, { teamId: team.id, accountId: identity.uid, createdAt: now });
    transaction.create(emailRef, { teamId: team.id, accountId: identity.uid, emailHash, createdAt: now });
    transaction.create(playerRef, {
      name: team.playerName, accountId: identity.uid, createdAt: now,
    });
    transaction.create(memberRef, {
      playerId: playerRef.id, playerName: team.playerName, role: "host", status: "active", createdAt: now,
    });
    transaction.create(membershipRef, {
      status: "active", role: "host", displayName: team.displayName,
      playerId: playerRef.id, playerName: team.playerName, createdAt: now,
    });
  });
  return { teamId: team.id, playerId: playerRef.id, displayName: team.displayName };
}

/** Manual review path for a club that is already registered by someone else. Stored server-only. */
/**
 * Whether nobody has registered this EA club yet, asked as soon as a club is picked so a taken club leads to the
 * conflict report right away instead of after the whole wizard. Registering still decides atomically.
 */
async function checkTeamAvailability(db, auth, idToken, input) {
  await verifiedIdentity(auth, idToken);
  const club = normalizeClubReference(input);
  const team = await db.doc(`team_registry/${club.id}`).get();
  return { available: !team.exists };
}

async function reportTeamDispute(db, auth, idToken, input) {
  const identity = await verifiedIdentity(auth, idToken);
  const club = normalizeClubReference(input);
  const message = typeof input.message === "string" ? input.message.replace(/[\u0000-\u0009\u000b-\u001f\u007f]/g, "").trim() : "";
  if (message.length < 10 || message.length > 1000) fail("invalid-argument");

  const dispute = db.collection("team_disputes").doc();
  // Counted and created in one transaction, so parallel reports cannot all pass the limit.
  await db.runTransaction(async (transaction) => {
    const openDisputes = await transaction.get(db.collection("team_disputes")
      .where("accountId", "==", identity.uid)
      .where("status", "==", "open")
      .limit(MAX_OPEN_DISPUTES_PER_ACCOUNT));
    if (openDisputes.size >= MAX_OPEN_DISPUTES_PER_ACCOUNT) fail("dispute-limit");
    const team = await transaction.get(db.doc(`team_registry/${club.id}`));
    transaction.create(dispute, {
      teamId: club.id, eaClubId: club.eaClubId, platform: club.platform, teamExists: team.exists,
      accountId: identity.uid, email: identity.email, message, status: "open",
      createdAt: FieldValue.serverTimestamp(),
    });
  });
  return { disputeId: dispute.id };
}

function normalizeTeamId(teamId) {
  // "ea_" ids only exist from registrations before the personal-team prefix was introduced.
  if (typeof teamId !== "string" || !/^(pt|ea)_(common-gen5|common-gen4|nx)_\d{1,20}$/.test(teamId)) fail("invalid-argument");
  return teamId;
}

function normalizeDocId(id) {
  if (typeof id !== "string" || !/^[A-Za-z0-9]{1,40}$/.test(id)) fail("invalid-argument");
  return id;
}

function normalizePlayerName(name) {
  if (typeof name !== "string") fail("invalid-argument");
  const trimmed = name.trim();
  if (!trimmed || trimmed.length > 120 || /[\u0000-\u001f\u007f]/.test(trimmed)) fail("invalid-argument");
  return trimmed;
}

/** Two names with the same key are one player: votes are matched to players ignoring case and whitespace. */
function playerNameKey(name) {
  return String(name || "").toLowerCase().replace(/\s+/g, "");
}

function generateInvitationCode() {
  return [...randomBytes(CODE_LENGTH)].map((byte) => CODE_ALPHABET[byte & 31]).join("");
}

function normalizeInvitationCode(input) {
  const code = typeof input === "string" ? input.toUpperCase().replace(/[\s-]/g, "") : "";
  return new RegExp(`^[${CODE_ALPHABET}]{${CODE_LENGTH}}$`).test(code) ? code : null;
}

function invitationCodeHash(code) {
  return createHash("sha256").update(code).digest("hex");
}

async function requireActiveHost(transaction, teamRef, uid) {
  const [team, member] = await transaction.getAll(teamRef, teamRef.collection("members").doc(uid));
  if (!team.exists || team.get("status") !== "active") fail("team-not-found");
  if (!member.exists || member.get("status") !== "active" || member.get("role") !== "host") fail("not-host");
  return team;
}

async function activeInvitationsBy(transaction, teamRef, uid) {
  const invitations = await transaction.get(
    teamRef.collection("invitations").where("createdBy", "==", uid).where("status", "==", "active"),
  );
  return invitations.docs;
}

function revokeInvitations(transaction, invitations, revokedBy, nowMs) {
  invitations.forEach((doc) => transaction.update(doc.ref, { status: "revoked", endedAtMs: nowMs, revokedBy }));
}

/** An invitation is only as good as its creator: it grants nothing once they are no longer an active host. */
async function isActiveHostInvitation(read, teamRef, invitation) {
  const createdBy = invitation.get("createdBy");
  if (typeof createdBy !== "string" || !createdBy) return false;
  const creator = await read(teamRef.collection("members").doc(createdBy));
  return creator.exists && creator.get("status") === "active" && creator.get("role") === "host";
}

/**
 * Creates a one-time code for an unclaimed player profile (existing playerId or a new playerName).
 * An active invitation of the same player is replaced. Only the hash is stored; the code is returned once.
 */
async function createTeamInvitation(db, auth, idToken, input, now = Date.now) {
  const identity = await verifiedIdentity(auth, idToken);
  if (!input || typeof input !== "object") fail("invalid-argument");
  const teamId = normalizeTeamId(input.teamId);
  const teamRef = db.doc(`team_registry/${teamId}`);
  const existingPlayerId = input.playerId == null ? null : normalizeDocId(input.playerId);
  const newPlayerName = existingPlayerId ? null : normalizePlayerName(input.playerName);
  const code = generateInvitationCode();
  const codeRef = db.doc(`team_invitation_codes/${invitationCodeHash(code)}`);
  const invitationRef = teamRef.collection("invitations").doc();
  const createdAtMs = now();
  const expiresAtMs = createdAtMs + INVITATION_TTL_MS;

  const playerId = await db.runTransaction(async (transaction) => {
    await requireActiveHost(transaction, teamRef, identity.uid);
    let playerRef;
    let playerName;
    if (existingPlayerId) {
      playerRef = teamRef.collection("players").doc(existingPlayerId);
      const player = await transaction.get(playerRef);
      if (!player.exists) fail("invalid-argument");
      if (player.get("accountId")) fail("player-already-claimed");
      playerName = player.get("name");
    } else {
      const players = await transaction.get(teamRef.collection("players"));
      if (players.docs.some((doc) => playerNameKey(doc.get("name")) === playerNameKey(newPlayerName))) fail("player-exists");
      playerRef = teamRef.collection("players").doc();
      playerName = newPlayerName;
    }
    const active = await transaction.get(
      teamRef.collection("invitations").where("playerId", "==", playerRef.id).where("status", "==", "active"),
    );
    if (!existingPlayerId) {
      transaction.create(playerRef, { name: playerName, accountId: null, createdAt: FieldValue.serverTimestamp() });
    }
    active.docs.forEach((doc) => transaction.update(doc.ref, { status: "replaced", endedAtMs: createdAtMs }));
    transaction.create(invitationRef, {
      playerId: playerRef.id, playerName, status: "active", createdBy: identity.uid, createdAtMs, expiresAtMs,
    });
    transaction.create(codeRef, { teamId, invitationId: invitationRef.id });
    return playerRef.id;
  });
  return { invitationId: invitationRef.id, playerId, code, expiresAtMs };
}

const MAX_IMPORTED_PLAYERS = 60;

/**
 * Host-only: creates unclaimed player profiles for names from the EA roster. Names already in the team
 * (ignoring case and whitespace) are skipped, so repeating the import is harmless. Invitations are created separately.
 */
async function importTeamPlayers(db, auth, idToken, input) {
  const identity = await verifiedIdentity(auth, idToken);
  if (!input || typeof input !== "object" || !Array.isArray(input.playerNames) ||
      !input.playerNames.length || input.playerNames.length > MAX_IMPORTED_PLAYERS) {
    fail("invalid-argument");
  }
  const teamRef = db.doc(`team_registry/${normalizeTeamId(input.teamId)}`);
  const names = input.playerNames.map(normalizePlayerName);

  return db.runTransaction(async (transaction) => {
    await requireActiveHost(transaction, teamRef, identity.uid);
    const existing = await transaction.get(teamRef.collection("players"));
    const known = new Set(existing.docs.map((doc) => playerNameKey(doc.get("name"))));
    let created = 0;
    names.forEach((name) => {
      if (known.has(playerNameKey(name))) return;
      known.add(playerNameKey(name));
      transaction.create(teamRef.collection("players").doc(), {
        name, accountId: null, source: "ea", createdAt: FieldValue.serverTimestamp(),
      });
      created += 1;
    });
    return { created, skipped: names.length - created };
  });
}

async function revokeTeamInvitation(db, auth, idToken, input, now = Date.now) {
  const identity = await verifiedIdentity(auth, idToken);
  if (!input || typeof input !== "object") fail("invalid-argument");
  const teamRef = db.doc(`team_registry/${normalizeTeamId(input.teamId)}`);
  const invitationRef = teamRef.collection("invitations").doc(normalizeDocId(input.invitationId));
  await db.runTransaction(async (transaction) => {
    await requireActiveHost(transaction, teamRef, identity.uid);
    const invitation = await transaction.get(invitationRef);
    if (!invitation.exists || invitation.get("status") !== "active") fail("invitation-invalid");
    transaction.update(invitationRef, { status: "revoked", endedAtMs: now(), revokedBy: identity.uid });
  });
  return { ok: true };
}

/**
 * Runs a code lookup under a failure limit. The attempt is reserved in a transaction before the code is looked at,
 * so parallel guesses cannot all pass the check, and released again unless the code turns out invalid or expired.
 */
async function withAttemptLimit(ref, maxFailures, nowMs, lookup) {
  const windowStartMs = await ref.firestore.runTransaction(async (transaction) => {
    const attempts = await transaction.get(ref);
    const fresh = !attempts.exists || nowMs - attempts.get("windowStartMs") > REDEEM_WINDOW_MS;
    const failures = fresh ? 0 : attempts.get("failures") || 0;
    if (failures >= maxFailures) fail("too-many-attempts");
    const start = fresh ? nowMs : attempts.get("windowStartMs");
    transaction.set(ref, { windowStartMs: start, failures: failures + 1 });
    return start;
  });
  let failed = false;
  try {
    return await lookup();
  } catch (error) {
    failed = error instanceof TeamRegistryError && ["invitation-invalid", "invitation-expired"].includes(error.code);
    throw error;
  } finally {
    // A failed release only leaves one attempt counted; it must not replace the actual result.
    if (!failed) await releaseAttempt(ref, windowStartMs).catch(() => {});
  }
}

async function releaseAttempt(ref, windowStartMs) {
  await ref.firestore.runTransaction(async (transaction) => {
    const attempts = await transaction.get(ref);
    if (!attempts.exists || attempts.get("windowStartMs") !== windowStartMs) return;
    const failures = (attempts.get("failures") || 0) - 1;
    if (failures > 0) transaction.update(ref, { failures });
    else transaction.delete(ref);
  });
}

/** Joins the team with the invited player profile. Any verified personal account may hold several memberships. */
async function redeemTeamInvitation(db, auth, idToken, input, now = Date.now) {
  const identity = await verifiedIdentity(auth, idToken);
  const nowMs = now();
  const attemptsRef = db.doc(`team_invitation_attempts/${identity.uid}`);
  return withAttemptLimit(attemptsRef, MAX_FAILED_REDEEMS_PER_WINDOW, nowMs, () => {
    const code = normalizeInvitationCode(input?.code);
    if (!code) fail("invitation-invalid");
    const codeRef = db.doc(`team_invitation_codes/${invitationCodeHash(code)}`);
    return db.runTransaction(async (transaction) => {
      const lookup = await transaction.get(codeRef);
      if (!lookup.exists) fail("invitation-invalid");
      const teamRef = db.doc(`team_registry/${lookup.get("teamId")}`);
      const invitationRef = teamRef.collection("invitations").doc(lookup.get("invitationId"));
      const memberRef = teamRef.collection("members").doc(identity.uid);
      const [team, invitation, member] = await transaction.getAll(teamRef, invitationRef, memberRef);
      if (!team.exists || team.get("status") !== "active" || !invitation.exists ||
          invitation.get("status") !== "active") {
        fail("invitation-invalid");
      }
      if (!await isActiveHostInvitation((ref) => transaction.get(ref), teamRef, invitation)) fail("invitation-invalid");
      if (invitation.get("expiresAtMs") < nowMs) fail("invitation-expired");
      if (member.exists && member.get("status") === "active") fail("already-member");
      const playerRef = teamRef.collection("players").doc(invitation.get("playerId"));
      const player = await transaction.get(playerRef);
      if (!player.exists || player.get("accountId")) fail("invitation-invalid");

      const playerName = player.get("name");
      const displayName = team.get("displayName");
      transaction.update(playerRef, { accountId: identity.uid, claimedAtMs: nowMs });
      transaction.set(memberRef, {
        playerId: playerRef.id, playerName, role: "member", status: "active", createdAt: FieldValue.serverTimestamp(),
      });
      transaction.set(db.doc(`account_teams/${identity.uid}/memberships/${teamRef.id}`), {
        status: "active", role: "member", displayName, playerId: playerRef.id, playerName,
        createdAt: FieldValue.serverTimestamp(),
      });
      transaction.update(invitationRef, { status: "redeemed", redeemedBy: identity.uid, endedAtMs: nowMs });
      transaction.delete(codeRef);
      return { teamId: teamRef.id, displayName, playerName };
    });
  });
}

/**
 * Shows which team a code belongs to before the invited person has an account. Reveals only the team name and
 * never changes anything. Unknown codes count against the caller's address (hashed), like failed redemptions do
 * for accounts.
 */
async function previewTeamInvitation(db, input, { ip = "", now = Date.now } = {}) {
  const nowMs = now();
  const callerKey = createHash("sha256").update(`preview:${ip || "unknown"}`).digest("hex");
  const attemptsRef = db.doc(`team_invitation_preview_attempts/${callerKey}`);
  return withAttemptLimit(attemptsRef, MAX_FAILED_PREVIEWS_PER_WINDOW, nowMs, async () => {
    const code = normalizeInvitationCode(input?.code);
    if (!code) fail("invitation-invalid");
    const lookup = await db.doc(`team_invitation_codes/${invitationCodeHash(code)}`).get();
    if (!lookup.exists) fail("invitation-invalid");
    const teamRef = db.doc(`team_registry/${lookup.get("teamId")}`);
    const [team, invitation] = await Promise.all([
      teamRef.get(), teamRef.collection("invitations").doc(lookup.get("invitationId")).get(),
    ]);
    if (!team.exists || team.get("status") !== "active" || !invitation.exists ||
        invitation.get("status") !== "active") {
      fail("invitation-invalid");
    }
    if (!await isActiveHostInvitation((ref) => ref.get(), teamRef, invitation)) fail("invitation-invalid");
    if (invitation.get("expiresAtMs") < nowMs) fail("invitation-expired");
    return { teamName: team.get("displayName") };
  });
}

function normalizeUid(uid) {
  if (typeof uid !== "string" || !/^[A-Za-z0-9_-]{1,128}$/.test(uid)) fail("invalid-argument");
  return uid;
}

/**
 * Whether [member] is the membership with which the team was registered. Team and founding membership were created in
 * one transaction and share their timestamp, so a founder who left and was invited back does not count.
 */
function isFoundingMembership(team, member) {
  const founded = team.get("createdAt");
  const joined = member.get("createdAt");
  return team.get("registeredBy") === member.id && Boolean(founded && joined && founded.isEqual(joined));
}

async function activeHostCount(transaction, teamRef) {
  const hosts = await transaction.get(
    teamRef.collection("members").where("role", "==", "host").where("status", "==", "active"),
  );
  return hosts.size;
}

/** Hosts promote members to host or demote hosts; the last active host cannot be demoted, the founder only by themselves. */
async function setTeamMemberRole(db, auth, idToken, input) {
  const identity = await verifiedIdentity(auth, idToken);
  if (!input || typeof input !== "object" || !["host", "member"].includes(input.role)) fail("invalid-argument");
  const teamRef = db.doc(`team_registry/${normalizeTeamId(input.teamId)}`);
  const memberId = normalizeUid(input.memberId);
  const memberRef = teamRef.collection("members").doc(memberId);
  await db.runTransaction(async (transaction) => {
    const team = await requireActiveHost(transaction, teamRef, identity.uid);
    const member = await transaction.get(memberRef);
    if (!member.exists || member.get("status") !== "active") fail("member-not-found");
    if (member.get("role") === input.role) return;
    if (input.role === "member" && memberId !== identity.uid && isFoundingMembership(team, member)) fail("founder-protected");
    if (input.role === "member" && await activeHostCount(transaction, teamRef) <= 1) fail("last-host");
    const invitations = input.role === "member" ? await activeInvitationsBy(transaction, teamRef, memberId) : [];
    revokeInvitations(transaction, invitations, identity.uid, Date.now());
    transaction.update(memberRef, { role: input.role });
    transaction.set(db.doc(`account_teams/${memberId}/memberships/${teamRef.id}`), { role: input.role }, { merge: true });
  });
  return { ok: true };
}

/**
 * Removes a member (hosts) or leaves the team (any member, memberId = own uid). The player profile becomes
 * claimable again through a new invitation. The last active host cannot leave; they transfer or delete the team.
 * Nobody but the founder can end the founder's membership.
 */
async function removeTeamMember(db, auth, idToken, input, now = Date.now) {
  const identity = await verifiedIdentity(auth, idToken);
  if (!input || typeof input !== "object") fail("invalid-argument");
  const teamRef = db.doc(`team_registry/${normalizeTeamId(input.teamId)}`);
  const memberId = normalizeUid(input.memberId);
  const memberRef = teamRef.collection("members").doc(memberId);
  await db.runTransaction(async (transaction) => {
    const team = memberId !== identity.uid ? await requireActiveHost(transaction, teamRef, identity.uid) : null;
    const member = await transaction.get(memberRef);
    if (!member.exists || member.get("status") !== "active") fail("member-not-found");
    if (team && isFoundingMembership(team, member)) fail("founder-protected");
    if (member.get("role") === "host" && await activeHostCount(transaction, teamRef) <= 1) fail("last-host");
    const playerRef = teamRef.collection("players").doc(member.get("playerId"));
    const player = await transaction.get(playerRef);
    revokeInvitations(transaction, await activeInvitationsBy(transaction, teamRef, memberId), identity.uid, now());
    transaction.update(memberRef, { status: "removed", endedAtMs: now(), removedBy: identity.uid });
    transaction.delete(db.doc(`account_teams/${memberId}/memberships/${teamRef.id}`));
    if (player.exists && player.get("accountId") === memberId) transaction.update(playerRef, { accountId: null });
  });
  return { ok: true };
}

// Members deleted per batch, each together with its membership index.
const MEMBER_DELETE_CHUNK = 200;

/**
 * Deletes a team, its memberships, invitations and reservations so the club can be registered again.
 * Feature data under clubs/{teamId} is deleted for "pt_" teams; early "ea_" ids share their key with legacy
 * clubs, so their feature data is only deleted after the cutover. Also used when the last host deletes their account.
 *
 * Every step can be repeated after a failure. The membership of [uid], the host running the deletion, is what
 * authorizes and locates a retry, so it is removed last and atomically with the team document.
 */
async function deleteTeamData(db, teamId, uid) {
  const teamRef = db.doc(`team_registry/${teamId}`);
  const [team, control, members, codes, emails, owners, collections] = await Promise.all([
    teamRef.get(),
    db.doc("team_registration_control/state").get(),
    teamRef.collection("members").get(),
    db.collection("team_invitation_codes").where("teamId", "==", teamId).get(),
    db.collection("team_registration_emails").where("teamId", "==", teamId).get(),
    db.collection("team_registration_owners").where("teamId", "==", teamId).get(),
    teamRef.listCollections(),
  ]);
  if (!team.exists) return;
  if (teamId.startsWith("pt_") || control.get("legacyAccessDisabled") === true) {
    await db.recursiveDelete(db.doc(`clubs/${teamId}`));
  }
  // Unlike a BulkWriter, a batch rejects when a write fails.
  const reservations = [...codes.docs, ...emails.docs, ...owners.docs];
  if (reservations.length) {
    const batch = db.batch();
    reservations.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
  }
  const subcollections = new Set(["players", "invitations", ...collections.map((collection) => collection.id)]);
  subcollections.delete("members");
  for (const id of subcollections) await db.recursiveDelete(teamRef.collection(id));

  const deleteMembership = (batch, memberId) => {
    batch.delete(teamRef.collection("members").doc(memberId));
    batch.delete(db.doc(`account_teams/${memberId}/memberships/${teamId}`));
  };
  const others = members.docs.map((member) => member.id).filter((memberId) => memberId !== uid);
  for (let i = 0; i < others.length; i += MEMBER_DELETE_CHUNK) {
    const batch = db.batch();
    others.slice(i, i + MEMBER_DELETE_CHUNK).forEach((memberId) => deleteMembership(batch, memberId));
    await batch.commit();
  }
  const last = db.batch();
  deleteMembership(last, uid);
  last.delete(teamRef);
  await last.commit();
}

async function deleteTeam(db, auth, idToken, input) {
  const identity = await verifiedIdentity(auth, idToken);
  if (!input || typeof input !== "object") fail("invalid-argument");
  const teamId = normalizeTeamId(input.teamId);
  const teamRef = db.doc(`team_registry/${teamId}`);
  // Mark first so no further invitation or membership change can start while data is removed. A team that is
  // already marked comes from an interrupted deletion, which its hosts may finish.
  await db.runTransaction(async (transaction) => {
    const [team, member] = await transaction.getAll(teamRef, teamRef.collection("members").doc(identity.uid));
    if (!team.exists || !["active", "deleting"].includes(team.get("status"))) fail("team-not-found");
    if (!member.exists || member.get("status") !== "active" || member.get("role") !== "host") fail("not-host");
    if (typeof input.confirmName !== "string" || input.confirmName.trim() !== team.get("displayName")) {
      fail("confirmation-mismatch");
    }
    transaction.update(teamRef, { status: "deleting", deletedBy: identity.uid });
  });
  await deleteTeamData(db, teamId, identity.uid);
  return { ok: true };
}

const RECENT_SIGN_IN_SECONDS = 5 * 60;

// Account deletion works for every personal account, also with an unverified email address.
async function accountIdentity(auth, idToken) {
  if (typeof idToken !== "string" || !idToken || idToken.length > 16384) fail("unauthenticated");
  const token = await auth.verifyIdToken(idToken, true);
  if (typeof token.uid !== "string" || !token.uid || token.uid.includes("/") ||
      !token.firebase?.sign_in_provider || token.firebase.sign_in_provider === "anonymous") {
    fail("unauthenticated");
  }
  return { uid: token.uid, authTime: Number(token.auth_time) || 0 };
}

/** Whether the team ends with this host's account: nobody else can run it, or its deletion has already begun. */
function endsWithHost(team, member, activeHosts) {
  return team.exists && member.exists && member.get("status") === "active" && member.get("role") === "host" &&
    (activeHosts <= 1 || team.get("status") === "deleting");
}

/** Teams in which the account is the only active host; they end with the account unless a host is appointed. */
async function soleHostTeams(db, uid) {
  const memberships = await db.collection(`account_teams/${uid}/memberships`).where("status", "==", "active").get();
  const result = [];
  for (const membership of memberships.docs) {
    if (membership.get("role") !== "host") continue;
    const teamRef = db.doc(`team_registry/${membership.id}`);
    const [team, members] = await Promise.all([teamRef.get(), teamRef.collection("members").where("status", "==", "active").get()]);
    const own = members.docs.find((member) => member.id === uid);
    const hosts = members.docs.filter((member) => member.get("role") === "host");
    if (own && endsWithHost(team, own, hosts.length)) {
      result.push({ teamId: membership.id, displayName: membership.get("displayName") || "", memberCount: members.size });
    }
  }
  return { soleHostTeams: result, membershipCount: memberships.size };
}

async function previewAccountDeletion(db, auth, idToken) {
  const identity = await accountIdentity(auth, idToken);
  return soleHostTeams(db, identity.uid);
}

/**
 * Ends all memberships of the account in one transaction, which also decides about last hosts: either every
 * sole-host team is confirmed, or nothing changes. Returns the ids of the teams to delete; in those the account stays
 * a host until the team is gone.
 */
async function leaveAllTeams(db, uid, confirmed, now) {
  return db.runTransaction(async (transaction) => {
    const memberships = await transaction.get(db.collection(`account_teams/${uid}/memberships`));
    const teamsToDelete = [];
    const leaving = [];
    for (const membership of memberships.docs) {
      const teamRef = db.doc(`team_registry/${membership.id}`);
      const [team, member] = await transaction.getAll(teamRef, teamRef.collection("members").doc(uid));
      if (!member.exists || member.get("status") !== "active") continue;
      const hosts = member.get("role") === "host" ? await activeHostCount(transaction, teamRef) : 0;
      if (endsWithHost(team, member, hosts)) {
        if (!confirmed.includes(teamRef.id)) fail("last-host");
        teamsToDelete.push(teamRef);
        continue;
      }
      const player = await transaction.get(teamRef.collection("players").doc(member.get("playerId")));
      const invitations = await activeInvitationsBy(transaction, teamRef, uid);
      leaving.push({ member, player, invitations });
    }
    for (const teamRef of teamsToDelete) transaction.update(teamRef, { status: "deleting", deletedBy: uid });
    for (const { member, player, invitations } of leaving) {
      revokeInvitations(transaction, invitations, uid, now());
      transaction.update(member.ref, { status: "removed", endedAtMs: now(), removedBy: uid });
      if (player.exists && player.get("accountId") === uid) transaction.update(player.ref, { accountId: null });
    }
    return teamsToDelete.map((teamRef) => teamRef.id);
  });
}

/**
 * Deletes the app feedback the account wrote; it holds the account id, the player name and free text. Goes through
 * the clubs instead of a collection group query: that also finds teams the account left long ago, and needs no index.
 */
async function deleteFeedbackBy(db, uid) {
  const clubs = await db.collection("clubs").listDocuments();
  const found = [];
  for (let i = 0; i < clubs.length; i += 20) {
    const snapshots = await Promise.all(
      clubs.slice(i, i + 20).map((club) => club.collection("app_feedback").where("uid", "==", uid).get()),
    );
    snapshots.forEach((snapshot) => found.push(...snapshot.docs));
  }
  // Batches reject when a write fails, so the account is not reported as deleted with feedback left behind.
  for (let i = 0; i < found.length; i += 400) {
    const batch = db.batch();
    found.slice(i, i + 400).forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
  }
}

/**
 * Deletes the personal account. Teams in which it is the only host are deleted only when listed in
 * input.deleteTeams (explicit confirmation in the app); other memberships end and their player profiles stay with
 * the team, the account's app feedback is deleted. Requires a sign-in within the last five minutes.
 */
async function deleteAccount(db, auth, idToken, input, { now = Date.now, unsubscribe = async () => {} } = {}) {
  const identity = await accountIdentity(auth, idToken);
  if (Math.floor(now() / 1000) - identity.authTime > RECENT_SIGN_IN_SECONDS) fail("recent-sign-in-required");
  const confirmed = Array.isArray(input?.deleteTeams) ? input.deleteTeams.filter((id) => typeof id === "string") : [];
  // First, so that a refused deletion has no side effects.
  const teamsToDelete = await leaveAllTeams(db, identity.uid, confirmed, now);

  // Keep old, still-valid ID tokens from recreating a device while account deletion is in progress.
  const pushDeletion = db.doc(`account_push_revocations/${identity.uid}`);
  await pushDeletion.set({ deleting: true });

  const memberships = await db.collection(`account_teams/${identity.uid}/memberships`).get();
  const devices = await db.collection(`account_push/${identity.uid}/devices`).get();
  const tokens = [...new Set(devices.docs.map((doc) => doc.get("token")).filter((token) => typeof token === "string" && token))];
  if (tokens.length) {
    for (const membership of memberships.docs) await unsubscribe(tokens, membership.id);
  }

  for (const teamId of teamsToDelete) await deleteTeamData(db, teamId, identity.uid);
  await deleteFeedbackBy(db, identity.uid);

  const [disputes, reservations] = await Promise.all([
    db.collection("team_disputes").where("accountId", "==", identity.uid).get(),
    db.collection("team_registration_owners").where("accountId", "==", identity.uid).get(),
  ]);
  const writer = db.bulkWriter();
  [...disputes.docs, ...reservations.docs].forEach((doc) => writer.delete(doc.ref));
  for (const path of [
    `favorite_match_subscriptions/${identity.uid}`, `team_invitation_attempts/${identity.uid}`,
    `team_registration_owners/${identity.uid}`,
  ]) {
    writer.delete(db.doc(path));
  }
  await writer.close();
  await db.recursiveDelete(db.doc(`account_teams/${identity.uid}`));
  await db.recursiveDelete(db.doc(`account_push/${identity.uid}`));
  await db.recursiveDelete(db.doc(`account_favorites/${identity.uid}`));
  await auth.deleteUser(identity.uid);
  await pushDeletion.update({ purgeAfter: new Date(now() + 24 * 60 * 60 * 1000) });
  return { ok: true };
}

module.exports = {
  TeamRegistryError, normalizeTeam, registerTeam, reportTeamDispute, verifyEaClub,
  createTeamInvitation, importTeamPlayers, revokeTeamInvitation, redeemTeamInvitation, previewTeamInvitation,
  teamRegistrationQuota, checkTeamAvailability,
  setTeamMemberRole, removeTeamMember, deleteTeam, deleteTeamData,
  previewAccountDeletion, deleteAccount,
};

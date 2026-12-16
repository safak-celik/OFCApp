const PERMANENT_TOKEN_ERRORS = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
]);

async function revokeDevice(db, uid, authTime, deviceId) {
  if (typeof uid !== "string" || !uid || uid.includes("/") ||
      !Number.isSafeInteger(authTime) || authTime <= 0 ||
      typeof deviceId !== "string" || !/^[A-Za-z0-9-]{8,64}$/.test(deviceId)) {
    throw new Error("invalid-argument");
  }
  const device = db.doc(`account_push/${uid}/devices/${deviceId}`);
  const revocation = db.doc(`account_push_revocations/${uid}/devices/${deviceId}`);
  await db.runTransaction(async (transaction) => {
    const previous = await transaction.get(revocation);
    const blockedAuthTime = Math.max(authTime, Number(previous.get("blockedAuthTime")) || 0);
    transaction.set(revocation, { blockedAuthTime });
    transaction.delete(device);
  });
}

async function removeInvalidDevice(db, ref, token) {
  await db.runTransaction(async (transaction) => {
    const current = await transaction.get(ref);
    if (current.exists && current.get("token") === token) transaction.delete(ref);
  });
}

async function sendTeamPush(db, messaging, teamId, message, logger) {
  const team = db.doc(`team_registry/${teamId}`);
  const members = await team.collection("members").where("status", "==", "active").get();
  let sent = 0;
  let failed = 0;
  const sentTokens = new Set();
  for (const member of members.docs) {
    const devices = await db.collection(`account_push/${member.id}/devices`).get();
    for (const device of devices.docs) {
      const [currentTeam, membership, current] = await Promise.all([team.get(), member.ref.get(), device.ref.get()]);
      const token = current.get("token");
      if (!currentTeam.exists || currentTeam.get("status") !== "active" ||
          !membership.exists || membership.get("status") !== "active" ||
          !current.exists || typeof token !== "string" || !token.trim() || sentTokens.has(token)) continue;
      try {
        await messaging.send({ ...message, token });
        sentTokens.add(token);
        sent++;
      } catch (error) {
        if (PERMANENT_TOKEN_ERRORS.has(error?.code)) {
          await removeInvalidDevice(db, device.ref, token);
        } else {
          failed++;
          logger.error("Team push delivery failed", { code: error?.code || "unknown" });
        }
      }
    }
  }
  if (failed) throw new Error(`${failed} team push delivery attempt(s) failed`);
  return sent;
}

module.exports = { revokeDevice, sendTeamPush };

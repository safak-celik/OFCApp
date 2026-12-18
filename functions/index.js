const { getApps, initializeApp } = require("firebase-admin/app");
const services = require("./admin-services");
const { onDocumentDeleted, onDocumentWritten } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { setGlobalOptions } = require("firebase-functions/v2/options");
const { logger } = require("firebase-functions");
const teamRegistry = require("./team-registry");
const pollResults = require("./poll-results");
const { revokeDevice, sendTeamPush } = require("./push-devices");
const { buildTeamEventNotification } = require("./team-event-notification");

if (!getApps().length) {
  initializeApp();
}

// Cost cap for every function (the test API below sets its own, lower one): a flood of calls cannot start more than this
// many instances of one function, so a bill cannot grow without limit. The team sizes of this app stay far below it.
setGlobalOptions({ maxInstances: 10 });

function normalizeTopic(clubId) {
  const normalizedClubId = String(clubId || "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9_-]/g, "_");

  return normalizedClubId ? `team_${normalizedClubId}` : "";
}

function getTrimmedString(data, key) {
  return String(data?.[key] || "").trim();
}

function normalizeVoterName(name) {
  return String(name || "").toLowerCase().replace(/\s+/g, "");
}

/**
 * Whether every participant who can vote has voted; keep in sync with VotingQuorumPolicy in the app. Only active
 * team members can vote, so players without an account never block a round. Without any known member, every
 * participant counts. Votes are stored under the voter's player name.
 */
async function haveAllVoted(db, clubId, participants, votesSnap) {
  const members = await db.collection(`team_registry/${clubId}/members`).where("status", "==", "active").get();
  const registered = new Set(members.docs.map((member) => normalizeVoterName(member.get("playerName"))).filter(Boolean));
  const expected = participants.map(normalizeVoterName).filter((name) => !registered.size || registered.has(name));
  if (!expected.length) return false;
  const voters = new Set(votesSnap.docs.map((vote) => normalizeVoterName(vote.id)));
  return expected.every((name) => voters.has(name));
}

function compareVotingNames(left, right) {
  return left < right ? -1 : left > right ? 1 : 0;
}

const TEAM_TIME_ZONE = "Europe/Berlin";

function dateLabelInBerlin(epochMillis) {
  const parts = new Intl.DateTimeFormat("de-DE", {
    timeZone: TEAM_TIME_ZONE,
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).formatToParts(new Date(epochMillis));

  const day = parts.find((part) => part.type === "day")?.value;
  const month = parts.find((part) => part.type === "month")?.value;
  const year = parts.find((part) => part.type === "year")?.value;
  if (!day || !month || !year) {
    return "";
  }
  return `${day}.${month}.${year}`;
}

function shouldSendTeamEventNotification(beforeData, afterData) {
  return !beforeData && Boolean(afterData);
}

function normalizeTeamEventType(typeValue) {
  const normalizedType = String(typeValue || "").trim().toUpperCase();
  switch (normalizedType) {
    case "STREAM":
      return "Stream";
    case "FRIENDLY_MATCH":
      return "Freundschaftsspiel";
    case "TRAINING":
      return "Training";
    case "LEAGUE_MATCH":
      return "Ligaspiel";
    case "PLAY_OFFS":
      return "Play-Off Spiel";
    case "TOURNAMENT":
      return "Turnier";
    default:
      return "Event";
  }
}

const TEAM_REGISTRY_ERROR_STATUS = {
  "invalid-argument": "invalid-argument",
  "unauthenticated": "unauthenticated",
  "registration-unavailable": "failed-precondition",
  "team-already-registered": "already-exists",
  "owner-already-registered": "already-exists",
  "ea-club-not-found": "not-found",
  "dispute-limit": "resource-exhausted",
  "team-not-found": "not-found",
  "not-host": "permission-denied",
  "player-already-claimed": "failed-precondition",
  "player-exists": "already-exists",
  "invitation-invalid": "not-found",
  "invitation-expired": "failed-precondition",
  "already-member": "already-exists",
  "too-many-attempts": "resource-exhausted",
  "member-not-found": "not-found",
  "last-host": "failed-precondition",
  "founder-protected": "permission-denied",
  "confirmation-mismatch": "invalid-argument",
  "recent-sign-in-required": "failed-precondition",
};

// The registry re-verifies the raw ID token with revocation checks instead of trusting request.auth alone.
function bearerToken(request) {
  const header = String(request.rawRequest?.headers?.authorization || "");
  const match = /^Bearer\s+(.+)$/i.exec(header);
  return match ? match[1].trim() : "";
}

// App Check: the apps send a token with every call. Enforcement stays off (requests without a valid token are
// only logged) until all app versions in the stores send tokens; then deploy with APP_CHECK_ENFORCED=true.
const CALLABLE_OPTIONS = { enforceAppCheck: process.env.APP_CHECK_ENFORCED === "true" };

function logMissingAppCheck(request, operation) {
  if (!request.app) logger.info("Callable without valid App Check token", { operation, appCheck: "missing_or_invalid" });
}

function toHttpsError(error, operation) {
  if (error instanceof teamRegistry.TeamRegistryError) {
    const status = TEAM_REGISTRY_ERROR_STATUS[error.code] || "internal";
    return new HttpsError(status, error.code, { reason: error.code });
  }
  logger.error(`${operation} failed`, { error: error?.message });
  return new HttpsError("internal", "internal");
}

exports.registerPersonalTeam = onCall(CALLABLE_OPTIONS, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated", { reason: "unauthenticated" });
  logMissingAppCheck(request, "Personal team registration");
  try {
    return await teamRegistry.registerTeam(services.firestore(), services.auth(), bearerToken(request), request.data, {
      verifyClub: (eaClubId, platform) => teamRegistry.verifyEaClub(eaClubId, platform),
    });
  } catch (error) {
    throw toHttpsError(error, "Personal team registration");
  }
});

function teamRegistryCallable(operation, handler) {
  return onCall(CALLABLE_OPTIONS, async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated", { reason: "unauthenticated" });
    logMissingAppCheck(request, operation);
    try {
      return await handler(services.firestore(), services.auth(), bearerToken(request), request.data);
    } catch (error) {
      throw toHttpsError(error, operation);
    }
  });
}

exports.createTeamInvitation = teamRegistryCallable("Create invitation", teamRegistry.createTeamInvitation);
exports.importTeamPlayers = teamRegistryCallable("Import players", teamRegistry.importTeamPlayers);
exports.revokeTeamInvitation = teamRegistryCallable("Revoke invitation", teamRegistry.revokeTeamInvitation);
exports.redeemTeamInvitation = teamRegistryCallable("Redeem invitation", teamRegistry.redeemTeamInvitation);
exports.getTeamRegistrationQuota = teamRegistryCallable("Team registration quota", (db, auth, token) =>
  teamRegistry.teamRegistrationQuota(db, auth, token));
exports.checkTeamAvailability = teamRegistryCallable("Check team availability", teamRegistry.checkTeamAvailability);
exports.setTeamMemberRole = teamRegistryCallable("Set member role", teamRegistry.setTeamMemberRole);
exports.removeTeamMember = teamRegistryCallable("Remove member", teamRegistry.removeTeamMember);
exports.deleteTeam = teamRegistryCallable("Delete team", teamRegistry.deleteTeam);
exports.previewAccountDeletion = teamRegistryCallable("Preview account deletion", teamRegistry.previewAccountDeletion);
exports.unregisterPushDevice = onCall(CALLABLE_OPTIONS, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated");
  logMissingAppCheck(request, "Unregister push device");
  try {
    const identity = await services.auth().verifyIdToken(bearerToken(request), true);
    if (identity.firebase?.sign_in_provider === "anonymous") throw new HttpsError("permission-denied", "Personal account required");
    await revokeDevice(services.firestore(), identity.uid, identity.auth_time, request.data?.deviceId);
    return { removed: true };
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    if (error?.message === "invalid-argument") throw new HttpsError("invalid-argument", "Invalid device ID");
    logger.error("Unregister push device failed", { code: error?.code || "unknown" });
    throw new HttpsError("internal", "Could not unregister push device");
  }
});
exports.deleteAccount = teamRegistryCallable("Delete account", (db, auth, token, data) =>
  teamRegistry.deleteAccount(db, auth, token, data, {
    unsubscribe: (tokens, teamId) => changeTopicSubscription(false, tokens, normalizeTopic(teamId), { operation: "delete-account" }),
  }));

exports.cleanupDeletedAccountPushRevocations = onSchedule("every 24 hours", async () => {
  const db = services.firestore();
  const expired = await db.collection("account_push_revocations").where("purgeAfter", "<=", new Date()).get();
  for (const document of expired.docs) await db.recursiveDelete(document.ref);
});

// Before the account exists there is no sign-in to check: the code is looked up on its own and the caller's
// address (hashed) is rate limited. Only the team name is returned.
exports.previewTeamInvitation = onCall(CALLABLE_OPTIONS, async (request) => {
  logMissingAppCheck(request, "Preview invitation");
  try {
    // Google's front end appends the address it saw. Everything before the last entry was sent by the caller.
    const forwarded = String(request.rawRequest?.headers?.["x-forwarded-for"] || "").split(",").pop().trim();
    return await teamRegistry.previewTeamInvitation(services.firestore(), request.data, {
      ip: forwarded || request.rawRequest?.ip || "",
    });
  } catch (error) {
    throw toHttpsError(error, "Preview invitation");
  }
});

exports.reportTeamDispute = onCall(CALLABLE_OPTIONS, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated", { reason: "unauthenticated" });
  logMissingAppCheck(request, "Team dispute");
  try {
    const result = await teamRegistry.reportTeamDispute(services.firestore(), services.auth(), bearerToken(request), request.data);
    logger.warn("Team dispute reported", { disputeId: result.disputeId });
    return result;
  } catch (error) {
    throw toHttpsError(error, "Team dispute");
  }
});

function buildTeamEventDateLabel(data) {
  const year = Number(data?.year);
  const month = Number(data?.month);
  const day = Number(data?.day);
  if (!Number.isFinite(year) || !Number.isFinite(month) || !Number.isFinite(day)) {
    return "";
  }
  if (month < 1 || month > 12 || day < 1 || day > 31 || year < 1970) {
    return "";
  }
  return `${String(day).padStart(2, "0")}.${String(month).padStart(2, "0")}.${String(year).padStart(4, "0")}`;
}

function buildTeamEventTimeLabel(data) {
  const hour = Number(data?.hour);
  const minute = Number(data?.minute);
  if (!Number.isFinite(hour) || !Number.isFinite(minute)) {
    return "bald";
  }
  const normalizedHour = Math.min(23, Math.max(0, Math.trunc(hour)));
  const normalizedMinute = Math.min(59, Math.max(0, Math.trunc(minute)));
  const timeLabel = `${String(normalizedHour).padStart(2, "0")}:${String(normalizedMinute).padStart(2, "0")} Uhr`;

  const dateLabel = buildTeamEventDateLabel(data);
  if (!dateLabel) {
    return `Heute um ${timeLabel}`;
  }

  const todayLabel = dateLabelInBerlin(Date.now());
  const tomorrowLabel = dateLabelInBerlin(Date.now() + 24 * 60 * 60 * 1000);
  if (dateLabel === todayLabel) {
    return `Heute um ${timeLabel}`;
  }
  if (dateLabel === tomorrowLabel) {
    return `Morgen um ${timeLabel}`;
  }
  return `Am ${dateLabel} um ${timeLabel}`;
}

async function changeTopicSubscription(subscribe, tokens, topic, context) {
  if (!tokens.length || !topic) return;
  const messaging = services.messaging();
  try {
    const response = subscribe
      ? await messaging.subscribeToTopic(tokens, topic)
      : await messaging.unsubscribeFromTopic(tokens, topic);
    if (response.failureCount > 0) {
      logger.warn("Topic subscription change partially failed", { ...context, topic, subscribe, failures: response.failureCount });
    }
  } catch (error) {
    logger.error("Topic subscription change failed", { ...context, topic, subscribe, errorMessage: error?.message || String(error) });
  }
}

exports.notifyTeamEventCreated = onDocumentWritten(
  "clubs/{clubId}/team_events/{eventId}",
  async (event) => {
    const beforeData = event.data.before.exists ? event.data.before.data() : null;
    const afterData = event.data.after.exists ? event.data.after.data() : null;
    if (!shouldSendTeamEventNotification(beforeData, afterData)) {
      return;
    }

    try {
      const team = await services.firestore().doc(`team_registry/${event.params.clubId}`).get();
      if (!team.exists || team.get("status") !== "active") return;
      const content = buildTeamEventNotification(
        team.get("displayName"),
        normalizeTeamEventType(afterData?.type),
        buildTeamEventTimeLabel(afterData),
        String(event.params.clubId || ""),
        String(event.params.eventId || ""),
        getTrimmedString(afterData, "type"),
      );
      await sendTeamPush(services.firestore(), services.messaging(), event.params.clubId, {
        ...content,
        android: {
          priority: "high",
          ttl: 300000,
          notification: {
            channelId: "availability_updates",
          },
        },
        apns: {
          payload: {
            aps: {
              sound: "default",
              badge: 1,
            },
          },
          headers: {
            "apns-priority": "10",
            "apns-push-type": "alert",
            "apns-expiration": String(Math.floor(Date.now() / 1000) + 300),
          },
        },
      }, logger);
    } catch (error) {
      logger.error("Failed to send team event push", {
        clubId: event.params.clubId,
        eventId: event.params.eventId,
        errorMessage: error?.message || String(error),
      });
      throw error;
    }

    logger.info("Team event push sent to active team devices", {
      clubId: event.params.clubId,
      eventId: event.params.eventId,
    });
  },
);

exports.autoEndPollWhenAllParticipantsVoted = onDocumentWritten(
  "clubs/{clubId}/poll_rounds/{pollId}/user_ratings/{voterId}",
  async (event) => {
    if (!event.data.after.exists) {
      return;
    }

    const clubId = String(event.params.clubId || "").trim();
    const pollId = String(event.params.pollId || "").trim();
    if (!clubId || !pollId) {
      return;
    }

    const db = services.firestore();
    const currentPollRef = db.doc(`clubs/${clubId}/sessions/current_poll`);
    const currentPollSnap = await currentPollRef.get();
    if (!currentPollSnap.exists) {
      return;
    }

    const currentPoll = currentPollSnap.data() || {};
    const isActive = currentPoll.isActive === true;
    const currentPollId = getTrimmedString(currentPoll, "pollId");
    if (!isActive || currentPollId !== pollId) {
      return;
    }

    const selectedParticipants = Array.isArray(currentPoll.selectedParticipants)
      ? [...new Set(currentPoll.selectedParticipants
        .map((name) => String(name || "").trim())
        .filter((name) => name.length > 0))]
      : [];
    const expectedVotes = selectedParticipants.length;
    if (expectedVotes === 0) {
      return;
    }

    const votesSnap = await db.collection(`clubs/${clubId}/poll_rounds/${pollId}/user_ratings`).get();
    const voteCount = votesSnap.size;
    if (!await haveAllVoted(db, clubId, selectedParticipants, votesSnap)) {
      return;
    }

    const ended = await db.runTransaction(async (transaction) => {
      const latest = await transaction.get(currentPollRef);
      if (!latest.exists || latest.data().isActive !== true ||
          getTrimmedString(latest.data(), "pollId") !== pollId) {
        return false;
      }
      transaction.update(currentPollRef, { isActive: false, endTime: 0 });
      return true;
    });

    if (ended) {
      logger.info("Auto-ended poll after all participants voted", {
        clubId,
        pollId,
        expectedVotes,
        voteCount,
      });
    }
  },
);

exports.autoEndPotdWhenAllParticipantsVoted = onDocumentWritten(
  "clubs/{clubId}/potd_rounds/{potdId}/user_votes/{voterId}",
  async (event) => {
    if (!event.data.after.exists) return;

    const { clubId, potdId } = event.params;
    const db = services.firestore();
    const sessionRef = db.doc(`clubs/${clubId}/sessions/current_potd`);
    const sessionSnap = await sessionRef.get();
    if (!sessionSnap.exists || sessionSnap.data().isActive !== true ||
        getTrimmedString(sessionSnap.data(), "potdId") !== potdId) {
      return;
    }

    const selectedParticipants = sessionSnap.data().selectedParticipants;
    const participants = [...new Set((Array.isArray(selectedParticipants) ? selectedParticipants : [])
      .map((name) => String(name || "").trim()).filter(Boolean))];
    if (participants.length === 0) return;

    const votesSnap = await db.collection(
      `clubs/${clubId}/potd_rounds/${potdId}/user_votes`
    ).get();
    if (!await haveAllVoted(db, clubId, participants, votesSnap)) return;

    const ended = await db.runTransaction(async (transaction) => {
      const latest = await transaction.get(sessionRef);
      if (!latest.exists || latest.data().isActive !== true ||
          getTrimmedString(latest.data(), "potdId") !== potdId) {
        return false;
      }
      transaction.update(sessionRef, { isActive: false, endTime: 0 });
      return true;
    });

    if (ended) logger.info("Auto-ended POTD after all participants voted", { clubId, potdId });
  },
);

exports.publishPollResultsWhenRoundEnds = onDocumentWritten(
  "clubs/{clubId}/sessions/current_poll",
  async (event) => {
    const before = event.data.before.exists ? event.data.before.data() : null;
    const after = event.data.after.exists ? event.data.after.data() : null;
    const pollId = pollResults.endedRoundId(before, after);
    if (!pollId) return;
    if (await pollResults.publishRound(services.firestore(), event.params.clubId, pollId)) {
      logger.info("Published poll results", { clubId: event.params.clubId, pollId });
    }
  },
);

exports.cleanUpDeletedPollRound = onDocumentDeleted(
  "clubs/{clubId}/poll_rounds/{pollId}",
  async (event) => {
    await pollResults.removeRound(services.firestore(), event.params.clubId, event.params.pollId);
  },
);

exports.endExpiredVotingSessions = onSchedule("every 1 minutes", async () => {
  const db = services.firestore();
  const now = Date.now();
  const expiring = await db.collectionGroup("sessions")
    .where("sessionType", "in", ["poll", "potd"])
    .where("isActive", "==", true)
    .where("endTime", ">", 0)
    .where("endTime", "<=", now)
    .limit(100)
    .get();

  await Promise.all(expiring.docs.map(async (document) => {
    if (document.id !== "current_poll" && document.id !== "current_potd") return;
    const idField = document.id === "current_poll" ? "pollId" : "potdId";
    const roundId = getTrimmedString(document.data(), idField);
    if (!roundId) return;

    const ended = await db.runTransaction(async (transaction) => {
      const latest = await transaction.get(document.ref);
      const data = latest.data();
      if (!latest.exists || data.isActive !== true ||
          getTrimmedString(data, idField) !== roundId ||
          typeof data.endTime !== "number" || data.endTime <= 0 ||
          data.endTime > Date.now()) {
        return false;
      }
      transaction.update(document.ref, { isActive: false, endTime: 0 });
      return true;
    });
    if (ended) logger.info("Ended expired voting session", { path: document.ref.path, roundId });
  }));
});

exports.finalizePotdWinnerWhenSessionEnds = onDocumentWritten(
  "clubs/{clubId}/sessions/current_potd",
  async (event) => {
    if (!event.data.before.exists || !event.data.after.exists) return;
    const before = event.data.before.data();
    const after = event.data.after.data();
    const potdId = getTrimmedString(after, "potdId");
    if (before.isActive !== true || after.isActive !== false ||
        !potdId || getTrimmedString(before, "potdId") !== potdId) {
      return;
    }

    const { clubId } = event.params;
    const db = services.firestore();
    const winnerRef = db.doc(`clubs/${clubId}/potd_winners/${potdId}`);
    const savedWinner = await winnerRef.get();
    let winner = savedWinner.exists ? savedWinner.data() : null;
    if (!winner) {
      const votes = await db.collection(
        `clubs/${clubId}/potd_rounds/${potdId}/user_votes`
      ).get();
      const candidates = new Map();
      for (const vote of votes.docs) {
        const playerName = getTrimmedString(vote.data(), "selectedPlayer");
        if (!playerName) continue;
        const createdAt = Number(vote.data().createdAt) || 0;
        const current = candidates.get(playerName) || {
          playerName, voteCount: 0, earliestVoteAt: Infinity, tieBreakId: vote.id,
        };
        current.voteCount++;
        current.earliestVoteAt = Math.min(current.earliestVoteAt, createdAt);
        if (vote.id < current.tieBreakId) current.tieBreakId = vote.id;
        candidates.set(playerName, current);
      }
      const best = [...candidates.values()].sort((a, b) =>
        b.voteCount - a.voteCount ||
        a.earliestVoteAt - b.earliestVoteAt ||
        compareVotingNames(a.tieBreakId, b.tieBreakId) ||
        compareVotingNames(a.playerName, b.playerName))[0];
      if (!best) return;
      const awardedAt = Date.now();
      const counted = {
        playerName: best.playerName,
        potdId,
        voteCount: best.voteCount,
        awardedAt,
        awardedAtFormatted: new Date(awardedAt).toISOString(),
      };
      winner = await db.runTransaction(async (transaction) => {
        const existing = await transaction.get(winnerRef);
        if (existing.exists) return existing.data();
        transaction.create(winnerRef, counted);
        return counted;
      });
    }

    const sessionRef = db.doc(`clubs/${clubId}/sessions/current_potd`);
    const currentWinnerRef = db.doc(`clubs/${clubId}/potd_state/current_winner`);
    await db.runTransaction(async (transaction) => {
      const current = await transaction.get(sessionRef);
      if (current.exists && current.data().isActive === false &&
          getTrimmedString(current.data(), "potdId") === potdId) {
        transaction.set(currentWinnerRef, winner);
      }
    });
  },
);

// Sample data in EA's format: for the whole test project, and in production only for the app store review team.
if (["ofcapp", "ofcapp-debug"].includes(process.env.GCLOUD_PROJECT)) {
  const { onRequest } = require("firebase-functions/v2/https");
  const fakeEa = require("./test-env/fake-ea");
  const isTestProject = process.env.GCLOUD_PROJECT === "ofcapp-debug";
  exports.fakeEa = onRequest({ invoker: "public", maxInstances: 5 }, async (request, response) => {
    const { status, body } = isTestProject
      ? fakeEa.respond(request.path, request.query, (await services.firestore().doc("test_env/ea").get()).data() || {})
      : fakeEa.respondInProduction(request.path, request.query);
    response.status(status).json(body);
  });
}

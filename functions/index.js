const admin = require("firebase-admin");
const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onCall, onRequest, HttpsError } = require("firebase-functions/v2/https");
const { logger } = require("firebase-functions");
const nodemailer = require("nodemailer");
const teamRegistry = require("./team-registry");

if (!admin.apps.length) {
  admin.initializeApp();
}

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

function compareVotingNames(left, right) {
  return left < right ? -1 : left > right ? 1 : 0;
}

function shouldSendAvailabilityNotification(beforeData, afterData) {
  if (!afterData || afterData.isActive !== true) {
    return false;
  }

  if (!beforeData) {
    return true;
  }

  const beforeRoundId = getTrimmedString(beforeData, "roundId");
  const afterRoundId = getTrimmedString(afterData, "roundId");

  if (beforeData.isActive !== true && afterData.isActive === true) {
    return true;
  }

  return afterRoundId.length > 0 && afterRoundId !== beforeRoundId;
}

const AVAILABILITY_TIME_ZONE = "Europe/Berlin";
const PASSWORD_MODULO = 1000000;
const CLUBS_PARAM_KEY = "clubs_catalog_json";
const HOSTS_PARAM_KEY = "club_hosts_json";

function dateLabelInBerlin(epochMillis) {
  const parts = new Intl.DateTimeFormat("de-DE", {
    timeZone: AVAILABILITY_TIME_ZONE,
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

function dateContextPrefix(dateLabel) {
  if (!dateLabel) {
    return "";
  }

  const todayLabel = dateLabelInBerlin(Date.now());
  const tomorrowLabel = dateLabelInBerlin(Date.now() + 24 * 60 * 60 * 1000);

  if (dateLabel === todayLabel) {
    return "Heute um";
  }
  if (dateLabel === tomorrowLabel) {
    return "Morgen um";
  }
  return `${dateLabel} um`;
}

function normalizeExistingScheduledTimeLabel(rawLabel) {
  const label = String(rawLabel || "").trim();
  if (!label) {
    return "";
  }

  const dateTimeMatch = label.match(/^(\d{2}\.\d{2}\.\d{4})\s+(\d{2}:\d{2})(?:\s*Uhr)?$/i);
  if (dateTimeMatch) {
    const [, dateLabel, timeLabel] = dateTimeMatch;
    const prefix = dateContextPrefix(dateLabel);
    return prefix ? `${prefix} ${timeLabel} Uhr` : `${dateLabel} ${timeLabel} Uhr`;
  }

  const todayMatch = label.match(/^Heute(?:\s+um)?\s+(\d{2}:\d{2})(?:\s*Uhr)?$/i);
  if (todayMatch) {
    return `Heute um ${todayMatch[1]} Uhr`;
  }

  const tomorrowMatch = label.match(/^Morgen(?:\s+um)?\s+(\d{2}:\d{2})(?:\s*Uhr)?$/i);
  if (tomorrowMatch) {
    return `Morgen um ${tomorrowMatch[1]} Uhr`;
  }

  return label;
}

function buildAvailabilityLabel(data) {
  const scheduledTimeLabel = getTrimmedString(data, "scheduledTimeLabel");
  const normalizedScheduledTimeLabel = normalizeExistingScheduledTimeLabel(scheduledTimeLabel);
  if (normalizedScheduledTimeLabel) {
    return normalizedScheduledTimeLabel;
  }

  const scheduledDateMillis = Number(data?.scheduledDateMillis);
  const hour = Number(data?.scheduledHour);
  const minute = Number(data?.scheduledMinute);
  if (Number.isFinite(scheduledDateMillis) && Number.isFinite(hour) && Number.isFinite(minute)) {
    const dateLabel = dateLabelInBerlin(scheduledDateMillis);
    const prefix = dateContextPrefix(dateLabel);
    const timeLabel = `${String(hour).padStart(2, "0")}:${String(minute).padStart(2, "0")}`;
    if (prefix) {
      return `${prefix} ${timeLabel} Uhr`;
    }
    return `${dateLabel} ${timeLabel} Uhr`;
  }

  if (Number.isFinite(hour) && Number.isFinite(minute)) {
    return `Heute um ${String(hour).padStart(2, "0")}:${String(minute).padStart(2, "0")} Uhr`;
  }

  return "bald";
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

function normalizePlayerName(name) {
  return String(name || "").trim().toLowerCase().replace(/\s+/g, "");
}

function generatePasswordFor(playerName) {
  const normalizedName = normalizePlayerName(playerName);
  let raw = 7;
  for (const char of normalizedName) {
    raw = ((raw * 31) + char.codePointAt(0)) & 0x7fffffff;
  }
  return String(raw % PASSWORD_MODULO).padStart(6, "0");
}

function parseJsonValue(rawValue, fallback) {
  if (!rawValue || typeof rawValue !== "string") {
    return fallback;
  }

  try {
    return JSON.parse(rawValue);
  } catch (error) {
    logger.warn("Remote Config JSON could not be parsed", { error: error.message });
    return fallback;
  }
}

function getRemoteConfigParameterValue(parameter) {
  const defaultValue = parameter?.defaultValue?.value;
  return typeof defaultValue === "string" ? defaultValue : "";
}

function normalizeStringArray(value) {
  if (!Array.isArray(value)) {
    return [];
  }

  return [...new Set(value.map((item) => String(item || "").trim()).filter(Boolean))];
}

function validateRegistrationPayload(payload) {
  const club = payload?.club || {};
  const normalizedClub = {
    key: String(club.key || "").trim(),
    eaClubId: String(club.eaClubId || "").trim(),
    platform: String(club.platform || "").trim(),
    displayName: String(club.displayName || "").trim(),
  };
  const players = normalizeStringArray(payload?.players);
  const hostPlayers = normalizeStringArray(payload?.hostPlayers);
  const email = String(payload?.email || "").trim();

  if (!normalizedClub.key || !normalizedClub.eaClubId || !normalizedClub.platform || !normalizedClub.displayName) {
    throw new Error("Mannschaftsdaten sind unvollstaendig.");
  }
  if (players.length === 0) {
    throw new Error("Spielerliste darf nicht leer sein.");
  }
  if (hostPlayers.length === 0) {
    throw new Error("Mindestens ein Host-Nutzer muss gewaehlt werden.");
  }
  if (!hostPlayers.every((host) => players.includes(host))) {
    throw new Error("Host-Nutzer muessen Teil der Spielerliste sein.");
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new Error("Bitte eine gueltige E-Mail-Adresse angeben.");
  }

  return { club: normalizedClub, players, hostPlayers, email };
}

async function updateRegistrationRemoteConfig({ club, hostPlayers }) {
  const remoteConfig = admin.remoteConfig();
  const template = await remoteConfig.getTemplate();
  const parameters = template.parameters || {};

  const clubsConfig = parseJsonValue(getRemoteConfigParameterValue(parameters[CLUBS_PARAM_KEY]), { clubs: [] });
  const hostsConfig = parseJsonValue(getRemoteConfigParameterValue(parameters[HOSTS_PARAM_KEY]), { hosts: {} });

  const clubs = Array.isArray(clubsConfig.clubs) ? clubsConfig.clubs : [];
  const clubsByKey = new Map();
  for (const existingClub of clubs) {
    const key = String(existingClub?.key || "").trim();
    if (!key) {
      continue;
    }
    clubsByKey.set(key, {
      key,
      eaClubId: String(existingClub?.eaClubId || "").trim(),
      platform: String(existingClub?.platform || "").trim(),
      displayName: String(existingClub?.displayName || "").trim(),
    });
  }
  clubsByKey.set(club.key, club);

  const hosts = hostsConfig.hosts && typeof hostsConfig.hosts === "object" ? hostsConfig.hosts : {};
  hosts[club.key] = hostPlayers;

  template.parameters = {
    ...parameters,
    [CLUBS_PARAM_KEY]: {
      ...parameters[CLUBS_PARAM_KEY],
      defaultValue: {
        value: JSON.stringify({
          clubs: [...clubsByKey.values()].sort((a, b) => a.displayName.localeCompare(b.displayName, "de")),
        }),
      },
    },
    [HOSTS_PARAM_KEY]: {
      ...parameters[HOSTS_PARAM_KEY],
      defaultValue: {
        value: JSON.stringify({ hosts }),
      },
    },
  };

  await remoteConfig.publishTemplate(template);
}

function createMailTransporter() {
  const host = process.env.SMTP_HOST;
  const port = Number(process.env.SMTP_PORT || "587");
  const user = process.env.SMTP_USER;
  const pass = process.env.SMTP_PASS;

  if (!host || !user || !pass) {
    throw new Error("SMTP ist nicht konfiguriert. Bitte SMTP_HOST, SMTP_PORT, SMTP_USER und SMTP_PASS setzen.");
  }

  return nodemailer.createTransport({
    host,
    port,
    secure: port === 465,
    auth: { user, pass },
  });
}

async function sendHostPasswordsEmail({ club, hostPlayers, email }, transporter) {
  const from = process.env.SMTP_FROM || process.env.SMTP_USER;
  const passwordLines = hostPlayers
    .map((playerName) => `- ${playerName}: ${generatePasswordFor(playerName)}`)
    .join("\n");
  const text = [
    `Dein Team "${club.displayName}" wurde registriert.`,
    "",
    "Host-Kennwoerter:",
    passwordLines,
    "",
    "Die Kennwoerter wurden automatisch generiert.",
  ].join("\n");

  await transporter.sendMail({
    from,
    to: email,
    subject: `Host-Kennwoerter fuer ${club.displayName}`,
    text,
  });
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
  "confirmation-mismatch": "invalid-argument",
};

// The registry re-verifies the raw ID token with revocation checks instead of trusting request.auth alone.
function bearerToken(request) {
  const header = String(request.rawRequest?.headers?.authorization || "");
  const match = /^Bearer\s+(.+)$/i.exec(header);
  return match ? match[1].trim() : "";
}

function toHttpsError(error, operation) {
  if (error instanceof teamRegistry.TeamRegistryError) {
    const status = TEAM_REGISTRY_ERROR_STATUS[error.code] || "internal";
    return new HttpsError(status, error.code, { reason: error.code });
  }
  logger.error(`${operation} failed`, { error: error?.message });
  return new HttpsError("internal", "internal");
}

exports.registerPersonalTeam = onCall(async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated", { reason: "unauthenticated" });
  try {
    return await teamRegistry.registerTeam(admin.firestore(), admin.auth(), bearerToken(request), request.data, {
      verifyClub: (eaClubId, platform) => teamRegistry.verifyEaClub(eaClubId, platform),
    });
  } catch (error) {
    throw toHttpsError(error, "Personal team registration");
  }
});

function teamRegistryCallable(operation, handler) {
  return onCall(async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated", { reason: "unauthenticated" });
    try {
      return await handler(admin.firestore(), admin.auth(), bearerToken(request), request.data);
    } catch (error) {
      throw toHttpsError(error, operation);
    }
  });
}

exports.createTeamInvitation = teamRegistryCallable("Create invitation", teamRegistry.createTeamInvitation);
exports.revokeTeamInvitation = teamRegistryCallable("Revoke invitation", teamRegistry.revokeTeamInvitation);
exports.redeemTeamInvitation = teamRegistryCallable("Redeem invitation", teamRegistry.redeemTeamInvitation);
exports.setTeamMemberRole = teamRegistryCallable("Set member role", teamRegistry.setTeamMemberRole);
exports.removeTeamMember = teamRegistryCallable("Remove member", teamRegistry.removeTeamMember);
exports.deleteTeam = teamRegistryCallable("Delete team", teamRegistry.deleteTeam);

exports.reportTeamDispute = onCall(async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "unauthenticated", { reason: "unauthenticated" });
  try {
    const result = await teamRegistry.reportTeamDispute(admin.firestore(), admin.auth(), bearerToken(request), request.data);
    logger.warn("Team dispute reported", { disputeId: result.disputeId });
    return result;
  } catch (error) {
    throw toHttpsError(error, "Team dispute");
  }
});

exports.registerTeam = onRequest(async (request, response) => {
  response.set("Access-Control-Allow-Origin", "*");
  response.set("Access-Control-Allow-Headers", "Content-Type");
  response.set("Access-Control-Allow-Methods", "POST, OPTIONS");

  if (request.method === "OPTIONS") {
    response.status(204).send("");
    return;
  }

  if (request.method !== "POST") {
    response.status(405).json({ success: false, message: "Method not allowed." });
    return;
  }

  try {
    const payload = typeof request.body === "string" ? JSON.parse(request.body) : request.body;
    const registration = validateRegistrationPayload(payload);
    const mailTransporter = createMailTransporter();

    await updateRegistrationRemoteConfig(registration);
    await sendHostPasswordsEmail(registration, mailTransporter);

    response.json({ success: true, emailSent: true });
  } catch (error) {
    logger.error("Team registration failed", { error: error.message });
    response.status(400).json({
      success: false,
      emailSent: false,
      message: error.message || "Team-Registrierung fehlgeschlagen.",
    });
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

exports.syncTeamTopicSubscription = onDocumentWritten(
  "app_sessions/{uid}",
  async (event) => {
    const beforeData = event.data.before.exists ? event.data.before.data() : null;
    const afterData = event.data.after.exists ? event.data.after.data() : null;

    const beforeToken = getTrimmedString(beforeData, "fcmToken");
    const afterToken = getTrimmedString(afterData, "fcmToken");
    const beforeTopic = normalizeTopic(getTrimmedString(beforeData, "clubId"));
    const afterTopic = normalizeTopic(getTrimmedString(afterData, "clubId"));

    const messaging = admin.messaging();
    const platform = getTrimmedString(afterData, "platform") || getTrimmedString(beforeData, "platform") || "unknown";

    logger.info("Evaluating team topic sync", {
      uid: event.params.uid,
      platform,
      hasBeforeToken: Boolean(beforeToken),
      hasAfterToken: Boolean(afterToken),
      beforeTopic,
      afterTopic,
    });

    const shouldUnsubscribe = beforeToken && beforeTopic && (!afterData || beforeToken !== afterToken || beforeTopic !== afterTopic);
    if (shouldUnsubscribe) {
      try {
        await messaging.unsubscribeFromTopic([beforeToken], beforeTopic);
        logger.info("Unsubscribed token from team topic", { uid: event.params.uid, beforeTopic, platform });
      } catch (error) {
        logger.error("Failed to unsubscribe token from team topic", {
          uid: event.params.uid,
          beforeTopic,
          platform,
          errorMessage: error?.message || String(error),
        });
      }
    }

    const shouldSubscribe = afterToken && afterTopic && (beforeToken !== afterToken || beforeTopic !== afterTopic);
    if (shouldSubscribe) {
      try {
        await messaging.subscribeToTopic([afterToken], afterTopic);
        logger.info("Subscribed token to team topic", { uid: event.params.uid, afterTopic, platform });
      } catch (error) {
        logger.error("Failed to subscribe token to team topic", {
          uid: event.params.uid,
          afterTopic,
          platform,
          errorMessage: error?.message || String(error),
        });
      }
    }

    if (!afterToken) {
      logger.warn("No FCM token present in app session after write", {
        uid: event.params.uid,
        platform,
        afterTopic,
      });
    }
  },
);

exports.notifyAvailabilityStarted = onDocumentWritten(
  "clubs/{clubId}/sessions/current_availability",
  async (event) => {
    const beforeData = event.data.before.exists ? event.data.before.data() : null;
    const afterData = event.data.after.exists ? event.data.after.data() : null;

    if (!shouldSendAvailabilityNotification(beforeData, afterData)) {
      return;
    }

    const topic = normalizeTopic(event.params.clubId);
    if (!topic) {
      logger.warn("Skipping availability push because topic could not be resolved", { clubId: event.params.clubId });
      return;
    }

    const scheduledTimeLabel = buildAvailabilityLabel(afterData);
    const roundId = getTrimmedString(afterData, "roundId");
    const title = getTrimmedString(afterData, "notificationTitle") || "Zocken?";
    const body = getTrimmedString(afterData, "notificationBody") || `Treffpunkt: ${scheduledTimeLabel}?`;

    try {
      await admin.messaging().send({
        topic,
        notification: {
          title,
          body,
        },
        data: {
          type: "availability_started",
          clubId: String(event.params.clubId || ""),
          roundId,
          scheduledTimeLabel,
          title,
          body,
        },
        android: {
          priority: "high",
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
          },
        },
      });
    } catch (error) {
      logger.error("Failed to send availability push", {
        clubId: event.params.clubId,
        topic,
        roundId,
        errorMessage: error?.message || String(error),
      });
      throw error;
    }

    logger.info("Availability push sent to team topic", {
      clubId: event.params.clubId,
      topic,
      roundId,
    });
  },
);

exports.notifyTeamEventCreated = onDocumentWritten(
  "clubs/{clubId}/team_events/{eventId}",
  async (event) => {
    const beforeData = event.data.before.exists ? event.data.before.data() : null;
    const afterData = event.data.after.exists ? event.data.after.data() : null;
    if (!shouldSendTeamEventNotification(beforeData, afterData)) {
      return;
    }

    const topic = normalizeTopic(event.params.clubId);
    if (!topic) {
      logger.warn("Skipping team event push because topic could not be resolved", {
        clubId: event.params.clubId,
        eventId: event.params.eventId,
      });
      return;
    }

    const eventTypeLabel = normalizeTeamEventType(afterData?.type);
    const title = `Es steht ein ${eventTypeLabel} an`;
    const body = buildTeamEventTimeLabel(afterData);

    try {
      await admin.messaging().send({
        topic,
        notification: {
          title,
          body,
        },
        data: {
          type: "team_event_created",
          clubId: String(event.params.clubId || ""),
          eventId: String(event.params.eventId || ""),
          eventType: getTrimmedString(afterData, "type"),
          title,
          body,
        },
        android: {
          priority: "high",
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
          },
        },
      });
    } catch (error) {
      logger.error("Failed to send team event push", {
        clubId: event.params.clubId,
        eventId: event.params.eventId,
        topic,
        errorMessage: error?.message || String(error),
      });
      throw error;
    }

    logger.info("Team event push sent to team topic", {
      clubId: event.params.clubId,
      eventId: event.params.eventId,
      topic,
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

    const db = admin.firestore();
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
    if (voteCount < expectedVotes) {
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
    const db = admin.firestore();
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
    if (votesSnap.size < participants.length) return;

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

exports.endExpiredVotingSessions = onSchedule("every 1 minutes", async () => {
  const db = admin.firestore();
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
    const db = admin.firestore();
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
      winner = {
        playerName: best.playerName,
        potdId,
        voteCount: best.voteCount,
        awardedAt,
        awardedAtFormatted: new Date(awardedAt).toISOString(),
      };
      await winnerRef.set(winner);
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

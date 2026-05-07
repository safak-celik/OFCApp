const admin = require("firebase-admin");
const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const { logger } = require("firebase-functions");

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

function buildAvailabilityLabel(data) {
  const scheduledTimeLabel = getTrimmedString(data, "scheduledTimeLabel");
  if (scheduledTimeLabel) {
    return scheduledTimeLabel;
  }

  const hour = Number(data?.scheduledHour);
  const minute = Number(data?.scheduledMinute);
  if (Number.isFinite(hour) && Number.isFinite(minute)) {
    return `${String(hour).padStart(2, "0")}:${String(minute).padStart(2, "0")} Uhr`;
  }

  return "bald";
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


    //     const title = "Neue Verfuegbarkeits-Umfrage";
    //     const body = `Treffpunkt: ${scheduledTimeLabel}`;
    // Change Push Notification here
    const title = "Salih";
    const body = `Senin Amk`;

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


const { createHash, randomUUID } = require("node:crypto");

const POLL_INTERVAL_MS = 10 * 60 * 1000;
const MAX_SUBSCRIPTIONS = 2;
const MAX_RESULT_AGE_MS = 24 * 60 * 60 * 1000;
const DELIVERY_LEASE_MS = 60 * 1000;
const MATCH_TYPES = ["leagueMatch", "playoffMatch", "friendlyMatch"];
const SUBSCRIPTIONS = "favorite_match_subscriptions";
const TRACKING = "favorite_match_tracking";
const DELIVERIES = "favorite_match_deliveries";
const CONTROL = "favorite_match_control/collector";

function digest(value) {
  return createHash("sha256").update(value).digest("hex");
}

function clubKey(platform, clubId) {
  return `ea_${platform}_${clubId}`;
}

function validateSubscriptions(entries) {
  if (!Array.isArray(entries) || entries.length > MAX_SUBSCRIPTIONS) {
    throw new Error("Invalid favorite subscriptions");
  }
  const seen = new Set();
  return entries.map((entry) => {
    if (!entry || !/^\d{1,20}$/.test(entry.clubId) ||
        !["common-gen5", "common-gen4", "nx"].includes(entry.platform) ||
        typeof entry.displayName !== "string" || !entry.displayName.trim() || entry.displayName.length > 120 ||
        typeof entry.activationId !== "string" || !/^[a-zA-Z0-9-]{1,64}$/.test(entry.activationId)) {
      throw new Error("Invalid favorite subscription entry");
    }
    const key = clubKey(entry.platform, entry.clubId);
    if (seen.has(key)) throw new Error("Duplicate favorite subscription");
    seen.add(key);
    return { ...entry, key };
  });
}

function parseMatches(payload, watchedClubId, platform, matchType) {
  if (!Array.isArray(payload)) throw new Error("EA match history is not an array");
  const seen = new Set();
  return payload.map((entry) => {
    const matchId = String(entry?.matchId || "");
    const timestamp = Number(entry?.timestamp);
    const teams = Object.entries(entry?.clubs || {}).map(([id, team]) => ({
      clubId: id,
      name: String(team?.details?.name || team?.name || "").trim(),
      goals: /^\d+$/.test(String(team?.goals)) ? Number(team.goals) : NaN,
    }));
    if (!/^[a-zA-Z0-9_-]{1,120}$/.test(matchId) ||
        !Number.isSafeInteger(timestamp) || timestamp <= 0 || timestamp > 253402300799 ||
        teams.length !== 2 || !teams.some((team) => team.clubId === watchedClubId) ||
        teams.some((team) => !/^\d{1,20}$/.test(team.clubId) || !team.name || team.name.length > 120 ||
          !Number.isSafeInteger(team.goals) || team.goals < 0 || team.goals > 1000)) {
      throw new Error("EA returned an incomplete or invalid match; checkpoint retained");
    }
    return { matchId, platform, matchType, playedAtMs: timestamp * 1000, teams };
  }).filter((match) => {
    if (seen.has(match.matchId)) return false;
    seen.add(match.matchId);
    return true;
  }).sort((left, right) => left.playedAtMs - right.playedAtMs || left.matchId.localeCompare(right.matchId));
}

function generation(watcher) {
  return `${watcher.activationId}:${watcher.loginEpoch}`;
}

function planPoll(previous, matches, watchers, now) {
  const seen = new Set(previous?.seenMatchIds || []);
  const recipients = previous?.subscriberGenerations || {};
  const deliveries = [];
  for (const match of matches) {
    if (seen.has(match.matchId) || match.playedAtMs < now - MAX_RESULT_AGE_MS ||
        match.playedAtMs > now + 5 * 60 * 1000) continue;
    for (const watcher of watchers) {
      if (recipients[watcher.uid] !== generation(watcher)) continue;
      deliveries.push({
        id: digest(`${watcher.uid}:${match.platform}:${match.matchId}`),
        uid: watcher.uid,
        match,
        subscription: {
          key: watcher.key,
          activationId: watcher.activationId,
          loginEpoch: watcher.loginEpoch,
        },
        createdAt: now,
        expiresAt: Math.min(now + MAX_RESULT_AGE_MS, match.playedAtMs + MAX_RESULT_AGE_MS),
      });
    }
  }
  return {
    checkpoint: {
      seenMatchIds: [...new Set([...seen, ...matches.map((match) => match.matchId)])].slice(-1000),
      subscriberGenerations: Object.fromEntries(watchers.map((watcher) => [watcher.uid, generation(watcher)])),
      lastSuccessfulPollAt: now,
    },
    deliveries,
  };
}

// Personal accounts receive favorite pushes on every registered device (account_push/{uid}/devices).
// Signing out removes the device, so an account without devices cancels its pending deliveries.
const ACCOUNT_LOGIN_EPOCH = "account";
const PERMANENT_TOKEN_ERRORS = ["messaging/registration-token-not-registered", "messaging/invalid-registration-token"];

function deviceTokens(devices) {
  return [...new Set(devices.docs.map((doc) => doc.get("token")).filter((token) => typeof token === "string" && token.trim())
    .map((token) => token.trim()))];
}

function eligibleSubscription(delivery, subscriptions, account) {
  if (!account) return null;
  return delivery.subscriptions.find((candidate) =>
    candidate.loginEpoch === String(account.loginEpoch) &&
    subscriptions.some((entry) => entry.key === candidate.key && entry.activationId === candidate.activationId));
}

function buildMessage(delivery, subscription, token) {
  if (delivery.divisionChange) {
    const change = delivery.divisionChange;
    const body = change.currentDivision === 1
      ? `${change.displayName} hat Elite erreicht. Herzlichen Glückwunsch`
      : `${change.displayName} ist in die Division ${change.currentDivision - 1} ${change.currentDivision < change.previousDivision ? "aufgestiegen" : "abgestiegen"}`;
    return buildAlert(delivery, token, {
      type: "favorite_division_changed",
      clubId: change.clubId,
      platform: change.platform,
      displayName: change.displayName,
      previousDivision: String(change.previousDivision),
      currentDivision: String(change.currentDivision),
      title: `${change.displayName} – Liga-Update`,
      body,
      notificationId: delivery.id,
    });
  }
  const ourTeam = delivery.match.teams.find((team) =>
    clubKey(delivery.match.platform, team.clubId) === subscription.key);
  const opponent = delivery.match.teams.find((team) => team !== ourTeam);
  if (!ourTeam || !opponent) throw new Error("Delivery does not contain the subscribed team");
  const title = `${ourTeam.name} – Spiel beendet`;
  const body = `${ourTeam.name} ${ourTeam.goals}:${opponent.goals} ${opponent.name}`;
  return buildAlert(delivery, token, {
    type: "favorite_match_finished",
    clubId: ourTeam.clubId,
    platform: delivery.match.platform,
    displayName: ourTeam.name,
    matchId: delivery.match.matchId,
    matchType: delivery.match.matchType,
    opponentClubId: opponent.clubId,
    opponentName: opponent.name,
    score: `${ourTeam.goals}:${opponent.goals}`,
    title,
    body,
    notificationId: delivery.id,
  });
}

function buildAlert(delivery, token, data) {
  const expiresAt = Math.min(delivery.expiresAt, Date.now() + 5 * 60 * 1000);
  return {
    token,
    notification: { title: data.title, body: data.body },
    data,
    android: {
      priority: "high",
      ttl: Math.max(0, expiresAt - Date.now()),
      notification: { channelId: "favorite_match_updates", tag: delivery.id },
    },
    apns: {
      headers: {
        "apns-priority": "10",
        "apns-push-type": "alert",
        "apns-expiration": String(Math.floor(expiresAt / 1000)),
        "apns-collapse-id": delivery.id,
      },
      payload: { aps: { sound: "default" } },
    },
  };
}

async function fetchMatches(watcher, matchType, fetcher = fetch) {
  const url = new URL("https://proclubs.ea.com/api/fc/clubs/matches");
  url.search = new URLSearchParams({
    platform: watcher.platform,
    clubIds: watcher.clubId,
    matchType,
    maxResultCount: "50",
  });
  return parseMatches(await fetchEaJson(url, watcher, fetcher), watcher.clubId, watcher.platform, matchType);
}

async function fetchEaJson(url, watcher, fetcher) {
  const response = await fetcher(url, {
    headers: {
      Accept: "application/json",
      "User-Agent": "Mozilla/5.0 (OFCApp)",
      Referer: `https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${watcher.clubId}&platform=${watcher.platform}`,
      Origin: "https://www.ea.com",
      "Accept-Language": "de-DE,de;q=0.9,en;q=0.8",
    },
    signal: AbortSignal.timeout(20000),
  });
  if (!response.ok) throw new Error(`EA request: HTTP ${response.status}`);
  return response.json();
}

function parseDivision(payload, clubId) {
  function findClub(value) {
    if (!value || typeof value !== "object") return null;
    if (!Array.isArray(value)) {
      if (String(value.clubId) === clubId) return value;
      if (value[clubId] && typeof value[clubId] === "object") return value[clubId];
    }
    for (const child of Object.values(value)) {
      const found = findClub(child);
      if (found) return found;
    }
    return null;
  }
  const club = findClub(payload);
  const raw = club?.currentDivision;
  const division = typeof raw === "number" || typeof raw === "string" && /^[1-6]$/.test(raw) ? Number(raw) : NaN;
  if (!Number.isInteger(division) || division < 1 || division > 6) {
    throw new Error("EA returned no valid current division for the watched club; checkpoint retained");
  }
  return division;
}

async function fetchDivision(watcher, fetcher = fetch) {
  const url = new URL("https://proclubs.ea.com/api/fc/currentSeasonLeaderboard/search");
  url.search = new URLSearchParams({ platform: watcher.platform, clubName: watcher.displayName });
  return parseDivision(await fetchEaJson(url, watcher, fetcher), watcher.clubId);
}

function planDivisionPoll(previous, currentDivision, watchers, now) {
  if (!Number.isInteger(currentDivision) || currentDivision < 1 || currentDivision > 6) throw new Error("Invalid division");
  const initialized = Number.isInteger(previous?.currentDivision) && previous.currentDivision >= 1 && previous.currentDivision <= 6;
  const changed = initialized && previous.currentDivision !== currentDivision;
  const revision = (previous?.revision || 0) + (changed ? 1 : 0);
  const deliveries = [];
  if (changed) {
    for (const watcher of watchers) {
      if (previous.subscriberGenerations?.[watcher.uid] !== generation(watcher)) continue;
      deliveries.push({
        id: digest(`${watcher.uid}:${watcher.key}:division:${revision}:${previous.lastSuccessfulPollAt}:${currentDivision}`),
        uid: watcher.uid,
        divisionChange: {
          clubId: watcher.clubId, platform: watcher.platform, displayName: watcher.displayName,
          previousDivision: previous.currentDivision, currentDivision,
        },
        subscription: { key: watcher.key, activationId: watcher.activationId, loginEpoch: watcher.loginEpoch },
        createdAt: now,
        expiresAt: now + MAX_RESULT_AGE_MS,
      });
    }
  }
  return {
    checkpoint: {
      currentDivision, revision,
      subscriberGenerations: Object.fromEntries(watchers.map(watcher => [watcher.uid, generation(watcher)])),
      lastSuccessfulPollAt: now,
    },
    deliveries,
  };
}

class FirestoreMatchStore {
  constructor(db, owner = randomUUID()) {
    this.db = db;
    this.owner = owner;
  }

  async acquireLease(now) {
    return this.db.runTransaction(async (transaction) => {
      const ref = this.db.doc(CONTROL);
      const data = (await transaction.get(ref)).data() || {};
      if (data.enabled === false || (data.leaseUntil > now && data.owner !== this.owner)) return false;
      transaction.set(ref, { enabled: true, owner: this.owner, leaseUntil: now + POLL_INTERVAL_MS, lastHeartbeatAt: now }, { merge: true });
      return true;
    });
  }

  async releaseLease() {
    await this.db.runTransaction(async (transaction) => {
      const ref = this.db.doc(CONTROL);
      const data = (await transaction.get(ref)).data();
      if (data?.owner === this.owner) transaction.update(ref, { leaseUntil: 0 });
    });
  }

  async assertLease(transaction, now) {
    const control = (await transaction.get(this.db.doc(CONTROL))).data();
    if (!control?.enabled || control.owner !== this.owner || control.leaseUntil <= now) {
      throw new Error("Collector lease lost or feature disabled");
    }
  }

  async loadWatchers() {
    const [documents, devices] = await Promise.all([
      this.db.collection(SUBSCRIPTIONS).get(),
      this.db.collectionGroup("devices").get(),
    ]);
    const accountsWithDevices = new Set(devices.docs
      .filter((doc) => doc.ref.parent.parent?.parent?.id === "account_push" && typeof doc.get("token") === "string" && doc.get("token").trim())
      .map((doc) => doc.ref.parent.parent.id));
    const watchers = [];
    for (let offset = 0; offset < documents.docs.length; offset += 100) {
      const chunk = documents.docs.slice(offset, offset + 100);
      chunk.forEach((doc) => {
        if (!accountsWithDevices.has(doc.id)) return;
        let subscriptions;
        try {
          const clubs = doc.data().clubs;
          if (!clubs || typeof clubs !== "object" || Array.isArray(clubs)) throw new Error("Subscription clubs must be a map");
          subscriptions = validateSubscriptions(Object.values(clubs));
        } catch (error) {
          console.error("Invalid favorite subscription document ignored", { documentId: digest(doc.id), error: error.message });
          return;
        }
        for (const entry of subscriptions) {
          watchers.push({ ...entry, uid: doc.id, loginEpoch: ACCOUNT_LOGIN_EPOCH });
        }
      });
    }
    return watchers;
  }

  async commitPoll(key, matches, watchers, now) {
    return this.commitObservation(key, previous => planPoll(previous, matches, watchers, now), now);
  }

  async commitDivisionPoll(key, division, watchers, now) {
    return this.commitObservation(`${key}_division`, previous => planDivisionPoll(previous, division, watchers, now), now);
  }

  async commitObservation(key, planner, now) {
    await this.db.runTransaction(async (transaction) => {
      await this.assertLease(transaction, now);
      const ref = this.db.doc(`${TRACKING}/${key}`);
      const previous = (await transaction.get(ref)).data();
      const plan = planner(previous);
      const grouped = new Map();
      for (const delivery of plan.deliveries) {
        const existing = grouped.get(delivery.id);
        if (existing) existing.subscriptions.push(delivery.subscription);
        else grouped.set(delivery.id, { ...delivery, subscriptions: [delivery.subscription] });
      }
      const candidates = [...grouped.values()];
      if (candidates.length > 400) throw new Error("Poll exceeds the atomic delivery limit; reduce the watched audience or split the collector");
      const snapshots = candidates.length
        ? await transaction.getAll(...candidates.map((entry) => this.db.doc(`${DELIVERIES}/${entry.id}`)))
        : [];
      transaction.set(ref, { ...plan.checkpoint, purgeAfter: new Date(now + 30 * MAX_RESULT_AGE_MS) });
      candidates.forEach((entry, index) => {
        const deliveryRef = snapshots[index].ref;
        const existing = snapshots[index].data();
        if (!existing) {
          const { subscription: _subscription, ...data } = entry;
          transaction.create(deliveryRef, { ...data, status: "pending", attempts: 0, nextAttemptAt: now, purgeAfter: new Date(now + 7 * MAX_RESULT_AGE_MS) });
        } else if (existing.status === "pending") {
          const subscriptions = [...existing.subscriptions];
          for (const subscription of entry.subscriptions) {
            if (!subscriptions.some((item) => item.key === subscription.key && item.activationId === subscription.activationId &&
                item.loginEpoch === subscription.loginEpoch)) subscriptions.push(subscription);
          }
          transaction.update(deliveryRef, { subscriptions });
        }
      });
    });
  }

  async pendingDeliveries(now) {
    const result = await this.db.collection(DELIVERIES)
      .where("status", "==", "pending").where("nextAttemptAt", "<=", now)
      .orderBy("nextAttemptAt").limit(100).get();
    return result.docs.map((doc) => ({ ...doc.data(), id: doc.id }));
  }

  async claimDelivery(id, now) {
    return this.db.runTransaction(async (transaction) => {
      await this.assertLease(transaction, now);
      const ref = this.db.doc(`${DELIVERIES}/${id}`);
      const delivery = (await transaction.get(ref)).data();
      if (!delivery || delivery.status !== "pending" || delivery.nextAttemptAt > now) return null;
      const preferences = await transaction.get(this.db.doc(`${SUBSCRIPTIONS}/${delivery.uid}`));
      const tokens = deviceTokens(await transaction.get(this.db.collection(`account_push/${delivery.uid}/devices`)));
      const account = tokens.length ? { loginEpoch: ACCOUNT_LOGIN_EPOCH } : null;
      const subscription = eligibleSubscription(delivery, validateSubscriptions(Object.values(preferences.data()?.clubs || {})), account);
      if (delivery.expiresAt <= now || !subscription) {
        transaction.update(ref, { status: subscription ? "expired" : "cancelled", completedAt: now });
        return null;
      }
      transaction.update(ref, { deliveryOwner: this.owner, nextAttemptAt: now + DELIVERY_LEASE_MS, attempts: delivery.attempts + 1 });
      return { ...delivery, id, subscription, tokens, attempts: delivery.attempts + 1 };
    });
  }

  // invalidTokens: tokens FCM rejected permanently; only devices still holding exactly that token are removed,
  // so a token rotated in the meantime is never deleted.
  async completeDelivery(delivery, status, now, errorCode = null, invalidTokens = []) {
    await this.db.runTransaction(async (transaction) => {
      const ref = this.db.doc(`${DELIVERIES}/${delivery.id}`);
      const current = (await transaction.get(ref)).data();
      const devices = invalidTokens.length
        ? await transaction.get(this.db.collection(`account_push/${delivery.uid}/devices`)) : null;
      if (current?.deliveryOwner !== this.owner || current.status !== "pending") return;
      transaction.update(ref, status === "pending"
        ? { nextAttemptAt: now + Math.min(60 * 60 * 1000, POLL_INTERVAL_MS * 2 ** Math.min(delivery.attempts - 1, 4)), lastError: errorCode }
        : { status, completedAt: now, lastError: errorCode });
      devices?.docs.filter((doc) => invalidTokens.includes(doc.get("token"))).forEach((doc) => transaction.delete(doc.ref));
    });
  }
}

async function runOnce({ store, messaging, fetcher = fetch, now = Date.now, log = console, dryRun = false }) {
  if (!dryRun && !await store.acquireLease(now())) {
    log.info("Favorite match collector disabled or another collector holds the lease");
    return;
  }
  let failures = 0;
  try {
    const watchers = await store.loadWatchers();
    const groups = Map.groupBy(watchers, (watcher) => watcher.key);
    for (const [key, subscribers] of groups) {
      if (!dryRun && !await store.acquireLease(now())) throw new Error("Collector lease lost");
      try {
        const division = await fetchDivision(subscribers[0], fetcher);
        if (!dryRun) await store.commitDivisionPoll(key, division, subscribers, now());
        log.info("Favorite division fetched", { key, division, dryRun });
      } catch (error) {
        failures++;
        log.error("Favorite division poll failed; checkpoint retained", { key, error: error.message });
      }
      for (const type of MATCH_TYPES) {
        if (!dryRun && !await store.acquireLease(now())) throw new Error("Collector lease lost");
        try {
          const matches = await fetchMatches(subscribers[0], type, fetcher);
          if (!dryRun) await store.commitPoll(`${key}_${type}`, matches, subscribers, now());
          log.info("Favorite match history fetched", { key, type, matches: matches.length, dryRun });
        } catch (error) {
          failures++;
          log.error("Favorite match poll failed; checkpoint retained", { key, type, error: error.message });
        }
      }
    }
    if (!dryRun) {
      for (const candidate of await store.pendingDeliveries(now())) {
        if (!await store.acquireLease(now())) throw new Error("Collector lease lost");
        const delivery = await store.claimDelivery(candidate.id, now());
        if (!delivery) continue;
        let sent = 0;
        let lastCode = null;
        const invalidTokens = [];
        for (const token of delivery.tokens) {
          try {
            await messaging.send(buildMessage(delivery, delivery.subscription, token));
            sent++;
          } catch (error) {
            lastCode = error.code || "messaging/unknown-error";
            if (PERMANENT_TOKEN_ERRORS.includes(lastCode)) invalidTokens.push(token);
          }
        }
        if (sent > 0) {
          await store.completeDelivery(delivery, "sent", now(), lastCode, invalidTokens);
          log.info("Favorite match push sent", { deliveryId: delivery.id, devices: sent });
          continue;
        }
        const transient = invalidTokens.length < delivery.tokens.length;
        await store.completeDelivery(delivery, transient ? "pending" : "cancelled", now(), lastCode, invalidTokens);
        failures++;
        log.error("Favorite match push failed", { deliveryId: delivery.id, code: lastCode });
      }
    }
    log.info("Favorite match collector cycle complete", { clubs: groups.size, failures, dryRun });
    if (failures) throw new Error(`${failures} favorite match operation(s) failed`);
  } finally {
    if (!dryRun) await store.releaseLease();
  }
}

async function main() {
  const args = process.argv.slice(2);
  if (args[0] === "--probe" && args.length === 3) {
    const watcher = validateSubscriptions([{
      clubId: args[1], platform: args[2], displayName: "Connectivity probe", activationId: "probe",
    }])[0];
    for (const type of MATCH_TYPES) {
      const matches = await fetchMatches(watcher, type);
      console.info(JSON.stringify({ platform: watcher.platform, type, matches: matches.length }));
    }
    return;
  }
  if (args.some((arg) => !["--once", "--dry-run"].includes(arg)) ||
      (args.includes("--dry-run") && !args.includes("--once"))) {
    throw new Error("Usage: node favorite-match-collector.js [--once [--dry-run]] | --probe CLUB_ID PLATFORM");
  }
  const { applicationDefault, deleteApp, initializeApp } = require("firebase-admin/app");
  const { getFirestore } = require("firebase-admin/firestore");
  const { getMessaging } = require("firebase-admin/messaging");
  const app = initializeApp({
    credential: applicationDefault(),
    projectId: process.env.GOOGLE_CLOUD_PROJECT || process.env.GCLOUD_PROJECT,
  });
  try {
    const options = { store: new FirestoreMatchStore(getFirestore(app)), messaging: getMessaging(app), dryRun: args.includes("--dry-run") };
    if (args.includes("--once")) {
      await runOnce(options);
      return;
    }
    let stopping = false;
    let wake;
    const stop = () => { stopping = true; wake?.(); };
    process.once("SIGINT", stop);
    process.once("SIGTERM", stop);
    while (!stopping) {
      const startedAt = Date.now();
      try {
        await runOnce(options);
      } catch (error) {
        console.error("Favorite match collector cycle failed", error.message);
      }
      if (!stopping) {
        await new Promise((resolve) => {
          const timer = setTimeout(resolve, Math.max(1000, POLL_INTERVAL_MS - (Date.now() - startedAt)));
          wake = () => { clearTimeout(timer); resolve(); };
        });
      }
    }
  } finally {
    await deleteApp(app);
  }
}

module.exports = {
  POLL_INTERVAL_MS, MAX_SUBSCRIPTIONS, MATCH_TYPES, validateSubscriptions, parseMatches, planPoll,
  parseDivision, fetchDivision, planDivisionPoll,
  eligibleSubscription, buildMessage, fetchMatches, FirestoreMatchStore, runOnce,
};

if (require.main === module) {
  main().catch((error) => { console.error(error.message); process.exitCode = 1; });
}

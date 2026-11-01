const { createHash } = require("node:crypto");

const MATCH_TYPES = ["leagueMatch", "playoffMatch", "friendlyMatch"];
const IMPORT_CONCURRENCY = 4;

function hash(value) {
  return createHash("sha256").update(value).digest("hex");
}

function nonNegativeInteger(value) {
  if (typeof value !== "number" && typeof value !== "string") return null;
  if (String(value).trim() === "") return null;
  const number = Number(value);
  return Number.isSafeInteger(number) && number >= 0 ? number : null;
}

function parseMatch(match, clubId) {
  const matchId = String(match?.matchId ?? "").trim();
  const timestamp = nonNegativeInteger(match?.timestamp);
  if (!matchId || !timestamp || timestamp > 253402300799 || !match?.clubs?.[clubId]) {
    throw new Error("EA match is missing a valid ID, timestamp or club.");
  }
  const players = match.players?.[clubId];
  if (!players || typeof players !== "object" || Array.isArray(players)) {
    throw new Error(`EA match ${matchId} has no player statistics.`);
  }

  const appearances = Object.entries(players).map(([playerId, player]) => {
    const playerName = typeof player?.playername === "string" ? player.playername.trim() : "";
    if (!playerId.trim() || !playerName) {
      throw new Error(`EA match ${matchId} contains an invalid player.`);
    }
    const data = {
      matchId,
      playerId,
      playerName,
      playerNameKey: playerName.toLowerCase(),
      playedAt: timestamp * 1000,
    };
    for (const field of ["goals", "assists"]) {
      const value = nonNegativeInteger(player[field]);
      if (value !== null) data[field] = value;
    }
    const completed = nonNegativeInteger(player.passesmade);
    const attempted = nonNegativeInteger(player.passattempts);
    if (completed !== null && attempted !== null && completed <= attempted) {
      data.passesMade = completed;
      data.passAttempts = attempted;
      if (attempted > 0) data.passSuccessRate = Math.round(completed / attempted * 100);
    }
    return { id: hash(JSON.stringify([matchId, playerId])), data };
  }).sort((left, right) => left.id.localeCompare(right.id));

  return {
    id: hash(matchId),
    fingerprint: hash(JSON.stringify(appearances)),
    appearances,
  };
}

async function fetchMatches(club, matchType, fetchFn = fetch) {
  const url = new URL("https://proclubs.ea.com/api/fc/clubs/matches");
  url.search = new URLSearchParams({
    platform: club.platform,
    clubIds: club.eaClubId,
    matchType,
  }).toString();
  const response = await fetchFn(url, {
    signal: AbortSignal.timeout(10000),
    headers: {
      Accept: "application/json",
      "User-Agent": "Mozilla/5.0 (OFCApp)",
      Referer: `https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${encodeURIComponent(club.eaClubId)}&platform=${encodeURIComponent(club.platform)}`,
      Origin: "https://www.ea.com",
      "Accept-Language": "de-DE,de;q=0.9,en;q=0.8",
    },
  });
  if (!response.ok) throw new Error(`EA match history HTTP ${response.status}`);
  const matches = await response.json();
  if (!Array.isArray(matches)) throw new Error("EA match history is not an array.");
  return matches;
}

async function archiveMatch(db, clubKey, match) {
  if (match.appearances.length === 0) return 0;
  const clubRef = db.collection("clubs").doc(clubKey);
  const importRef = clubRef.collection("match_imports").doc(match.id);
  return db.runTransaction(async (transaction) => {
    const previous = await transaction.get(importRef);
    if (previous.exists && previous.data().fingerprint === match.fingerprint) return 0;
    for (const appearance of match.appearances) {
      transaction.set(
        clubRef.collection("player_match_stats").doc(appearance.id),
        appearance.data,
        { merge: true },
      );
    }
    // The marker and appearances commit together; failed imports remain retryable next hour.
    transaction.set(importRef, { fingerprint: match.fingerprint });
    return match.appearances.length;
  });
}

function clubsFromTemplate(template) {
  const value = (key) => template.parameters?.[key]?.defaultValue?.value;
  const catalog = JSON.parse(value("clubs_catalog_json") || '{"clubs":[]}');
  if (!Array.isArray(catalog.clubs)) throw new Error("Remote Config club catalog is invalid.");
  const blockedRaw = value("blocked_clubs_json") || '{"blocked":[]}';
  const blockedValues = blockedRaw.trim().startsWith("{")
    ? JSON.parse(blockedRaw).blocked
    : blockedRaw.split(",");
  if (!Array.isArray(blockedValues)) throw new Error("Remote Config blocked clubs are invalid.");
  const blocked = new Set(blockedValues.map((key) => String(key).trim().toLowerCase()));
  const clubs = new Map();
  for (const club of catalog.clubs) {
    if (!club || !["key", "eaClubId", "platform"].every(
      (key) => typeof club[key] === "string" && club[key].trim().length > 0,
    ) || club.key.includes("/")) {
      throw new Error("Remote Config contains an invalid club.");
    }
    const normalized = {
      key: club.key.trim(),
      eaClubId: club.eaClubId.trim(),
      platform: club.platform.trim(),
    };
    if (!blocked.has(normalized.key.toLowerCase())) clubs.set(normalized.key, normalized);
  }
  return [...clubs.values()];
}

async function runMatchHistoryImport({ db, template, logger, fetchFn = fetch }) {
  const clubs = clubsFromTemplate(template);
  const jobs = clubs.flatMap((club) => MATCH_TYPES.map((matchType) => ({ club, matchType })));
  let nextJob = 0;
  let failures = 0;
  let appearancesWritten = 0;
  await Promise.all(Array.from({ length: Math.min(IMPORT_CONCURRENCY, jobs.length) }, async () => {
    while (nextJob < jobs.length) {
      const { club, matchType } = jobs[nextJob++];
      try {
        const matches = await fetchMatches(club, matchType, fetchFn);
        const snapshotRef = db.collection("clubs").doc(club.key)
          .collection("match_imports").doc(`snapshot_${matchType}`);
        const fingerprint = hash(JSON.stringify(matches));
        const previous = await snapshotRef.get();
        if (previous.exists && previous.data().fingerprint === fingerprint) continue;
        let failedMatches = 0;
        for (const match of matches) {
          try {
            const written = await archiveMatch(db, club.key, parseMatch(match, club.eaClubId));
            appearancesWritten += written;
          } catch (error) {
            failures++;
            failedMatches++;
            logger.error("Match archive write failed", { clubId: club.key, matchType, error: error.message });
          }
        }
        if (failedMatches === 0) await snapshotRef.set({ fingerprint });
      } catch (error) {
        failures++;
        logger.error("EA match import failed", { clubId: club.key, matchType, error: error.message });
      }
    }
  }));
  logger.info("Hourly match import completed", { clubs: clubs.length, appearancesWritten, failures });
  if (failures > 0) throw new Error(`Match import completed with ${failures} failures; see logs.`);
}

module.exports = { parseMatch, fetchMatches, archiveMatch, clubsFromTemplate, runMatchHistoryImport };

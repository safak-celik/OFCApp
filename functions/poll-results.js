/**
 * Anonymous poll results. Ballots (poll_rounds/{id}/user_ratings/{playerName}) name their voter and stay on the
 * server side; clients read poll_results/{id}, which this module writes once, when the round is over.
 */

// With one or two ratings, whoever knows who voted (or their own ballot) knows who gave which rating.
const MIN_RATINGS_PER_PLAYER = 3;

/** Ratings per player, highest first. Sorting removes any trace of the order in which the ballots came in. */
function anonymousRatings(ballots) {
  const byPlayer = new Map();
  for (const ballot of ballots) {
    const ratings = ballot.ratings;
    if (!ratings || typeof ratings !== "object" || Array.isArray(ratings)) continue;
    for (const [player, value] of Object.entries(ratings)) {
      const rating = Math.trunc(Number(value));
      if (!player.trim() || !(rating >= 1 && rating <= 10)) continue;
      if (!byPlayer.has(player)) byPlayer.set(player, []);
      byPlayer.get(player).push(rating);
    }
  }
  const result = {};
  for (const player of [...byPlayer.keys()].sort()) {
    const ratings = byPlayer.get(player);
    if (ratings.length >= MIN_RATINGS_PER_PLAYER) result[player] = ratings.sort((a, b) => b - a);
  }
  return result;
}

function roundTimeMs(round, pollId) {
  return Number(round.get("createdAt")) || Number(pollId) || 0;
}

/**
 * Publishes the result of a finished round. A result is never recomputed: otherwise removing a single ballot
 * afterwards would show what was on it. Returns false if there was nothing to do.
 */
async function publishRound(db, clubId, pollId) {
  const club = db.doc(`clubs/${clubId}`);
  const roundRef = club.collection("poll_rounds").doc(pollId);
  const resultRef = club.collection("poll_results").doc(pollId);
  return db.runTransaction(async (transaction) => {
    const [round, existing] = await transaction.getAll(roundRef, resultRef);
    if (!round.exists || existing.exists) return false;
    const ballots = await transaction.get(roundRef.collection("user_ratings"));
    transaction.create(resultRef, {
      createdAt: roundTimeMs(round, pollId),
      ratings: anonymousRatings(ballots.docs.map((doc) => doc.data())),
    });
    return true;
  });
}

/** The round that ended with this write to sessions/current_poll, or null. */
function endedRoundId(before, after) {
  if (!before || before.isActive !== true) return null;
  const pollId = String(before.pollId || "").trim();
  if (!pollId || pollId.includes("/")) return null;
  const stillRunning = after && after.isActive === true && String(after.pollId || "").trim() === pollId;
  return stillRunning ? null : pollId;
}

/** Removes what belongs to a round whose document a host has deleted. */
async function removeRound(db, clubId, pollId) {
  const club = db.doc(`clubs/${clubId}`);
  await db.recursiveDelete(club.collection("poll_rounds").doc(pollId));
  await club.collection("poll_results").doc(pollId).delete();
  await club.collection("poll_summaries").doc(pollId).delete();
}

/** Publishes all finished rounds that have no result yet. Only counts them unless [apply] is true. */
async function backfill(db, { apply = false } = {}) {
  const summary = { published: 0, alreadyPublished: 0, stillRunning: 0 };
  for (const club of await db.collection("clubs").listDocuments()) {
    const [session, rounds, results] = await Promise.all([
      club.collection("sessions").doc("current_poll").get(),
      club.collection("poll_rounds").get(),
      club.collection("poll_results").get(),
    ]);
    const published = new Set(results.docs.map((doc) => doc.id));
    for (const round of rounds.docs) {
      if (session.get("isActive") === true && session.get("pollId") === round.id) summary.stillRunning++;
      else if (published.has(round.id)) summary.alreadyPublished++;
      else if (!apply || await publishRound(db, club.id, round.id)) summary.published++;
    }
  }
  return summary;
}

module.exports = { MIN_RATINGS_PER_PLAYER, anonymousRatings, publishRound, endedRoundId, removeRound, backfill };

/**
 * Rating and player-of-the-day data of the review team. It is chosen so that every state of the summary and of the
 * player ratings screen can be seen with the test accounts: all ratings from 1 to 10, rounds with many, three, two and
 * one vote, outliers that do not count, rounds in several months, rising and falling players and a player without
 * any rating. Pure, so it can be tested without a database.
 */
const DAY_MS = 24 * 60 * 60 * 1000;

const CYCLES = {
  perfect: [10],
  strong: [9, 8, 9, 10, 8, 9, 9, 8],
  solid: [8, 7, 8, 7, 9, 8, 6],
  // The last vote is a clear low outlier next to a tight top group, once enough votes exist.
  outlier: [9, 10, 9, 9, 10, 9, 10, 9],
  // Two clear low outliers.
  outlier2: [10, 9, 10, 9, 10, 9, 10, 9],
  mixed: [7, 5, 8, 6, 3, 9, 4, 7],
  poor: [3, 4, 2, 5, 3, 4],
  spread: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10],
  // Exactly three votes with two high ones and a very low one: counts as an outlier.
  three: [8, 8, 1],
};

/** Ratings of one player in one round, highest first. */
function ratingsFor(pattern, voters) {
  const cycle = CYCLES[pattern];
  if (!cycle) throw new Error(`Unknown rating pattern ${pattern}`);
  const ratings = Array.from({ length: voters }, (_, index) => cycle[index % cycle.length]);
  if (pattern === "outlier" && voters >= 5) ratings[voters - 1] = 2;
  if (pattern === "outlier2" && voters >= 6) {
    ratings[voters - 1] = 1;
    ratings[voters - 2] = 3;
  }
  if (pattern === "three") return [...CYCLES.three].slice(0, voters).sort((a, b) => b - a);
  return ratings.sort((a, b) => b - a);
}

/**
 * Rounds, oldest last. `patterns[i]` is the pattern of the i-th name, `null` when that player did not take part.
 * Vote counts shrink for the older rounds on purpose: three, two and one vote are special cases of the screens.
 */
const ROUNDS = [
  { daysAgo: 2, voters: 9, patterns: ["perfect", "strong", "solid", "outlier", "mixed", "spread", "poor", "strong", null] },
  { daysAgo: 6, voters: 7, patterns: ["strong", "solid", "outlier2", "strong", "mixed", "poor", "solid", "perfect", null] },
  { daysAgo: 13, voters: 3, patterns: ["three", "three", "solid", "solid", "three", "mixed", "solid", "poor", null] },
  { daysAgo: 21, voters: 2, patterns: ["strong", "perfect", "solid", "poor", "mixed", "strong", "poor", "solid", null] },
  { daysAgo: 29, voters: 1, patterns: ["solid", "strong", "poor", null, "perfect", "mixed", "strong", "spread", null] },
  { daysAgo: 38, voters: 10, patterns: ["strong", "outlier", "solid", "outlier2", "mixed", "spread", "solid", "poor", null] },
  { daysAgo: 52, voters: 8, patterns: ["solid", "strong", "mixed", "solid", "poor", "strong", "outlier", "mixed", null] },
  { daysAgo: 66, voters: 6, patterns: ["poor", "solid", "outlier", "strong", "mixed", "solid", "strong", "perfect", null] },
  { daysAgo: 81, voters: 9, patterns: ["mixed", "strong", "solid", "poor", "spread", "outlier", "perfect", "solid", null] },
  { daysAgo: 99, voters: 7, patterns: ["poor", "solid", "strong", "mixed", "outlier2", "strong", "solid", "mixed", null] },
  { daysAgo: 124, voters: 12, patterns: ["strong", "perfect", "solid", "outlier", "mixed", "spread", "strong", "poor", null] },
  { daysAgo: 151, voters: 8, patterns: ["solid", "mixed", "poor", "strong", "solid", "mixed", "strong", "spread", null] },
  { daysAgo: 186, voters: 5, patterns: ["poor", "solid", "mixed", "solid", "strong", "poor", "outlier", "mixed", null] },
];

/**
 * @param names player names; the last one never takes part in a round, so that one player has no ratings at all
 * @returns rounds with createdAt (ms) and the ratings by player name, oldest first
 */
function ratingRounds(names, now) {
  return ROUNDS.map(({ daysAgo, voters, patterns }, index) => {
    const ratings = {};
    names.forEach((name, position) => {
      const pattern = patterns[position];
      if (pattern) ratings[name] = ratingsFor(pattern, voters);
    });
    // Seconds apart, so that two rounds on one day still get different ids.
    const createdAt = now - daysAgo * DAY_MS - index * 1000;
    return { pollId: String(createdAt), createdAt, ratings, participants: Object.keys(ratings) };
  }).sort((a, b) => a.createdAt - b.createdAt);
}


/** Small deterministic random numbers, so the same call always gives the same rounds. */
function randomSource(seed) {
  let state = seed >>> 0;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let value = state;
    value = Math.imul(value ^ (value >>> 15), value | 1);
    value ^= value + Math.imul(value ^ (value >>> 7), value | 61);
    return ((value ^ (value >>> 14)) >>> 0) / 4294967296;
  };
}

/** Average rating of a player and how much it rises (positive) or falls over the whole period. */
const PROFILES = [
  { base: 7.8, trend: 0.4 }, { base: 8.4, trend: -0.6 }, { base: 7.0, trend: 0.8 }, { base: 6.2, trend: 1.2 },
  { base: 7.6, trend: 2.0 }, { base: 8.9, trend: 0.2 }, { base: 5.6, trend: -1.0 }, { base: 7.1, trend: 0.0 },
];
// Mostly well attended rounds, a few with only a handful of votes.
const VOTER_CHOICES = [12, 12, 11, 11, 10, 10, 10, 9, 9, 9, 8, 8, 7, 7, 6, 5, 4, 3, 2];
const HOUR_MS = 60 * 60 * 1000;

/**
 * Many more rounds on top of ratingRounds, for long histories and many single votes per player. The last name never
 * takes part, like in ratingRounds. Rounds lie between 3 and about 5 days times `rounds` back, anchored to the start
 * of the UTC day of `now`, so running it again on the same day writes the same documents instead of new ones.
 * Every voter rates every participant; each player has an average with a trend over time, noise and rare outliers.
 *
 * @returns rounds like ratingRounds, oldest first
 */
function extraRatingRounds(names, now, { rounds = 60, maxVoters = 12 } = {}) {
  const random = randomSource(20261218);
  const anchor = now - (now % DAY_MS);
  const players = names.slice(0, -1);
  const result = [];
  for (let index = 0; index < rounds; index += 1) {
    const progress = rounds === 1 ? 1 : 1 - index / (rounds - 1); // 0 = oldest, 1 = newest
    const daysAgo = 3 + index * 5 + Math.floor(random() * 3);
    const createdAt = anchor - daysAgo * DAY_MS + (18 + Math.floor(random() * 4)) * HOUR_MS + Math.floor(random() * 60) * 60 * 1000;
    const voters = Math.min(maxVoters, VOTER_CHOICES[Math.floor(random() * VOTER_CHOICES.length)]);
    const attending = players.filter(() => random() > 0.12);
    // At least five players, so that every round has something to show.
    for (const name of players) {
      if (attending.length >= Math.min(5, players.length)) break;
      if (!attending.includes(name)) attending.push(name);
    }
    const ratings = {};
    for (const name of players.filter((player) => attending.includes(player))) {
      const profile = PROFILES[players.indexOf(name) % PROFILES.length];
      const mean = profile.base + profile.trend * (progress - 0.5);
      ratings[name] = Array.from({ length: voters }, () => {
        const noise = (random() + random() + random() - 1.5) * 2.6; // roughly bell shaped, about +-2.6
        const outlier = random() < 0.06 ? (random() < 0.5 ? -4 : 3) : 0;
        return Math.min(10, Math.max(1, Math.round(mean + noise + outlier)));
      }).sort((a, b) => b - a);
    }
    result.push({ pollId: String(createdAt), createdAt, ratings, participants: Object.keys(ratings) });
  }
  return result.sort((a, b) => a.createdAt - b.createdAt);
}

/** Players of the day: several winners, one with more titles than the others, one very old title. */
function potdRounds(names, now) {
  const winners = [[1, 5, 4], [3, 9, 6], [1, 16, 3], [5, 24, 5], [1, 40, 2], [0, 75, 4], [5, 130, 3]];
  return winners.map(([position, daysAgo, voteCount], index) => {
    const awardedAt = now - daysAgo * DAY_MS - index * 1000;
    return { potdId: String(awardedAt), awardedAt, voteCount, playerName: names[position] };
  }).sort((a, b) => a.awardedAt - b.awardedAt);
}

module.exports = { ratingRounds, extraRatingRounds, potdRounds, ratingsFor, DAY_MS };

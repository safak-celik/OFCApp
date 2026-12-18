const { test } = require("node:test");
const assert = require("node:assert/strict");
const { ratingRounds, extraRatingRounds, potdRounds, DAY_MS } = require("./review-content");

const NAMES = ["TestHost", "TestSpieler1", "TestSpieler2", "TestSpieler3", "TestSpieler4", "TestSpieler5", "TestSpieler6", "TestSpieler7", "TestSpieler8"];
const NOW = 1_800_000_000_000;
const rounds = ratingRounds(NAMES, NOW);
const allRatings = rounds.flatMap((round) => Object.values(round.ratings));

test("every rating is between 1 and 10 and sorted from high to low", () => {
  for (const ratings of allRatings) {
    assert.ok(ratings.length > 0);
    assert.ok(ratings.every((value) => Number.isInteger(value) && value >= 1 && value <= 10));
    assert.deepEqual(ratings, [...ratings].sort((a, b) => b - a));
  }
});

test("every rating from 1 to 10 occurs", () => {
  const seen = new Set(allRatings.flat());
  for (let value = 1; value <= 10; value += 1) assert.ok(seen.has(value), `rating ${value} is missing`);
});

test("rounds have unique ids, span several months and are ordered oldest first", () => {
  assert.equal(new Set(rounds.map((round) => round.pollId)).size, rounds.length);
  assert.ok(rounds.every((round, index) => index === 0 || round.createdAt > rounds[index - 1].createdAt));
  const months = new Set(rounds.map((round) => new Date(round.createdAt).toISOString().slice(0, 7)));
  assert.ok(months.size >= 6);
});

test("there are rounds with one, two and three votes and with many", () => {
  const voteCounts = new Set(rounds.map((round) => Math.max(...Object.values(round.ratings).map((ratings) => ratings.length))));
  for (const count of [1, 2, 3]) assert.ok(voteCounts.has(count), `no round with ${count} votes`);
  assert.ok([...voteCounts].some((count) => count >= 10));
});

test("the last player never takes part, the others do", () => {
  assert.ok(rounds.every((round) => !(NAMES.at(-1) in round.ratings)));
  for (const name of NAMES.slice(0, -1)) assert.ok(rounds.some((round) => name in round.ratings), `${name} has no rating`);
});

test("rounds contain clear low outliers", () => {
  const withOutlier = rounds.filter((round) => Object.values(round.ratings).some((ratings) => ratings.length >= 5 && ratings[0] - ratings.at(-1) >= 7));
  assert.ok(withOutlier.length >= 3);
  assert.ok(rounds.some((round) => Object.values(round.ratings).some((ratings) => ratings.length === 3 && ratings.join() === "8,8,1")));
});

test("several players of the day, one with the most titles", () => {
  const winners = potdRounds(NAMES, NOW);
  assert.equal(new Set(winners.map((winner) => winner.potdId)).size, winners.length);
  const titles = winners.reduce((counts, { playerName }) => ({ ...counts, [playerName]: (counts[playerName] ?? 0) + 1 }), {});
  assert.ok(Object.keys(titles).length >= 3);
  assert.ok(Math.max(...Object.values(titles)) >= 3);
});

const extra = extraRatingRounds(NAMES, NOW);

test("the extra rounds are many, with unique ids, oldest first and several months long", () => {
  assert.equal(extra.length, 60);
  assert.equal(new Set(extra.map((round) => round.pollId)).size, extra.length);
  assert.ok(extra.every((round, index) => index === 0 || round.createdAt > extra[index - 1].createdAt));
  assert.ok(NOW - extra[0].createdAt > 200 * DAY_MS);
  assert.ok(NOW - extra.at(-1).createdAt >= 3 * DAY_MS);
});

test("extra rounds never reuse the id of a round of ratingRounds", () => {
  const taken = new Set(rounds.map((round) => round.pollId));
  assert.ok(extra.every((round) => !taken.has(round.pollId)));
});

test("extra ratings are valid, sorted high to low and the vote count is the same for everybody in a round", () => {
  for (const round of extra) {
    const lengths = new Set(Object.values(round.ratings).map((ratings) => ratings.length));
    assert.equal(lengths.size, 1);
    assert.ok([...lengths][0] >= 1 && [...lengths][0] <= 12);
    assert.deepEqual(round.participants, Object.keys(round.ratings));
    assert.ok(round.participants.length >= 5);
    for (const ratings of Object.values(round.ratings)) {
      assert.ok(ratings.every((value) => Number.isInteger(value) && value >= 1 && value <= 10));
      assert.deepEqual(ratings, [...ratings].sort((a, b) => b - a));
    }
  }
});

test("every player but the last one has many rounds and many single votes, the last one still none", () => {
  for (const name of NAMES.slice(0, -1)) {
    const own = extra.filter((round) => name in round.ratings);
    assert.ok(own.length >= 40, `${name} has only ${own.length} rounds`);
    assert.ok(own.reduce((sum, round) => sum + round.ratings[name].length, 0) >= 250, `${name} has too few single votes`);
  }
  assert.ok(extra.every((round) => !(NAMES.at(-1) in round.ratings)));
});

test("extra rounds use every rating from 1 to 10 and have rounds with up to 12 votes", () => {
  const seen = new Set(extra.flatMap((round) => Object.values(round.ratings).flat()));
  for (let value = 1; value <= 10; value += 1) assert.ok(seen.has(value), `rating ${value} is missing`);
  assert.equal(Math.max(...extra.map((round) => Object.values(round.ratings)[0].length)), 12);
});

test("the same call gives the same rounds, and the rounds follow the day, not the moment", () => {
  assert.deepEqual(extraRatingRounds(NAMES, NOW), extra);
  const sameDay = NOW - (NOW % DAY_MS) + 5 * 60 * 60 * 1000;
  assert.deepEqual(extraRatingRounds(NAMES, sameDay).map((round) => round.pollId), extraRatingRounds(NAMES, NOW - (NOW % DAY_MS) + 1).map((round) => round.pollId));
});

test("a rising player averages higher in new rounds than in old ones", () => {
  const average = (list, name) => {
    const votes = list.flatMap((round) => round.ratings[name] ?? []);
    return votes.reduce((sum, value) => sum + value, 0) / votes.length;
  };
  const rising = NAMES[4];
  assert.ok(average(extra.slice(30), rising) > average(extra.slice(0, 30), rising) + 0.5);
});

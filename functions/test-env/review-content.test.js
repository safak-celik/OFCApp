const { test } = require("node:test");
const assert = require("node:assert/strict");
const { ratingRounds, potdRounds } = require("./review-content");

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

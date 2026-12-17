const { test } = require("node:test");
const assert = require("node:assert/strict");
const { respond, respondInProduction, CLUB, RIVAL, MEMBERS } = require("./fake-ea");
const { verifyEaClub } = require("../team-registry");

const api = (path, query = {}, overrides = {}) => respond(`/api/fc/${path}`, query, overrides, 1_800_000_000_000);

test("the registration accepts the test club", async () => {
  const fetcher = async (url) => {
    const { body } = respond("/api/fc/clubs/info", Object.fromEntries(url.searchParams));
    return { ok: true, json: async () => body };
  };
  assert.deepEqual(await verifyEaClub(CLUB.id, "common-gen5", fetcher), { verified: true, name: CLUB.name });
});

test("an unknown club does not exist", () => {
  assert.deepEqual(api("clubs/info", { clubIds: "1" }).body, {});
});

test("matches are filtered by type", () => {
  assert.equal(api("clubs/matches", { clubIds: CLUB.id, matchType: "leagueMatch" }).body.length, 10);
  assert.equal(api("clubs/matches", { clubIds: CLUB.id, matchType: "playoffMatch" }).body.length, 2);
});

test("matches can be replaced", () => {
  const matches = [{ id: "new", ours: 5, theirs: 0, minutesAgo: 1 }];
  const [match] = api("clubs/matches", { clubIds: CLUB.id }, { matches }).body;
  assert.equal(match.matchId, "new");
  assert.equal(match.timestamp, 1_800_000_000 - 60);
  assert.equal(match.clubs[CLUB.id].goals, "5");
});

test("the division can be changed", () => {
  const search = { platform: "common-gen5", clubName: "CTR Test" };
  assert.equal(api("currentSeasonLeaderboard/search", search).body[0].currentDivision, 4);
  assert.equal(api("currentSeasonLeaderboard/search", search, { division: 2 }).body[0].currentDivision, 2);
});

test("the search only answers for its platform", () => {
  assert.deepEqual(api("currentSeasonLeaderboard/search", { platform: "nx", clubName: "CTR" }).body, []);
});

test("a failure can be simulated for every endpoint", () => {
  assert.equal(api("members/stats", { clubId: CLUB.id }, { failureStatus: 403 }).status, 403);
  assert.equal(api("clubs/info", { clubIds: CLUB.id }, { failureStatus: 500 }).status, 500);
});

test("every member has stats in every match, and their goals add up to the result", () => {
  for (const match of api("clubs/matches", { clubIds: CLUB.id }).body) {
    const players = Object.values(match.players[CLUB.id]);
    assert.deepEqual(players.map((player) => player.playername), MEMBERS.map((member) => member.name));
    assert.equal(players.reduce((sum, player) => sum + Number(player.goals), 0), Number(match.clubs[CLUB.id].goals));
  }
});

test("production serves the review team", () => {
  assert.equal(respondInProduction("/api/fc/members/stats", { clubId: CLUB.id }).body.members.length, MEMBERS.length);
});

test("production serves no other club", () => {
  assert.equal(respondInProduction("/api/fc/members/stats", { clubId: "900" }).status, 404);
  assert.equal(respondInProduction("/api/fc/clubs/info", { clubIds: RIVAL.id }).status, 404);
  assert.equal(respondInProduction("/api/fc/currentSeasonLeaderboard/search", { platform: "common-gen5", clubName: "CTR" }).status, 404);
});

test("production leaderboards list only the review team", () => {
  const { body } = respondInProduction("/api/fc/currentSeasonLeaderboard", { platform: "common-gen5" });
  assert.deepEqual(body.map((row) => row.clubId), [CLUB.id]);
});

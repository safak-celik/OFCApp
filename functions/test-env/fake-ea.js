/**
 * Stand-in for the EA Pro Clubs API, deployed to the test project only. It answers in EA's format with a fixed test
 * club; the Firestore document test_env/ea can override parts of it without a deploy:
 *   { failureStatus: 403 }                                  every request fails with that status
 *   { division: 2 }                                         current division, 1 to 6
 *   { matches: [{ id, ours, theirs, minutesAgo, type }] }   replaces the match history
 */
const PLATFORM = "common-gen5";
const CLUB = { id: "999000001", name: "CTR Test FC" };
const RIVAL = { id: "999000002", name: "CTR Rivalen FC" };
const CLUBS = [CLUB, RIVAL];

const MEMBERS = [
  { name: "TestHost", position: "midfielder" },
  { name: "TestSpieler1", position: "goalkeeper" },
  { name: "TestSpieler2", position: "defender" },
  { name: "TestSpieler3", position: "defender" },
  { name: "TestSpieler4", position: "midfielder" },
  { name: "TestSpieler5", position: "forward" },
  { name: "TestSpieler6", position: "defender" },
  { name: "TestSpieler7", position: "midfielder" },
  { name: "TestSpieler8", position: "forward" },
  { name: "TestOhneKonto1", position: "forward" },
  { name: "TestOhneKonto2", position: "midfielder" },
];

const DEFAULT_MATCHES = [
  { id: "seed1", ours: 3, theirs: 1, minutesAgo: 90, type: "leagueMatch" },
  { id: "seed2", ours: 1, theirs: 1, minutesAgo: 60 * 26, type: "leagueMatch" },
  { id: "seed3", ours: 0, theirs: 2, minutesAgo: 60 * 50, type: "leagueMatch" },
  { id: "seed4", ours: 4, theirs: 2, minutesAgo: 60 * 74, type: "playoffMatch" },
  { id: "seed5", ours: 2, theirs: 0, minutesAgo: 60 * 98, type: "friendlyMatch" },
];

function clubRow(club, division) {
  return {
    clubId: club.id, clubName: club.name, name: club.name, platform: PLATFORM,
    currentDivision: division, bestDivision: 2, rank: club === CLUB ? 42 : 77,
  };
}

function matchRow(match, nowMs) {
  const team = (club, goals) => ({ goals: String(goals), details: { name: club.name } });
  return {
    matchId: String(match.id),
    timestamp: Math.floor(nowMs / 1000) - Math.round(Number(match.minutesAgo || 0) * 60),
    clubs: { [CLUB.id]: team(CLUB, match.ours), [RIVAL.id]: team(RIVAL, match.theirs) },
  };
}

function respond(path, query, overrides = {}, nowMs = Date.now()) {
  if (overrides.failureStatus) return { status: Number(overrides.failureStatus), body: { error: "simulated failure" } };
  const ok = (body) => ({ status: 200, body });
  const division = Number(overrides.division) || 4;
  const requested = String(query.clubIds || query.clubId || "");
  const club = CLUBS.find((candidate) => candidate.id === requested);
  switch (path) {
    case "/api/fc/clubs/info":
      return ok(club ? { [club.id]: { clubId: club.id, name: club.name } } : {});
    case "/api/fc/clubs/overallStats":
      return ok(club ? [{ clubId: club.id, wins: "31", ties: "7", losses: "12", gamesPlayed: "50", goals: "104", goalsAgainst: "68" }] : []);
    case "/api/fc/clubs/matches": {
      const type = String(query.matchType || "leagueMatch");
      const matches = (overrides.matches || DEFAULT_MATCHES).filter((match) => (match.type || "leagueMatch") === type);
      return ok(club === CLUB ? matches.map((match) => matchRow(match, nowMs)) : []);
    }
    case "/api/fc/club/playoffAchievements":
      return ok(club ? [{ seasonId: "1", seasonName: "SEASON_1", bestDivision: 2 }] : []);
    case "/api/fc/members/stats":
      return ok({
        members: club === CLUB ? MEMBERS.map((member, index) => ({
          name: member.name, favoritePosition: member.position, gamesPlayed: String(40 - index),
          goals: String(12 + index), assists: String(8 + index), passSuccessRate: "82", tacklesMade: "30", tackleAttempts: "50",
        })) : [],
      });
    case "/api/fc/currentSeasonLeaderboard/search":
    case "/api/fc/allTimeLeaderboard/search": {
      const term = String(query.clubName || "").trim().toLowerCase();
      if (query.platform !== PLATFORM || !term) return ok([]);
      return ok(CLUBS.filter((candidate) => candidate.name.toLowerCase().includes(term)).map((candidate) => clubRow(candidate, division)));
    }
    case "/api/fc/currentSeasonLeaderboard":
    case "/api/fc/allTimeLeaderboard":
      return ok(query.platform === PLATFORM ? CLUBS.map((candidate) => clubRow(candidate, division)) : []);
    default:
      return { status: 404, body: { error: "unknown path" } };
  }
}

module.exports = { respond, CLUB, RIVAL, MEMBERS, PLATFORM };

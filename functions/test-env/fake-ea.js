/**
 * Stand-in for the EA Pro Clubs API. It answers in EA's format with a fixed test club. In production it only serves
 * the club of the app store review team. In the test project the Firestore document test_env/ea can override parts
 * of it without a deploy:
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
  ...[[3, 1], [1, 1], [0, 2], [4, 2], [2, 0], [5, 3], [2, 2], [1, 0], [3, 0], [2, 1]].map(([ours, theirs], index) => ({
    id: `league${index + 1}`, ours, theirs, minutesAgo: 90 + index * 60 * 26, type: "leagueMatch",
  })),
  { id: "playoff1", ours: 4, theirs: 2, minutesAgo: 60 * 74, type: "playoffMatch" },
  { id: "playoff2", ours: 1, theirs: 0, minutesAgo: 60 * 122, type: "playoffMatch" },
  { id: "friendly1", ours: 2, theirs: 0, minutesAgo: 60 * 98, type: "friendlyMatch" },
  { id: "friendly2", ours: 3, theirs: 3, minutesAgo: 60 * 146, type: "friendlyMatch" },
];

const POSITION_CODES = { goalkeeper: "goalkeeper", defender: "defender", midfielder: "midfielder", forward: "forward" };

/** Stats of every member in one match. Deterministic, and goals and assists add up to the match result. */
function matchPlayers(match, matchIndex) {
  const goals = MEMBERS.map(() => 0);
  const assists = MEMBERS.map(() => 0);
  const attackers = MEMBERS.map((member, index) => (["forward", "midfielder"].includes(member.position) ? index : -1))
    .filter((index) => index >= 0);
  for (let goal = 0; goal < Number(match.ours || 0); goal++) {
    goals[attackers[(matchIndex + goal) % attackers.length]]++;
    assists[attackers[(matchIndex + goal + 1) % attackers.length]]++;
  }
  return Object.fromEntries(MEMBERS.map((member, index) => {
    const variation = (matchIndex * 7 + index * 3) % 10;
    const rating = Math.min(10, 6.2 + variation / 5 + goals[index] * 0.6 + assists[index] * 0.3);
    return [String(5000 + index), {
      playername: member.name, pos: POSITION_CODES[member.position], rating: rating.toFixed(1),
      goals: String(goals[index]), assists: String(assists[index]), shots: String(goals[index] + variation % 3),
      passesmade: String(18 + variation), passattempts: String(25 + variation),
      tacklesmade: String(2 + variation % 4), tackleattempts: String(6 + variation % 3),
      saves: member.position === "goalkeeper" ? String(3 + variation % 4) : "0",
      redcards: "0", mom: index === attackers[matchIndex % attackers.length] ? "1" : "0", secondsPlayed: "5400",
      match_event_aggregate_0: `6:${1 + variation % 5}`, match_event_aggregate_1: "",
      match_event_aggregate_2: "", match_event_aggregate_3: "",
    }];
  }));
}

function clubRow(club, division) {
  return {
    clubId: club.id, clubName: club.name, name: club.name, platform: PLATFORM,
    currentDivision: division, bestDivision: 2, rank: club === CLUB ? 42 : 77,
  };
}

function matchRow(match, nowMs, index) {
  const team = (club, goals) => ({ goals: String(goals), details: { name: club.name } });
  return {
    matchId: String(match.id),
    timestamp: Math.floor(nowMs / 1000) - Math.round(Number(match.minutesAgo || 0) * 60),
    clubs: { [CLUB.id]: team(CLUB, match.ours), [RIVAL.id]: team(RIVAL, match.theirs) },
    aggregate: {
      [CLUB.id]: { shots: String(8 + index % 5), passesmade: String(210 + index * 6) },
      [RIVAL.id]: { shots: String(6 + index % 4), passesmade: String(180 + index * 5) },
    },
    players: { [CLUB.id]: matchPlayers(match, index) },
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
      return ok(club === CLUB ? matches.map((match, index) => matchRow(match, nowMs, index)) : []);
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

/** What production answers: sample data for the review team, nothing for any other club. */
function respondInProduction(path, query, nowMs = Date.now()) {
  const requested = String(query.clubIds || query.clubId || "");
  if (requested && requested !== CLUB.id) return { status: 404, body: { error: "unknown club" } };
  if (query.clubName && String(query.clubName).trim() !== CLUB.name) return { status: 404, body: { error: "unknown club" } };
  const response = respond(path, query, {}, nowMs);
  if (/Leaderboard(\/search)?$/.test(path) && Array.isArray(response.body)) {
    return { ...response, body: response.body.filter((row) => row.clubId === CLUB.id) };
  }
  return response;
}

module.exports = { respond, respondInProduction, CLUB, RIVAL, MEMBERS, PLATFORM };

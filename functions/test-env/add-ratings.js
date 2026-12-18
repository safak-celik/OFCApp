#!/usr/bin/env node
/**
 * Adds many more poll rounds with single votes to the review team (CTR Test FC) in PRODUCTION, so that the player
 * ratings screens show long histories and many votes per player. Only adds: the team, its accounts and the rounds that
 * exist already stay as they are, and sessions/current_poll is not touched. Refuses to run on a team that was not
 * created by `npm run review-team`.
 *
 *   npm run add-ratings                          # only shows what would be written
 *   npm run add-ratings -- --apply               # writes it
 *   npm run add-ratings -- --rounds 40 --max-voters 10
 *
 * Rerunning on the same day writes the same documents again. On another day it adds a second set; `npm run review-team`
 * resets the team to its initial state if that is not wanted.
 */
const PROJECT_ID = "ofcapp";
process.env.GCLOUD_PROJECT = PROJECT_ID;

const { connectFirestore } = require("./connect");
const { CLUB, PLATFORM } = require("./fake-ea");
const { extraRatingRounds } = require("./review-content");

const TEAM_ID = `pt_${PLATFORM}_${CLUB.id}`;
const NAMES = ["TestHost", ...[1, 2, 3, 4, 5, 6, 7, 8].map((n) => `TestSpieler${n}`)];
const BATCH_ROUNDS = 100; // two writes per round, far below the limit of 500 writes per batch

function option(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  if (index < 0) return fallback;
  const value = Number(process.argv[index + 1]);
  if (!Number.isInteger(value) || value < 1 || value > 500) {
    console.error(`--${name} needs a whole number from 1 to 500`);
    process.exit(1);
  }
  return value;
}

async function main() {
  const apply = process.argv.includes("--apply");
  const rounds = extraRatingRounds(NAMES, Date.now(), { rounds: option("rounds", 60), maxVoters: option("max-voters", 12) });
  const db = connectFirestore(PROJECT_ID);
  const emulated = Boolean(process.env.FIRESTORE_EMULATOR_HOST);

  const team = await db.doc(`team_registry/${TEAM_ID}`).get();
  if (!team.exists) throw new Error(`${TEAM_ID} does not exist. Create it with npm run review-team first.`);
  if (team.get("reviewTeam") !== true) throw new Error(`${TEAM_ID} was not created by npm run review-team; not touching it.`);
  const club = db.doc(`clubs/${TEAM_ID}`);
  const existing = (await club.collection("poll_results").select().get()).size;

  const votesByPlayer = {};
  const roundsByPlayer = {};
  for (const { ratings } of rounds) {
    for (const [name, votes] of Object.entries(ratings)) {
      votesByPlayer[name] = (votesByPlayer[name] ?? 0) + votes.length;
      roundsByPlayer[name] = (roundsByPlayer[name] ?? 0) + 1;
    }
  }
  const day = (ms) => new Date(ms).toISOString().slice(0, 10);
  console.log(`Project: ${PROJECT_ID}${emulated ? " (emulator)" : "  *** PRODUCTION ***"}`);
  console.log(`Team: ${CLUB.name} (${TEAM_ID}), ${existing} rounds with results exist.`);
  console.log(`Would add ${rounds.length} rounds from ${day(rounds[0].createdAt)} to ${day(rounds.at(-1).createdAt)}:`);
  for (const [name, count] of Object.entries(roundsByPlayer)) {
    console.log(`  ${name.padEnd(14)} ${String(count).padStart(3)} rounds, ${String(votesByPlayer[name]).padStart(4)} single votes`);
  }
  if (!apply) {
    console.log("\nNothing was changed. Run again with --apply to write it.");
    return;
  }

  console.log("\nWriting ...");
  for (let start = 0; start < rounds.length; start += BATCH_ROUNDS) {
    const batch = db.batch();
    for (const { pollId, createdAt, ratings, participants } of rounds.slice(start, start + BATCH_ROUNDS)) {
      batch.set(club.collection("poll_rounds").doc(pollId), { createdAt, selectedParticipants: participants });
      batch.set(club.collection("poll_results").doc(pollId), { createdAt, ratings });
    }
    await batch.commit();
  }
  const total = (await club.collection("poll_results").select().get()).size;
  console.log(`Done. ${CLUB.name} now has ${total} rounds with results.`);
}

main().then(() => process.exit(0), (error) => {
  console.error(`\nStopped: ${error.message}`);
  process.exit(1);
});

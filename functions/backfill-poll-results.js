#!/usr/bin/env node
/**
 * Publishes anonymous results for poll rounds that ended before the results existed.
 *
 *   node backfill-poll-results.js --project ofcapp           # dry run, writes nothing
 *   node backfill-poll-results.js --project ofcapp --apply   # writes poll_results documents
 *
 * Needs application default credentials (gcloud auth application-default login). Ballots are only read. Running it
 * again is harmless: rounds that already have a result are skipped.
 */
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { backfill } = require("./poll-results");

const projectIndex = process.argv.indexOf("--project");
const projectId = projectIndex >= 0 ? process.argv[projectIndex + 1] : "";
if (!projectId) {
  console.error("Usage: node backfill-poll-results.js --project <id> [--apply]");
  process.exit(1);
}
const apply = process.argv.includes("--apply");
initializeApp({ projectId });
backfill(getFirestore(), { apply }).then((summary) => {
  console.log(apply ? "Done." : "Dry run, nothing was written.");
  console.log(`${apply ? "published" : "would publish"}: ${summary.published}`);
  console.log(`already published: ${summary.alreadyPublished}`);
  console.log(`still running, skipped: ${summary.stillRunning}`);
}).catch((error) => {
  console.error(error);
  process.exit(1);
});

/**
 * Firestore connection for the scripts in this folder: the Firestore emulator when FIRESTORE_EMULATOR_HOST is set,
 * otherwise the project itself with the access token of your gcloud login.
 */
const { execFileSync } = require("node:child_process");
const { Firestore } = require("@google-cloud/firestore");

function connectFirestore(projectId) {
  if (process.env.FIRESTORE_EMULATOR_HOST) return new Firestore({ projectId });
  const token = execFileSync("gcloud", ["auth", "print-access-token"], { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] }).trim();
  // Must be the version Firestore's transport uses; a client from a newer major version is sent without its token.
  const gax = require.resolve("google-gax", { paths: [require.resolve("@google-cloud/firestore")] });
  const { OAuth2Client } = require(require.resolve("google-auth-library", { paths: [gax] }));
  const authClient = new OAuth2Client();
  authClient.setCredentials({ access_token: token });
  authClient.quotaProjectId = projectId;
  return new Firestore({ projectId, authClient });
}

module.exports = { connectFirestore };

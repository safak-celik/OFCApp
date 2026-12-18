/**
 * The Firebase Admin services of the default app, in one place. The handlers in index.js ask here for them at call time, so a
 * test can replace one of them (the push test swaps messaging for a recorder) without touching the SDK.
 */
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

module.exports = {
  firestore: () => getFirestore(),
  auth: () => getAuth(),
  messaging: () => getMessaging(),
};

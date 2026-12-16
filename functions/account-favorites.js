const { createHash, randomUUID } = require("node:crypto");

class FavoriteError extends Error {
  constructor(code) {
    super(code);
    this.code = code;
  }
}

function validateClub(club) {
  if (!club || typeof club.clubId !== "string" || !/^[0-9]{1,20}$/.test(club.clubId) ||
      !["common-gen5", "common-gen4", "nx"].includes(club.platform) ||
      typeof club.displayName !== "string" || !club.displayName.trim() || club.displayName.length > 120) {
    throw new FavoriteError("invalid-argument");
  }
  return { clubId: club.clubId, platform: club.platform, displayName: club.displayName };
}

async function updateFavorites(db, uid, operation) {
  if (typeof uid !== "string" || !uid || uid.includes("/")) throw new FavoriteError("invalid-argument");
  const favoritesRef = db.doc(`account_favorites/${uid}`);
  const subscriptionsRef = db.doc(`favorite_match_subscriptions/${uid}`);
  const deletionRef = db.doc(`account_push_revocations/${uid}`);
  let club;
  let key;
  let receiptRef;
  let fingerprint;
  if (operation != null) {
    if (!["favorite", "notification"].includes(operation.type) || typeof operation.enabled !== "boolean" ||
        typeof operation.id !== "string" || !/^[a-zA-Z0-9-]{1,64}$/.test(operation.id)) {
      throw new FavoriteError("invalid-argument");
    }
    club = validateClub(operation.club);
    key = `ea_${club.platform}_${club.clubId}`;
    receiptRef = favoritesRef.collection("operations").doc(operation.id);
    fingerprint = createHash("sha256").update(JSON.stringify({ type: operation.type, enabled: operation.enabled, club })).digest("hex");
  }
  return db.runTransaction(async (transaction) => {
    const [favoritesDoc, subscriptionsDoc, deletion, receipt] = await Promise.all([
      transaction.get(favoritesRef),
      transaction.get(subscriptionsRef),
      transaction.get(deletionRef),
      receiptRef ? transaction.get(receiptRef) : Promise.resolve(null),
    ]);
    if (deletion.get("deleting") === true) throw new FavoriteError("account-deleting");
    const subscriptions = { ...(subscriptionsDoc.data()?.clubs || {}) };
    const favorites = favoritesDoc.exists ? { ...(favoritesDoc.data()?.clubs || {}) } :
      Object.fromEntries(Object.entries(subscriptions).map(([id, value]) => [id, validateClub(value)]));
    if (receipt?.exists) {
      if (receipt.get("fingerprint") !== fingerprint) throw new FavoriteError("operation-id-reused");
      return { favorites, subscriptions };
    }
    if (operation) {
      if (operation.type === "favorite") {
        if (operation.enabled) {
          if (!favorites[key] && Object.keys(favorites).length >= 5) throw new FavoriteError("favorites-limit");
          favorites[key] = club;
        } else {
          delete favorites[key];
          delete subscriptions[key];
        }
      } else if (operation.enabled) {
        if (!favorites[key]) throw new FavoriteError("favorite-required");
        if (!subscriptions[key] && Object.keys(subscriptions).length >= 2) throw new FavoriteError("notifications-limit");
        if (!subscriptions[key]) subscriptions[key] = { ...club, activationId: randomUUID() };
      } else {
        delete subscriptions[key];
      }
    }
    if (!favoritesDoc.exists || operation) transaction.set(favoritesRef, { clubs: favorites });
    if (operation) {
      transaction.set(subscriptionsRef, { clubs: subscriptions });
      transaction.create(receiptRef, { fingerprint, createdAt: new Date() });
    }
    return { favorites, subscriptions };
  });
}

module.exports = { FavoriteError, updateFavorites };

#!/usr/bin/env node

import fs from "node:fs";
import path from "node:path";
import process from "node:process";
import { initializeApp, applicationDefault, cert, getApps } from "firebase-admin/app";
import { getRemoteConfig } from "firebase-admin/remote-config";

const PASSWORD_MODULO = 1_000_000;
const CLUBS_PARAM_KEY = "clubs_catalog_json";
const HOSTS_PARAM_KEY = "club_hosts_json";
const outputPath = path.resolve(process.cwd(), "local/dev-host-passwords-remote.json");

function normalizePlayerName(name) {
  return name.trim().toLowerCase().replace(/\s+/g, "");
}

function generatePasswordFor(playerName) {
  const normalizedName = normalizePlayerName(playerName);
  let raw = 7;
  for (const char of normalizedName) {
    raw = ((raw * 31) + char.codePointAt(0)) & 0x7fffffff;
  }
  return String(raw % PASSWORD_MODULO).padStart(6, "0");
}

function parseJsonValue(rawValue, fallback) {
  if (!rawValue || typeof rawValue !== "string") return fallback;
  try {
    return JSON.parse(rawValue);
  } catch {
    return fallback;
  }
}

function getParameterRawValue(parameter) {
  if (!parameter) return "";
  const defaultValue = parameter.defaultValue?.value;
  if (typeof defaultValue === "string") return defaultValue;
  return "";
}

function parseClubs(clubsRaw) {
  const parsed = parseJsonValue(clubsRaw, { clubs: [] });
  const clubs = Array.isArray(parsed?.clubs) ? parsed.clubs : [];
  return clubs
    .map((club) => ({
      key: String(club?.key ?? "").trim(),
      eaClubId: String(club?.eaClubId ?? "").trim(),
      platform: String(club?.platform ?? "").trim(),
      displayName: String(club?.displayName ?? "").trim(),
    }))
    .filter((club) => club.key && club.eaClubId && club.platform && club.displayName);
}

function parseHosts(hostsRaw) {
  const parsed = parseJsonValue(hostsRaw, { hosts: {} });
  const hostsObj = parsed?.hosts && typeof parsed.hosts === "object" ? parsed.hosts : {};

  const hostsByClub = {};
  for (const [clubKey, names] of Object.entries(hostsObj)) {
    const normalizedClubKey = String(clubKey).trim();
    if (!normalizedClubKey) continue;

    const players = Array.isArray(names)
      ? [...new Set(names.map((name) => String(name).trim()).filter(Boolean))]
      : [];

    if (players.length > 0) {
      hostsByClub[normalizedClubKey] = players;
    }
  }

  return hostsByClub;
}

function buildSnapshot({ clubs, hostsByClub }) {
  const clubLookup = new Map(clubs.map((club) => [club.key, club]));

  const clubsOut = Object.entries(hostsByClub)
    .map(([clubKey, hostPlayers]) => {
      const club = clubLookup.get(clubKey);
      return {
        clubKey,
        displayName: club?.displayName ?? clubKey,
        eaClubId: club?.eaClubId ?? "",
        platform: club?.platform ?? "",
        hosts: hostPlayers.map((playerName) => ({
          playerName,
          password: generatePasswordFor(playerName),
        })),
      };
    })
    .sort((a, b) => a.displayName.localeCompare(b.displayName, "de", { sensitivity: "base" }));

  return {
    generatedAt: new Date().toISOString(),
    notes: [
      "Source: Firebase Remote Config parameters clubs_catalog_json and club_hosts_json.",
      "Passwords mirror PlayerDirectory.generatePasswordFor(...).",
      "Host passwords are deterministic by player name.",
    ],
    clubs: clubsOut,
  };
}

function initFirebaseAdmin() {
  if (getApps().length > 0) return;

  const serviceAccountPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
  if (serviceAccountPath && fs.existsSync(serviceAccountPath)) {
    const raw = fs.readFileSync(serviceAccountPath, "utf8");
    initializeApp({ credential: cert(JSON.parse(raw)) });
    return;
  }

  initializeApp({ credential: applicationDefault() });
}

async function loadRemoteConfigParameters() {
  initFirebaseAdmin();
  const template = await getRemoteConfig().getTemplate();
  const parameters = template.parameters ?? {};

  const clubsRaw = getParameterRawValue(parameters[CLUBS_PARAM_KEY]);
  const hostsRaw = getParameterRawValue(parameters[HOSTS_PARAM_KEY]);

  return { clubsRaw, hostsRaw };
}

async function run() {
  if (process.argv.includes("--self-test")) {
    const sample = buildSnapshot({
      clubs: [
        { key: "club_bangerz_73", eaClubId: "703774", platform: "common-gen5", displayName: "Club Bangerz 73" },
      ],
      hostsByClub: { club_bangerz_73: ["malatya1992"] },
    });
    console.log(JSON.stringify(sample, null, 2));
    return;
  }

  const { clubsRaw, hostsRaw } = await loadRemoteConfigParameters();
  const clubs = parseClubs(clubsRaw);
  const hostsByClub = parseHosts(hostsRaw);
  const snapshot = buildSnapshot({ clubs, hostsByClub });

  fs.mkdirSync(path.dirname(outputPath), { recursive: true });
  fs.writeFileSync(outputPath, `${JSON.stringify(snapshot, null, 2)}\n`, "utf8");

  console.log(`Remote host password snapshot written: ${outputPath}`);
  console.log(`Clubs with hosts: ${snapshot.clubs.length}`);
}

run().catch((error) => {
  console.error("Failed to generate remote host passwords:", error?.message ?? error);
  process.exitCode = 1;
});


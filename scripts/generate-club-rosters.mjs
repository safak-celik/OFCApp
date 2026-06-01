#!/usr/bin/env node

/**
 * Erzeugt pro Verein eine eigene JSON-Datei mit allen aktuellen Spielern.
 * Spielerliste wird live vom EA-API geladen.
 * Ausgabe: local/dev-club-rosters/<clubKey>.json + index.json
 *
 * npm run dev:rosters
 */

import fs from "node:fs";
import path from "node:path";

const clubConfigPath = path.resolve(
  process.cwd(),
  "composeApp/src/commonMain/kotlin/com/example/ofcapp/config/ClubConfig.kt",
);
const playerDirectoryPath = path.resolve(
  process.cwd(),
  "composeApp/src/commonMain/kotlin/com/example/ofcapp/auth/PlayerDirectory.kt",
);

const outputDir = path.resolve(process.cwd(), "local/dev-club-rosters");
const outputIndexPath = path.join(outputDir, "index.json");

// ─── Parser ────────────────────────────────────────────────────────────────────

function parseClubCatalog() {
  const source = fs.readFileSync(clubConfigPath, "utf8");
  const clubRegex =
    /val\s+([A-Z0-9_]+)\s*=\s*ClubDefinition\(\s*key\s*=\s*"([^"]+)"\s*,\s*eaClubId\s*=\s*"([^"]+)"\s*,\s*platform\s*=\s*"([^"]+)"\s*,\s*displayName\s*=\s*"([^"]+)"[\s\S]*?\)/g;

  const clubs = [];
  const byCatalogConstant = {};
  for (const match of source.matchAll(clubRegex)) {
    const club = {
      catalogConstant: match[1],
      key: match[2],
      eaClubId: match[3],
      platform: match[4],
      displayName: match[5],
    };
    clubs.push(club);
    byCatalogConstant[match[1]] = club;
  }

  if (clubs.length === 0) throw new Error("Konnte keine ClubDefinition in ClubConfig.kt parsen.");
  return { clubs, byCatalogConstant };
}

function parseHostsByClubKey(clubCatalogByConstant) {
  const source = fs.readFileSync(playerDirectoryPath, "utf8");

  const hostsBySetName = {};
  for (const match of source.matchAll(/private val\s+(\w+)\s*=\s*setOf\(([^)]*)\)/g)) {
    hostsBySetName[match[1]] = [...match[2].matchAll(/"([^"]+)"/g)].map((m) => m[1]);
  }

  const hostsByClubKey = {};
  for (const match of source.matchAll(/ClubCatalog\.([A-Z0-9_]+)\.key\s*->\s*(\w+)/g)) {
    const club = clubCatalogByConstant[match[1]];
    if (!club) continue;
    hostsByClubKey[club.key] = hostsBySetName[match[2]] ?? [];
  }
  return hostsByClubKey;
}

// ─── EA-Fetch ──────────────────────────────────────────────────────────────────

/**
 * 1:1-Übersetzung von ClubStatsParser.parseMemberNames() + collectNames() aus Kotlin.
 *
 * Wichtig: Kotlin prüft `key.lowercase() in MEMBER_NAME_KEYS` gegen ein Set mit mixed-case Strings.
 * Das bedeutet nur "name" und "membername" (case-insensitive) werden tatsächlich gematcht.
 * "personaName", "proName", "playerName" werden NICHT gematcht (wegen case-sensitivity),
 * was erklärt warum die App nur echte Login-Namen und keine NPC/Pro-Namen zeigt.
 *
 * MEMBER_NAME_KEYS und IGNORED_NAMES aus ClubStatsModels.kt – als mixed-case Set wie in Kotlin.
 */
const MEMBER_NAME_KEYS_RAW = new Set([
  "name",
  "membername",
  "memberName",
  "personaName",
  "proName",
  "playerName",
]);

const IGNORED_NAMES = new Set(["otis pro club"]);

function collectNames(element, collector) {
  if (Array.isArray(element)) {
    element.forEach((child) => collectNames(child, collector));
    return;
  }
  if (element && typeof element === "object") {
    for (const [key, value] of Object.entries(element)) {
      // Kotlin: key.lowercase() in MEMBER_NAME_KEYS — vergleicht lowercased key gegen mixed-case Set
      // => nur "name" und "membername" matchen tatsächlich (case-insensitive)
      if (MEMBER_NAME_KEYS_RAW.has(key.toLowerCase())) {
        // Nochmal: das würde "personaname" prüfen gegen {"name","membername","memberName","personaName",...}
        // Kotlin Set ist case-sensitive, also matcht "personaname" NICHT "personaName"
        // Wir müssen dasselbe nachbauen: prüfe lowercase(key) gegen die RAW (mixed-case) Set values
        const keyLower = key.toLowerCase();
        const matchesKotlin = [...MEMBER_NAME_KEYS_RAW].some((k) => k === keyLower);
        if (!matchesKotlin) continue;

        const parsed = (typeof value === "string" ? value : String(value ?? "")).trim();
        if (parsed.length > 0 && parsed.length <= 32 && !IGNORED_NAMES.has(parsed.toLowerCase())) {
          collector.add(parsed);
        }
      }
      collectNames(value, collector);
    }
  }
}

function parsePlayers(rawJson) {
  const root = JSON.parse(rawJson);
  const names = new Set();
  collectNames(root, names);
  return [...names].sort((a, b) => a.localeCompare(b, "de", { sensitivity: "base" }));
}

async function fetchPlayers(club) {
  const url = new URL("https://proclubs.ea.com/api/fc/members/stats");
  url.searchParams.set("platform", club.platform);
  url.searchParams.set("clubId", club.eaClubId);

  const res = await fetch(url, {
    headers: {
      Accept: "application/json",
      "User-Agent": "Mozilla/5.0 (OFCApp-dev-roster)",
      Referer: `https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${club.eaClubId}&platform=${club.platform}`,
      Origin: "https://www.ea.com",
      "Accept-Language": "de-DE,de;q=0.9,en;q=0.8",
    },
  });

  if (!res.ok) return { players: [], error: `HTTP ${res.status}` };

  try {
    return { players: parsePlayers(await res.text()), error: null };
  } catch (e) {
    return { players: [], error: e instanceof Error ? e.message : String(e) };
  }
}

// ─── Main ──────────────────────────────────────────────────────────────────────

const { clubs, byCatalogConstant } = parseClubCatalog();
const hostsByClubKey = parseHostsByClubKey(byCatalogConstant);

fs.mkdirSync(outputDir, { recursive: true });

const generatedAt = new Date().toISOString();
const index = [];

for (const club of clubs) {
  const hosts = new Set((hostsByClubKey[club.key] ?? []).map((h) => h.toLowerCase()));
  const { players, error } = await fetchPlayers(club);

  const roster = players.map((playerName) => ({
    playerName,
    isHost: hosts.has(playerName.toLowerCase()),
  }));

  const clubSnapshot = {
    generatedAt,
    clubKey: club.key,
    displayName: club.displayName,
    eaClubId: club.eaClubId,
    fetchStatus: error ? "error" : "ok",
    error: error ?? null,
    playerCount: roster.length,
    players: roster,
  };

  fs.writeFileSync(
    path.join(outputDir, `${club.key}.json`),
    `${JSON.stringify(clubSnapshot, null, 2)}\n`,
    "utf8",
  );

  index.push({ clubKey: club.key, displayName: club.displayName, playerCount: roster.length });

  const status = error ? `❌ ${error}` : `✅ ${roster.length} Spieler`;
  console.log(`  ${club.displayName.padEnd(22)} ${status}`);
}

fs.writeFileSync(
  outputIndexPath,
  `${JSON.stringify(
    {
      generatedAt,
      notes: [
        "Lokaler Entwickler-Snapshot der aktuellen Spieler pro Verein (via EA-API).",
        "Wird nicht ins Repository gepusht.",
      ],
      clubs: index,
    },
    null,
    2,
  )}\n`,
  "utf8",
);

console.log(`\nRoster-Snapshots geschrieben nach: ${outputDir}`);

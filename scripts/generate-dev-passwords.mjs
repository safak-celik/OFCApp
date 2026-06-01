#!/usr/bin/env node

import fs from "node:fs";
import path from "node:path";

const PASSWORD_MODULO = 1_000_000;

const playerDirectoryPath = path.resolve(
  process.cwd(),
  "composeApp/src/commonMain/kotlin/com/example/ofcapp/auth/PlayerDirectory.kt",
);
const clubConfigPath = path.resolve(
  process.cwd(),
  "composeApp/src/commonMain/kotlin/com/example/ofcapp/config/ClubConfig.kt",
);

const additionalPlayersPath = path.resolve(process.cwd(), "local/dev-password-extra-players.json");
const outputPath = path.resolve(process.cwd(), "local/dev-passwords.json");

function parseClubCatalog() {
  const source = fs.readFileSync(clubConfigPath, "utf8");
  const clubRegex = /val\s+([A-Z0-9_]+)\s*=\s*ClubDefinition\(\s*key\s*=\s*"([^"]+)"[\s\S]*?displayName\s*=\s*"([^"]+)"[\s\S]*?\)/g;

  const clubs = [];
  const byCatalogConstant = {};
  for (const match of source.matchAll(clubRegex)) {
    const catalogConstant = match[1];
    const key = match[2];
    const displayName = match[3];
    const club = { key, displayName, catalogConstant };
    clubs.push(club);
    byCatalogConstant[catalogConstant] = club;
  }

  if (clubs.length === 0) {
    throw new Error("Konnte keine ClubDefinition in ClubConfig.kt parsen.");
  }

  return { clubs, byCatalogConstant };
}

function parseHostsByClubKey(clubCatalogByConstant) {
  const source = fs.readFileSync(playerDirectoryPath, "utf8");

  const hostSetRegex = /private val\s+(\w+)\s*=\s*setOf\(([^)]*)\)/g;
  const hostsBySetName = {};
  for (const match of source.matchAll(hostSetRegex)) {
    const setName = match[1];
    const valuesRaw = match[2];
    const hostNames = [...valuesRaw.matchAll(/"([^"]+)"/g)].map((it) => it[1]);
    hostsBySetName[setName] = hostNames;
  }

  const switchRegex = /ClubCatalog\.([A-Z0-9_]+)\.key\s*->\s*(\w+)/g;
  const hostsByClubKey = {};
  for (const match of source.matchAll(switchRegex)) {
    const catalogConstant = match[1];
    const hostSetName = match[2];
    const club = clubCatalogByConstant[catalogConstant];
    if (!club) continue;
    hostsByClubKey[club.key] = hostsBySetName[hostSetName] ?? [];
  }

  return hostsByClubKey;
}

function parsePasswordMapByName(mapName) {
  const source = fs.readFileSync(playerDirectoryPath, "utf8");
  const mapRegex = new RegExp(
    String.raw`private\s+val\s+${mapName}\s*=\s*mapOf\(([\s\S]*?)\n\s*\)`,
    "m",
  );

  const match = source.match(mapRegex);
  if (!match) {
    throw new Error(`Konnte ${mapName} in PlayerDirectory.kt nicht finden.`);
  }

  const body = match[1];
  const entries = {};
  const entryRegex = /(?:"([^"]+)"|([A-Za-z_][A-Za-z0-9_]*))\s*to\s*"([^"]+)"/g;

  for (const entry of body.matchAll(entryRegex)) {
    const key = entry[1] ?? entry[2];
    const value = entry[3];
    entries[key] = value;
  }

  return entries;
}

function normalizePlayerName(name) {
  return name.trim().toLowerCase().replace(/\s+/g, "");
}

function generatePasswordFor(playerName, clubKey) {
  const normalizedName = normalizePlayerName(playerName);
  const seed = `${clubKey}|${normalizedName}`;
  let raw = 7;
  for (const char of seed) {
    raw = ((raw * 31) + char.codePointAt(0)) & 0x7fffffff;
  }
  return String(raw % PASSWORD_MODULO).padStart(6, "0");
}

function readAdditionalPlayers() {
  if (!fs.existsSync(additionalPlayersPath)) return {};
  const raw = fs.readFileSync(additionalPlayersPath, "utf8");
  const parsed = JSON.parse(raw);
  return parsed && typeof parsed === "object" ? parsed : {};
}

function uniqueSortedNames(names) {
  return [...new Set(names)].sort((a, b) => a.localeCompare(b, "de", { sensitivity: "base" }));
}

function createSnapshot() {
  const { clubs, byCatalogConstant } = parseClubCatalog();
  const hostsByClubKey = parseHostsByClubKey(byCatalogConstant);
  const otisManualPasswords = parsePasswordMapByName("otisProClubPasswordByPlayer");
  const additionalPlayersByClub = readAdditionalPlayers();

  const clubsOut = clubs.map((club) => {
    const hosts = hostsByClubKey[club.key] ?? [];
    const extraPlayers = Array.isArray(additionalPlayersByClub[club.key]) ? additionalPlayersByClub[club.key] : [];

    const basePlayers = club.key === "otis_pro_clubs"
      ? uniqueSortedNames([...Object.keys(otisManualPasswords), ...hosts, ...extraPlayers])
      : uniqueSortedNames([...hosts, ...extraPlayers]);

    const players = basePlayers.map((playerName) => {
      const manualPassword = club.key === "otis_pro_clubs" ? otisManualPasswords[playerName] : null;
      const password = manualPassword ?? generatePasswordFor(playerName, club.key);
      return {
        playerName,
        password,
        isHost: hosts.includes(playerName),
        source: manualPassword ? "manual" : "generated",
      };
    });

    return {
      clubKey: club.key,
      displayName: club.displayName,
      players,
    };
  });

  return {
    generatedAt: new Date().toISOString(),
    notes: [
      "Generated passwords mirror PlayerDirectory.generatePasswordFor(...).",
      "For non-OTIS clubs, entries are generated from host users plus optional local extras.",
      "Add extra players locally in local/dev-password-extra-players.json.",
    ],
    clubs: clubsOut,
  };
}

fs.mkdirSync(path.dirname(outputPath), { recursive: true });
const snapshot = createSnapshot();
fs.writeFileSync(outputPath, `${JSON.stringify(snapshot, null, 2)}\n`, "utf8");

console.log(`Dev password snapshot written: ${outputPath}`);


#!/usr/bin/env node

import fs from "node:fs";
import path from "node:path";

const inputPath = path.resolve(process.cwd(), "local/dev-host-passwords-remote.json");
const outputPath = path.resolve(process.cwd(), "local/dev-host-passwords-remote.csv");

function quoteCsv(value) {
  const raw = String(value ?? "");
  if (raw.includes(",") || raw.includes("\n") || raw.includes("\"")) {
    return `"${raw.replace(/\"/g, '""')}"`;
  }
  return raw;
}

function toRows(snapshot) {
  const rows = [["clubKey", "displayName", "playerName", "password"]];
  const clubs = Array.isArray(snapshot?.clubs) ? snapshot.clubs : [];

  clubs.forEach((club) => {
    const hosts = Array.isArray(club?.hosts) ? club.hosts : [];
    hosts.forEach((host) => {
      rows.push([
        String(club?.clubKey ?? ""),
        String(club?.displayName ?? ""),
        String(host?.playerName ?? ""),
        String(host?.password ?? ""),
      ]);
    });
  });

  return rows;
}

function run() {
  if (!fs.existsSync(inputPath)) {
    console.error(`Input not found: ${inputPath}`);
    console.error("Run npm run dev:host-passwords:remote first.");
    process.exitCode = 1;
    return;
  }

  const snapshot = JSON.parse(fs.readFileSync(inputPath, "utf8"));
  const rows = toRows(snapshot);
  const csv = rows.map((row) => row.map(quoteCsv).join(",")).join("\n") + "\n";

  fs.mkdirSync(path.dirname(outputPath), { recursive: true });
  fs.writeFileSync(outputPath, csv, "utf8");

  console.log(`CSV written: ${outputPath}`);
  console.log(`Rows: ${rows.length - 1}`);
}

run();


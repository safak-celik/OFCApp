import {readdir, readFile} from "node:fs/promises";
import path from "node:path";
import {fileURLToPath} from "node:url";

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const sourceRoot = path.join(projectRoot, "shared/src/commonMain/kotlin/com/example/clubsrating/feature");
const sourceFiles = [];
const violations = [];

async function collectKotlinFiles(directory) {
  const entries = await readdir(directory, {withFileTypes: true});
  for (const entry of entries) {
    const entryPath = path.join(directory, entry.name);
    if (entry.isDirectory()) {
      await collectKotlinFiles(entryPath);
    } else if (entry.isFile() && entry.name.endsWith(".kt")) {
      sourceFiles.push(entryPath);
    }
  }
}

await collectKotlinFiles(sourceRoot);

for (const filePath of sourceFiles) {
  const relativePath = path.relative(sourceRoot, filePath).split(path.sep);
  const [sourceFeature, sourceLayer] = relativePath;
  if (!["data", "domain", "presentation"].includes(sourceLayer)) continue;

  const source = await readFile(filePath, "utf8");
  const imports = source.matchAll(/^\s*import\s+([\w.*]+)(?:\s+as\s+\w+)?\s*$/gm);

  for (const match of imports) {
    const importedPackage = match[1];
    const target = importedPackage.replace(/\.\*$/, "");
    const featureImport = target.match(/^com\.example\.clubsrating\.feature\.([^.]+)\.(data|domain|presentation)(?:\.|$)/);
    const targetLayer = featureImport?.[2];
    let reason;

    if (
      sourceLayer === "presentation" &&
      (targetLayer === "data" || target.startsWith("com.example.clubsrating.data."))
    ) {
      reason = "presentation must depend on domain contracts, not data implementations";
    } else if (
      sourceLayer === "data" &&
      (targetLayer === "presentation" || target.startsWith("com.example.clubsrating.presentation."))
    ) {
      reason = "data must not depend on presentation";
    } else if (
      sourceLayer === "domain" &&
      (
        ["data", "presentation"].includes(targetLayer) ||
        target.startsWith("com.example.clubsrating.data.") ||
        target.startsWith("com.example.clubsrating.presentation.") ||
        /^(androidx\.compose|com\.google\.firebase|dev\.gitlive\.firebase|io\.ktor|com\.russhwolf\.settings)(\.|$)/.test(target)
      )
    ) {
      reason = "domain must not depend on presentation, data, or infrastructure";
    }

    if (reason) {
      const line = source.slice(0, match.index).split("\n").length;
      violations.push(`${path.relative(projectRoot, filePath)}:${line}: ${reason} (${importedPackage})`);
    }
  }
}

if (violations.length > 0) {
  console.error("Layer dependency violations:");
  console.error(violations.join("\n"));
  process.exitCode = 1;
} else {
  console.log(`Layer dependency rules passed (${sourceFiles.length} Kotlin files checked).`);
}

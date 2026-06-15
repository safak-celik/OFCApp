# Remote Host Passwords

This script generates a local snapshot of host passwords from Firebase Remote Config.

## Source Parameters
- `clubs_catalog_json`
- `club_hosts_json`

## Output
- `local/dev-host-passwords-remote.json`

## Prerequisites
Set Firebase Admin credentials via:
- `GOOGLE_APPLICATION_CREDENTIALS=/absolute/path/to/service-account.json`

## Run
```zsh
cd "/Users/sce/AndroidStudioProjects/CTRApp"
npm run dev:host-passwords:remote
```

## When To Run
- After changing `clubs_catalog_json`
- After changing `club_hosts_json`
- Before sharing an updated host password list

You do **not** need this command for the app runtime itself. The app reads Remote Config directly.

## CSV Export
```zsh
cd "/Users/sce/AndroidStudioProjects/CTRApp"
npm run dev:host-passwords:csv
```

Output:
- `local/dev-host-passwords-remote.csv`

## Quick Self-Test (no Firebase access)
```zsh
cd "/Users/sce/AndroidStudioProjects/CTRApp"
node scripts/generate-remote-host-passwords.mjs --self-test
```

## Notes
- Password generation matches `PlayerDirectory.generatePasswordFor(...)`.
- Passwords are deterministic by player name.
- Remote Config contains host names, not passwords; this script computes and exports them.


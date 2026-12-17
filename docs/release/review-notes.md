# Zugang für App-Review (Apple und Google)

## Vor jeder Einreichung
1. `cd functions && npm run review-team -- --apply` ausführen. Das setzt die Review-Mannschaft zurück (Kalender-Events laufen ab, Reviewer verändern oder löschen Dinge).
2. Einmal in der Release-App mit `test1@clubsrating.de` anmelden und Home, Statistiken und Kalender öffnen.
3. Den Text unten einfügen und das Passwort aus `local/review-password.txt` ergänzen. Das Passwort gehört nicht in Git.

## Accounts
- Apple: `test1@clubsrating.de` (Host)
- Google: `test2@clubsrating.de` (Host)
- `test3` bis `test9@clubsrating.de` sind Spieler ohne Host-Rechte.

## Text für App Store Connect (App Review Information → Notes) und Play Console (App access)

```
The app is for amateur e-sports football teams. Signing in is required.

Demo account
Email: test1@clubsrating.de        (Google review: test2@clubsrating.de)
Password: <password>

The account is a host of the demo team "CTR Test FC". No invitation code or
additional setup is needed. Choose "Sign in" on the first screen.

The demo team shows sample match data and player statistics provided by our
backend, so every screen can be reviewed independently of the availability of
the third-party statistics service. Regular teams see live data.

What to try
- Home: team overview and player of the day
- Poll: start a rating round and rate teammates
- Summary: results of finished rating rounds
- Club stats: matches, squad and player statistics
- Calendar: team events, accept or decline
- Lineup: view and edit the formation

Account deletion: Profile > Settings > Delete account. Additional accounts with
the same password are available if needed: test3@clubsrating.de to
test9@clubsrating.de.
```

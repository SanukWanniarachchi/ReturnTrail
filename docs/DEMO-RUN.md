# Running the ReturnTrail demo locally

Tested on 16 Dec 2026 with Java 25, Node 24 and MySQL 8.0 (Windows). Fictional data only. The full path below was clicked through in the browser against the real services, as well as through the API check.

## Quick start (recommended)
Needs Java 21+, Node.js and MySQL running locally. From the repository root, in PowerShell:

```powershell
.\scripts\start-all.ps1 -DbPassword your-mysql-password -Seed
```

That creates the three databases, starts Reports, Matching, Recovery, the AI service (only if `GEMINI_API_KEY` is in `.env`) and the website, then creates the demo students and reports. The first run downloads Maven packages and can take several minutes. Then open http://localhost:5173/login.html.

| Command | What it does |
|---|---|
| `.\scripts\start-all.ps1` | Start everything (leaves already-running services alone). Add `-DbPassword`, `-DbPort` or `-DbUser` if your MySQL differs from root with no password on 3306. |
| `... -Seed` | Also create the demo students and reports |
| `... -Reset -Seed` | **Delete all data** and start with a clean demo. Do this right before recording. |
| `... -Hidden` | No extra windows; logs go to `logs\` |
| `.\scripts\stop-all.ps1` | Stop everything |

If PowerShell refuses to run the script, use `powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1`. The settings live in a git-ignored `.env` file (see `.env.example`); a JWT secret is generated for you.

The manual steps below do the same thing by hand.

## 1. Database
Create three empty schemas on one MySQL server: `findloop_reports`, `findloop_matching`, `findloop_recovery` (the services also create them if missing).
Flyway creates the tables when each service starts.

## 2. Environment variables (same values for all three services)
| Variable | Used by | Value |
|---|---|---|
| `JWT_SECRET` | Reports, Matching, Recovery | Base64 text, for example `openssl rand -base64 48`. **Must be identical in all three.** A plain string makes the services crash at start. |
| `INTERNAL_SERVICE_TOKEN` | Reports, Matching, Recovery, AI service | Any string, **identical in all four**. The AI start script defaults to `demo-internal-token`. |
| `REPORTS_DB_URL`, `REPORTS_DB_USERNAME`, `REPORTS_DB_PASSWORD` | Reports | JDBC URL of `findloop_reports` and your MySQL login |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Matching, Recovery | JDBC URL of that service's own schema and your MySQL login (set per service, the URL differs) |

## 3. Start (one terminal each)
```powershell
cd services/reports;  .\mvnw.cmd spring-boot:run    # port 8081
cd services/matching; .\mvnw.cmd spring-boot:run    # port 8082
cd services/recovery; .\mvnw.cmd spring-boot:run    # port 8083
cd frontend; npm install; npm run dev               # port 5173
```

### AI matching (optional, port 8084)
The Matching service asks a separate AI service how alike two items are (it compares names and descriptions with Google Gemini). **If it is not running, Matching silently falls back to the plain rule score (50 same category, 30 same place, 20 within 24 hours), so the app still works.**

1. Get a free key at https://aistudio.google.com (Get API key).
2. Copy `.env.example` to `.env` in the repository root and put the key after `GEMINI_API_KEY=`. `.env` is git-ignored: never commit it.
3. Start it: `.\scripts\start-ai.ps1` (reads `.env`, prints only the key length, runs on port 8084).
4. Start the three services with `INTERNAL_SERVICE_TOKEN=demo-internal-token` (the same value the script uses).

With the AI on, the item part of the score (up to 50 points) is the AI similarity; place and time stay rules. `SIMILARITY_FLOOR=0.78` and `SIMILARITY_CEILING=0.92` were calibrated on 16 Dec 2026 with real `gemini-embedding-001` scores; the README's 0.25/0.80 scored a calculator against earbuds as 100.

## 4. Demo data and self-check
```powershell
node scripts/demo-data.mjs seed      # 3 students, 6 reports, one lost/found pair ready to match
node scripts/demo-data.mjs journey   # runs register -> match -> contact -> handover and checks 25 things
```
Run `journey` before `seed`, or clear the tables afterwards, because the journey leaves two returned test reports behind.

Demo accounts (password is set in `scripts/demo-data.mjs`):
- `10001` Nimal Perera: finder
- `10002` Sara Fernando: owner (lost the black earbuds, Nimal found them)
- `10003` Kasun Silva: other student

Sign in at `http://localhost:5173/login.html`.

## Live demo path
1. Sign in as `10002`, open **Matches**: the black earbuds pair scores 100, and with the AI on the "Wireless earphones" report (different words) scores about 91. **Why it matched** shows the points.
2. Tap "This is mine", add a private detail, send the request. Copy the request ID.
3. Sign in as `10001` in a private window, open **Matches**, click **Are you the finder? Open a request** (it is collapsed), paste the ID, tick both boxes in **Review request**, enter a contact number and submit.
4. As `10001`, click **Confirm handover**, then **Yes, it's returned**. Both reports show Returned.

## Known limits
**Forgot password is future work.** It needs an email server (`MAIL_USERNAME` and `MAIL_APP_PASSWORD`), so the login page has no "Forgot Password?" link. Students change their password from **Profile** while signed in. The backend routes and `ForgotPassword.jsx` are kept for later.

The finder has no request inbox (the ID is passed by hand). AI matching only compares text (name, category, description), not photos, and its first call after a restart takes a few seconds while Gemini embeds the texts.

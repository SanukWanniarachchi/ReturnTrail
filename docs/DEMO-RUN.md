# Running the ReturnTrail demo locally

Tested on 16 Dec 2026 with Java 25, Node 24 and MySQL 8.0 (Windows). Fictional data only. The full path below was clicked through in the browser against the real services, as well as through the API check.

## 1. Database
Create three empty schemas on one MySQL server: `findloop_reports`, `findloop_matching`, `findloop_recovery`.
Flyway creates the tables when each service starts.

## 2. Environment variables (same values for all three services)
| Variable | Used by | Value |
|---|---|---|
| `JWT_SECRET` | Reports, Matching, Recovery | Base64 text, for example `openssl rand -base64 48`. **Must be identical in all three.** A plain string makes the services crash at start. |
| `INTERNAL_SERVICE_TOKEN` | Reports, Matching | Any string, identical in both |
| `REPORTS_DB_URL`, `REPORTS_DB_USERNAME`, `REPORTS_DB_PASSWORD` | Reports | JDBC URL of `findloop_reports` and your MySQL login |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Matching, Recovery | JDBC URL of that service's own schema and your MySQL login (set per service, the URL differs) |

## 3. Start (one terminal each)
```powershell
cd services/reports;  .\mvnw.cmd spring-boot:run    # port 8081
cd services/matching; .\mvnw.cmd spring-boot:run    # port 8082
cd services/recovery; .\mvnw.cmd spring-boot:run    # port 8083
cd frontend; npm install; npm run dev               # port 5173
```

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
1. Sign in as `10002`, open **Matches**: the black earbuds pair scores 100.
2. Tap "This is mine", add a private detail, send the request. Copy the request ID.
3. Sign in as `10001` in a private window, open **Matches**, click **Are you the finder? Open a request** (it is collapsed), paste the ID, tick both boxes in **Review request**, enter a contact number and submit.
4. As `10001`, click **Confirm handover**, then **Yes, it's returned**. Both reports show Returned.

## Known limits
The finder has no request inbox (the ID is passed by hand), Profile editing has no backend endpoint, and the AI matching service is not connected.

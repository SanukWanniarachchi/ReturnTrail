# What to put in the first commits

The [master README](../README.md) defines the features, routes, field names, and service boundaries. This guide turns that plan into a first pull request for the shared setup and a first small commit for each of the nine teammates. The filenames below describe the shared skeleton. The [README setup section](../README.md#run-the-demo-skeleton-locally) lists the commands.

## Merge one shared setup PR first

**Backend 1 coordinates the `release/demo` branch for the shared skeleton.** Backend 3 checks Matching, Backend 4 checks Recovery, and Frontend 2 prepares the common React shell. Keep this PR small enough for another teammate to clone and run.

| Area | Files to put in the setup PR | First check |
|---|---|---|
| Project root | `README.md`, `docs/`, and `.gitignore`. Record the team's JDK and Node.js requirements, the planned MySQL Server setup, and the steps for starting each app. Ignore local credentials, build output, and dependency folders. | A teammate can find the agreed commands and knows which tools to install. |
| Frontend | `frontend/package.json`, `package-lock.json`, `index.html`, `vite.config.js`, `src/main.jsx`, and `src/App.jsx`. Put the shared router or navigation shell in `App.jsx` and use simple placeholders for `/` and `/login`. | The React shell opens on port `5173`. Both placeholder routes load. |
| Backend | In each of `services/reports/`, `services/matching/`, and `services/recovery/`, commit `pom.xml`, the Maven Wrapper files (`mvnw`, `mvnw.cmd`, and `.mvn/wrapper/`), a Spring Boot application class, and `src/main/resources/application.yml`. Start with the web and test dependencies. | Reports starts on `8081`, Matching on `8082`, and Recovery on `8083`. The empty shells can start before MySQL Server is configured. |
| Database setup | Record the proposed MySQL Server database names and document local provisioning when persistence is added. The database members agree on migration numbers with each service owner. | Everyone can identify which service database and migration directory they own. |

Use these packages for the initial application classes and their feature code:

| Service | Package | Application class |
|---|---|---|
| Reports | `lk.nsbm.lostfound.reports` | `ReportsApplication.java` |
| Matching | `lk.nsbm.lostfound.matching` | `MatchingApplication.java` |
| Recovery | `lk.nsbm.lostfound.recovery` | `RecoveryApplication.java` |

Each application class lives under `src/main/java/` in its package directory. Add JPA, MySQL Connector/J (`com.mysql:mysql-connector-j`), Flyway with its MySQL module (`org.flywaydb:flyway-mysql`), and database configuration in the first PR for a service that needs persistence. Coordinate that PR with the database owner so it runs against their migrations. Before the setup merges, frontend members can design screens, backend members can write down expected API behavior, and database members can draft their migration and review columns with the service owners.

## Make the first feature commit small

Branch from the shared skeleton once it lands on `main`. Start with the file or small set below. Add your next layer after you can show the first behavior works.

### Frontend

Both frontend members work inside `frontend/`. Coordinate edits to the shared `App.jsx` and Vite proxy with Frontend 2 so page work can merge independently.

| Member and branch | First files | What the first commit should show |
|---|---|---|
| **Frontend 2 · Homepage** · `feat/frontend/homepage` | `src/pages/HomePage.jsx`, `src/pages/HomePage.css` if needed, and `src/fixtures/sampleReports.js`. | Render the campus feed using the README's sample response fields, with **I lost something** and **I found something** visible. Connect the feed to `GET /api/reports` once the endpoint works. |
| **Frontend 1 · Login** · `feat/frontend/login-page` | `src/pages/LoginPage.jsx` and `src/pages/LoginPage.css` if needed. | Render an accessible `studentId` and `password` form with a submit handler and a visible error state. Wire `POST /api/auth/login` next. Registration and the report forms follow in their own commits. |

From `frontend/` on Windows, run `npm ci`, then `npm run dev` to check the page and `npm run build` before opening the PR. Keep sample data fictional and use the same JSON names as the real API.

### Backend

The directories in this table are relative to `services/`. Within each service, put Java files in `src/main/java/` under its package and tests in the matching package under `src/test/java/`.

| Member and branch | First files | What the first commit should show |
|---|---|---|
| **Backend 1 · Authentication** · `feat/backend/auth-api` | `reports/`, in the `auth` subpackage, add `LoginRequest.java`, `AuthController.java`, and `AuthControllerTest.java`. | The login route accepts the agreed request fields and handles an invalid request. Use a test double for the auth service while implementing password verification and token issuance. |
| **Backend 2 · Reports** · `feat/backend/reports-api` | `reports/`, in the `report` subpackage, add `CreateReportRequest.java`, `ReportsController.java`, and `ReportsControllerTest.java`. | The report route accepts the agreed fields and rejects invalid input, including a found report with the wrong number of photos. Connect photo storage and persistence with Database 1 in the next commit. |
| **Backend 3 · Matching** · `feat/backend/matching-service` | `matching/`, in the `scoring` subpackage, add `MatchScorer.java` and `MatchScorerTest.java`, plus a small input type if needed. | Test the agreed category, location, and time rules on two fictional reports. For example, a shared category and location with times more than 24 hours apart scores 80. Add the Reports client after the scorer works. |
| **Backend 4 · Contact and consent** · `feat/backend/recovery-contact` | `recovery/`, in the `contact` subpackage, add `ContactRequestService.java` and `ContactRequestServiceTest.java`. | Test that only the lost report owner can request contact. Agree with Backend 5 and Database 2 on shared recovery states. Backend 4 owns the first shared `RecoveryStatus.java` change. |
| **Backend 5 · Handover** · `feat/backend/recovery-handover` | `recovery/`, in the `handover` subpackage, add `HandoverService.java` and `HandoverServiceTest.java`. | Test that handover requires the finder and a verified recovery. Agree on the closure call with Backend 2. Use a test double for the Reports client first, then test both services together and retry the same confirmation. |

If two branches need a common type, agree who will add it and work on separate files in the meantime. From your service folder on Windows, run `.\mvnw.cmd test` to check your work and `.\mvnw.cmd spring-boot:run` to start the configured service locally.

### Database

Put migrations inside the service that owns the tables, in `services/<service>/src/main/resources/db/migration/`. Migration numbering runs separately in each service. The database owners coordinate the SQL with the backend owners who map it in Java.

| Member and branch | First files | What the first commit should show |
|---|---|---|
| **Database 1 · Accounts, reports, and photos** · `feat/database/reports-schema` | In Reports, start with `V1__create_users.sql`. Follow with `V2__create_reports_and_photos.sql` after agreeing the report and photo fields. | The first migration creates `users` with a unique `student_id`. The second introduces `reports` and `report_photos` with the agreed references. Verify the migrations on a fresh `findloop_reports` database. |
| **Database 2 · Matching and recovery** · `feat/database/matching-recovery-schema` | Start with Matching's `V1__create_matches.sql`. Add Recovery's `V1__create_recovery_requests.sql` in that service's migration directory. | Matching enforces one row per lost and found pair. Recovery enforces one request per match. Verify the two migrations independently on fresh databases. |

Write migration scripts using MySQL syntax and apply them with Flyway for repeatable local setup. Use MySQL Workbench to inspect the test database and run queries by hand. Keep demo data separate from the schema migrations and use fictional accounts. Keep agreed table and column names aligned with the README. Once a migration has been shared and applied, make any correction in a new migration.

## Before pushing your first commit

1. Start from the latest `main`, then create the branch listed for your role. If two teammates are changing a common file, agree which PR will introduce that change.
2. Run the check for your role. Review `git status` and `git diff --staged` to see what you are committing. Use a message that names the result, such as `Add campus feed with sample reports` or `Create users migration`.
3. Push your branch and open a draft PR to `main`. Write what works, how you checked it, and which teammate or PR you depend on. When the dependency merges, test against the real API or database before asking for final review.

The first shared milestone is one student signing in, submitting a found report with photos, and finding it in the homepage feed after refreshing. The [branching guide](02-branching-and-team-ownership.md) has the next integration steps.

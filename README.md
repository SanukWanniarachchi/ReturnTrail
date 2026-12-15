# NSBM Campus Lost and Found Project

This app helps NSBM students report lost and found items, discover possible matches, and arrange a handover. This README is the master specification for the two-week coursework build. It contains the shared decisions and enough project context to brief a teammate or an AI assistant using this file alone.

**App name:** The demo shell uses ReturnTrail. The `findloop_` database names are technical identifiers for the proposed setup.

**Status:** Proposed baseline for team and supervisor review. Once the demo skeleton is merged, use the copy on `main` as the source of truth. The route names, payloads, table names, and statuses below are the starting contract. Update this README and notify affected owners when the team agrees on a change.

[First demo](#what-were-building) · [Shared contract](#shared-contract) · [Nine roles](#find-your-role-and-start-here) · [First-commit guide](docs/04-first-commits.md) · [Copyable AI prompt](#brief-an-ai-assistant)

[Open the design prototype](https://nsbm-lost-and-found.automata24435.chatgpt.site/)

## Run the demo skeleton locally

Use JDK 21 or 25 and Node.js 22.12+ or 24 LTS with npm. The Maven Wrapper manages Maven. MySQL Server is needed when running database-backed features.

From the repository root, open one terminal for each row and run the commands in order.

| App | Commands | Local address |
|---|---|---|
| React frontend | `cd frontend`, `npm ci`, `npm run dev` | [Home](http://localhost:5173/) and [Sign in](http://localhost:5173/login) |
| Reports | `cd services/reports`, `.\mvnw.cmd spring-boot:run` | `http://localhost:8081` |
| Matching | `cd services/matching`, `.\mvnw.cmd spring-boot:run` | `http://localhost:8082` |
| Recovery | `cd services/recovery`, `.\mvnw.cmd spring-boot:run` | `http://localhost:8083` |

On macOS and Linux, use `sh mvnw spring-boot:run` in each service folder. Check the Spring Boot logs for the assigned port and the application startup message. The backend URLs return HTTP 404 until feature branches add API endpoints.

## What we're building

The app gives NSBM students a way to report a personal item they lost or found and connect a possible owner with the finder. A student registers, signs in, and lands on a homepage with two primary actions. The campus feed, search and filters, and My Reports support those actions.

- **I lost something.** Enter the item name and category, where it was last seen, the approximate date and time, and a brief description. Attach an existing photo if one is available, then submit the lost report.
- **I found something.** Enter the item name and category, where it was found, the approximate date and time, and a brief description. Upload two or three clear photos from different angles that together show the whole item, then submit the found report.

The matching algorithm compares lost reports with found reports and ranks possible matches. The score shows how closely the details align. Students review the suggestion and verify ownership before arranging a handover. Submitting a report and requesting contact on a match are two separate actions.

For the first integration check, use a demo account to submit found earbuds and confirm the report appears in the campus feed after refresh. For the coursework demo, start from registration. A second student reports those earbuds lost, reviews a possible match, requests contact, and verifies ownership with the finder. The finder confirms handover so both reports can be marked returned.

| Scope | Features |
|---|---|
| First integration | Sign-in with demo accounts, a saved found report with photos, and the campus feed. |
| Core coursework scope | Registration and sign-in, lost and found reporting with the photo rules above, search and filters, My Reports, ranked possible matches, contact requests, ownership checking, consent to share contact details, and return status. |
| Confirm with the team and supervisor | AI-assisted or image-based matching, missing-item posters, priority scoring, campus-group sharing, and PWA offline access. |

Confirm the scope and service split with the supervisor before implementation. The assessment brief calls for at least three independent Spring Boot microservices that communicate through REST.

## Stack and architecture

| Layer | Stack | Responsibility |
|---|---|---|
| Frontend | React, JavaScript, Vite, HTML and CSS | Build the screens, send REST requests, and show loading, empty, success, and error states. |
| Backend | Java, Spring Boot, Maven, Spring Security, Spring Data JPA | Authenticate users, validate input, apply business rules, and return JSON. Each service has controller, service, and repository layers. |
| Database | MySQL Server with Flyway migrations | Store accounts, reports, matches, and recovery records in databases owned by their respective services. |
| Team workflow | Git, GitHub pull requests, Postman or Swagger for API checks | Review changes and test handoffs on a shared `main` branch. |

The browser calls the Spring Boot APIs. Each service reads and writes its own database. The proposed local setup uses one MySQL Server instance with a separate database for each service.

Write migrations using MySQL syntax. Flyway applies the versioned migration scripts committed with each service. Use MySQL Workbench to connect to MySQL Server, inspect tables, and run queries during development.

- **Reports** owns registration, sign-in, lost and found reports and their photos, the campus feed, and My Reports. It exposes report data and authorized status updates to the other services.
- **Matching** calls Reports to find opposite-type reports, ranks them, and returns candidate matches.
- **Recovery** checks the selected match through Matching and requests report closure through Reports after handover.

[Read the integration guide and architecture diagram](docs/01-application-integration.md)

### Proposed repository layout

| Directory | Local port | Database | Responsible members |
|---|---|---|---|
| `frontend/` | `5173` | — | Frontend 1 and 2 |
| `services/reports/` | `8081` | `findloop_reports` | Backend 1 and 2, Database 1 |
| `services/matching/` | `8082` | `findloop_matching` | Backend 3, Database 2 |
| `services/recovery/` | `8083` | `findloop_recovery` | Backend 4 and 5, Database 2 |

The browser uses relative `/api/...` URLs. Configure the Vite development proxy once so `/api/auth` and `/api/reports` go to Reports, `/api/matches` goes to Matching, and `/api/recoveries` goes to Recovery. Route `/internal/...` between services only. Keep database credentials, signing keys, and internal service credentials in local configuration.

## Shared contract

### Names and common types

- Use `camelCase` for Java fields, JSON properties, and JavaScript variables. Use `PascalCase` for Java classes and React components, and `snake_case` for MySQL tables and columns.
- Use `id` for a record's own ID and a qualified name in references, such as `reportId`, `lostReportId`, `foundReportId`, `matchId`, or `recoveryId`. IDs are server-generated UUID strings in JSON and `CHAR(36)` in MySQL. Treat `studentId` as a string.
- Use `reportType` with `LOST` or `FOUND`. Use `category` with `ELECTRONICS`, `STUDENT_ID`, `CLOTHING`, `PERSONAL_ITEMS`, or `OTHER`. Use `status` with `OPEN` or `RETURNED` for a report. Recovery has its own status values below.
- Send date and time fields as ISO 8601 strings with an offset. Normalize to UTC in storage. A campus-form time entered in Sri Lanka should reach the API with the correct offset.
- Use plural resource names in URLs. List endpoints return JSON arrays, including `[]` for empty results. The starter feed searches item name or campus location with `q`, filters using `reportType`, and lists newest submissions first.

### Public endpoints

Public in this table means callable from the frontend. Protected endpoints require a signed-in student.

| Owner | Endpoint | Request and result |
|---|---|---|
| Backend 1 | `POST /api/auth/register` | Accepts `studentId`, `displayName`, and `password`, all strings. Returns `201` with `id` and `displayName`. A duplicate student ID returns `409`. The frontend then opens the sign-in screen. |
| Backend 1 | `POST /api/auth/login` | Accepts `studentId` and `password`, both strings. Returns `200` with `accessToken`, `tokenType: "Bearer"`, and `user` containing `id` and `displayName`. Invalid credentials return `401`. |
| Backend 2 | `POST /api/reports/photos` | Protected. Accepts one image per multipart request in the `file` field. Returns `201` with `photoId`. The form sends those IDs with the report. |
| Backend 2 | `POST /api/reports` | Protected. Accepts the report fields below. Returns `201` with the saved report summary and assigns ownership from the signed-in account. |
| Backend 2 | `GET /api/reports` | Returns `200` with public report summaries. Accepts optional `reportType` and `q`. Omitting `reportType` returns both types. |
| Backend 2 | `GET /api/reports/{reportId}` | Returns `200` with a public report summary, its `description`, and a `photos` array whose entries contain `id` and a viewable `url`, or `404`. |
| Backend 2 | `GET /api/reports/mine` | Protected. Returns `200` with the signed-in student's report summaries. |
| Backend 3 | `GET /api/matches?reportId={reportId}` | Protected. The requester must own the source report. Returns ranked suggestions with `id`, `lostReportId`, `foundReportId`, and integer `score` from 0 to 100. |
| Backend 4 | `POST /api/recoveries` | Protected. The lost report owner sends `matchId` and a private `ownershipDetail` for the finder to review. Returns `201` with a recovery summary. A duplicate request for the same match returns `409`. |
| Backend 4 | `GET /api/recoveries/{recoveryId}` | Protected. Only the two report owners can read the request. Returns `id`, `matchId`, `status`, and `contactShared`. Include the ownership detail for the finder and shared contact for the requester only when its access rules allow it. |
| Backend 4 | `PATCH /api/recoveries/{recoveryId}/review` | Protected. The finder sends boolean `ownershipVerified` and `shareContact`, plus `contactNumber` when opting in. Returns the updated recovery summary. |
| Backend 5 | `POST /api/recoveries/{recoveryId}/handover` | Protected. The finder confirms handover after verification. Returns `200` with the recovery summary after Reports closes the two linked reports. A repeat for the same completed recovery returns the same result. |

The proposed sign-in mechanism is a short-lived signed bearer token issued by Reports. Backend 1 coordinates the signing and verification configuration with Backend 3, 4, and 5. Services derive the current account ID from the verified token. A self-entered NSBM ID does not verify enrolment. Passwords are stored as hashes.

### Report example

Send the six required text and date fields plus `photoIds` to `POST /api/reports`. For `LOST`, use an empty array when a prior photo is unavailable. For `FOUND`, require two or three distinct photo IDs. The backend checks image type on upload and checks the count and ownership when saving the report. Keep descriptions and photos suitable for other students to view. Private ownership details go through the recovery flow.

```json
{
  "itemName": "Black earbuds",
  "reportType": "FOUND",
  "category": "ELECTRONICS",
  "campusLocation": "Student Centre",
  "occurredAt": "2026-11-30T13:30:00+05:30",
  "description": "Found near the entrance.",
  "photoIds": [
    "2729c1fa-2629-4245-ae83-2de39f12017a",
    "3cea7e63-92cd-4507-9887-710973a7d179"
  ]
}
```

A saved report summary and a feed entry have the same shape. My Reports uses this shape too.

```json
{
  "id": "72656337-1235-4e1e-8952-834a62aaa798",
  "itemName": "Black earbuds",
  "reportType": "FOUND",
  "category": "ELECTRONICS",
  "campusLocation": "Student Centre",
  "occurredAt": "2026-11-30T08:00:00Z",
  "status": "OPEN"
}
```

### Service handoffs and recovery states

| Caller → owner | Internal endpoint | What crosses the boundary |
|---|---|---|
| Matching → Reports | `GET /internal/reports/{reportId}/matching-context` | Returns `source` and `candidates`. Each entry contains the report summary fields, `description` (used by AI matching) and `ownerId`. Candidates are open reports of the opposite type from another account. |
| Recovery → Matching | `GET /internal/matches/{matchId}` | Returns `id`, both report IDs, and `lostOwnerId` and `foundOwnerId` so Recovery can authorize requests. |
| Recovery → Reports | `POST /internal/reports/return` | Accepts `recoveryId`, `lostReportId`, and `foundReportId`. Returns `204` after both reports close in one transaction. Retrying the same successful request returns `204`. A different recovery trying to close an already returned report gets `409`. |

Protect internal routes with service authentication. Reports and Matching own the records they return. Recovery keeps the linked IDs and the two participant IDs it needs to authorize the request.

Matching uses a simple baseline the team can test with fictional data. Give 50 points for the same category, 30 for the same campus location after trimming and ignoring case, and 20 if the recorded times are within 24 hours of each other. Return candidates scoring at least 50, ordered by score descending, then by match ID for ties. Return an empty list for a returned source report. Show results as possible matches with a similarity score such as `80/100`. That score measures agreement between report details. Photos help students visually review possible matches.

Recovery starts at `REQUESTED`. The finder reviews the private detail and sets the result to `VERIFIED` or `DECLINED`. Sharing a contact number requires verification and explicit opt-in. Only a `VERIFIED` request can move to `RETURNED`, after Reports confirms that both reports closed. If the Reports call fails temporarily, keep the recovery verified and allow the finder to retry. Keep contact details and ownership clues out of public report data and posters.

### Shared errors

Use this shape for API errors. Send an empty `fieldErrors` object when the error is unrelated to a form field.

```json
{
  "code": "VALIDATION_ERROR",
  "message": "Check the highlighted fields.",
  "fieldErrors": {
    "itemName": "Item name is required."
  }
}
```

Use `400` for validation, `401` for missing or invalid authentication, `403` for an authenticated user without access, `404` for a missing record, `409` for conflicting state or a duplicate recovery, and `503` for a temporarily unavailable required service. Keep stack traces and secrets out of client responses.

### Data ownership and migration handoff

| Database | Initial tables | Ownership rules |
|---|---|---|
| `findloop_reports` | `users`, `reports`, `report_photos` | Unique `student_id` on users. A report stores its owner, the six text and date fields, status, creation time, and a nullable return reference. Each photo stores its uploader ID and storage reference, then links to the report when it is submitted. |
| `findloop_matching` | `matches` | Store `lost_report_id`, `found_report_id`, and `score`. Each lost and found pair is unique. Preserve its match ID if the pair is ranked again. |
| `findloop_recovery` | `recovery_requests` | Store unique `match_id`, the two report and owner IDs, `ownership_detail`, `status`, `contact_shared`, and a nullable `contact_number`. |

Define only foreign keys within a service database. IDs from other services are references resolved through REST. Keep SQL migrations in each service's `src/main/resources/db/migration/` folder. Database 1 coordinates Reports migration numbers. Database 2 coordinates Matching and Recovery migration numbers independently. Use a new migration to correct an already shared schema.

## Find your role and start here

The role labels can be replaced with names at kickoff. The table assigns each person a first task, a teammate to coordinate with, and a result they can demonstrate.

| Member | Starter branch | First task and handoff | First check |
|---|---|---|---|
| **Frontend 2 · Homepage designer** | `feat/frontend/homepage` | Build the homepage and campus feed from the prototype with sample reports. Agree on feed fields and filters with Backend 2, then connect the real endpoint. Coordinate the hero buttons with Frontend 1. | A saved report appears after refresh and can be found using search and the Found filter. |
| **Frontend 1 · Login designer** | `feat/frontend/login-page` | Build sign-in first, then registration with Backend 1. As a follow-up, build the lost and found forms with Backend 2, including photo selection and upload. | A newly registered student can sign in. An invalid login shows an error. |
| **Backend 1 · Authentication** | `feat/backend/auth-api` | Build the account module within Reports. Agree on the account schema with Database 1 and the login and registration contracts with Frontend 1. | An account can register and sign in. Duplicate student IDs and invalid credentials are rejected. |
| **Backend 2 · Reports** | `feat/backend/reports-api` | Agree on the report and photo models with Database 1 and the JSON fields with both frontend members. Build upload, report creation, and the campus feed first. | A found report with two or three photos is saved and returned by search. Too few or too many photos are rejected. |
| **Backend 3 · Matching** | `feat/backend/matching-service` | Agree on the candidate lookup with Backend 2 and persistence with Database 2. Start by ranking the demo reports by category, location, and time. | A matching demo pair ranks above unrelated reports, and an empty candidate list is handled. |
| **Backend 4 · Contact and consent** | `feat/backend/recovery-contact` | Work with Backend 5 and Database 2 on Recovery states. Build the contact request, ownership check, and consent flow. | The finder can review a request. Private contact details stay hidden until the finder gives explicit consent. |
| **Backend 5 · Handover** | `feat/backend/recovery-handover` | Agree on handover states with Backend 4 and the report closure endpoint with Backend 2. Implement confirmation for the linked reports. | Completing the handover marks both reports returned. Repeating the confirmation leaves the same result. |
| **Database 1 · Accounts and reports** | `feat/database/reports-schema` | Agree on account and report fields with Backend 1 and 2. Write the initial migrations and fictional demo records. | A fresh Reports schema can be created and used by the login and report APIs. |
| **Database 2 · Matching and recovery** | `feat/database/matching-recovery-schema` | Agree on match, request, and handover fields with Backend 3, 4, and 5. Write separate migrations for the two schemas. | Both services start against fresh schemas and can save their demo records. |

[Read the branching guide](docs/02-branching-and-team-ownership.md)

For future AI-assisted matching, start a separate feature branch from `main` after the rule-based flow works. An existing team member can own it, with Backend 3 reviewing changes if someone else takes it. [Future AI matching workflow](docs/02-branching-and-team-ownership.md#future-ai-matching)

## Backend starter path

Start with a single route that can be tested independently. Trace it from the controller to the service and then the repository or REST client. A controller reads HTTP input and returns an HTTP response. A service owns validation and business decisions. A repository handles data from that service's own schema.

Use the committed project skeleton for the service you're assigned. In Postman or Swagger, send the example request and check the response before connecting another service or screen. When a teammate's dependency is still in progress, use a fictional response with the exact fields above for local testing, then repeat the test against the real dependency before merging.

| Owner | Work in this order | Use these checks before asking the next owner to connect |
|---|---|---|
| Backend 1 | Read the demo user by `studentId` → verify the password hash → issue the token → add registration with hashed passwords → agree on identity verification with the other services. | Valid login works, invalid login returns `401`, duplicate registration returns `409`, and a protected request rejects an invalid token. |
| Backend 2 | Define report and photo fields with Database 1 → upload and attach photos to a found report → implement feed filters → add the internal handoffs. | Create and read use the same summary shape. A lost report accepts no photo. A found report accepts two or three. Photos from another account are rejected. Check atomic closure and retry with Backend 5. |
| Backend 3 | Test scoring with two fictional reports → call Reports for the candidate list → save or update the pairs → return ranked results. | A known match ranks first, no candidates returns `[]`, returned source reports produce no new suggestions, and reranking preserves an existing pair's ID. |
| Backend 4 | Agree on the Recovery fields with Database 2 and Backend 5 → look up the match → create a request → add read and review permissions. | Only the lost report owner creates the request and only the finder reviews it. A different student cannot read it. Verification can succeed without sharing contact. |
| Backend 5 | Check the caller and verified state → call Reports with the stored report IDs and recovery ID → persist the returned status. | Confirmation from the wrong account is rejected. On a temporary Reports failure, retry completes the same recovery without closing unrelated reports. |

## One standard for all nine members

**Start from the shared contract.** Begin with `POST /api/auth/login`, `POST /api/reports`, and `GET /api/reports`. React and Java use `itemName` while MySQL stores `item_name`. The backend handles that mapping. Use the same fictional sample data when testing the homepage and form. [Homepage and login walkthrough](docs/03-homepage-and-login.md)

**Make database changes repeatable.** Commit migrations with the owning service. Coordinate migration order with the database owner. Agree on the fields used for search and matching before branching off related tasks. Use fictional demo data and local configuration for credentials.

**Build on short feature branches.** Start from the latest `main`, commit under your own GitHub account, and open a draft pull request when there is something to review. Describe what changed, which contracts or migrations it touches, how you tested it, and what another teammate needs before integrating it. Have a teammate who uses that work review it, then merge into `main`.

**Check behavior from the caller's side.** Frontend members verify the result on screen. Backend members exercise a valid and invalid API request. Database members run migrations on a fresh local schema. Keep private contact details and ownership clues out of the public API responses and posters.

## Brief an AI assistant

Upload the latest README from `main`. Include your exact role and starter branch and, when available, the relevant files or a diff from your branch. This assignment permits AI-assisted planning, architecture guidance, code review, and testing support. Write the submitted implementation yourselves and declare AI use as required by the assessment brief.

```text
This README is our team's master specification for the NSBM campus lost and found app.
The demo shell uses ReturnTrail. Use the descriptive project title in your guidance.
My role is [role from the table] and my branch is [feat/team/task].
My current task is [one first task or current blocker].

Act as a tutor and reviewer. Explain what my part does in the end-to-end
flow. Give me an ordered plan and the first small behavior I should test.
List which teammate I depend on and the exact fields or routes we share.
If I attach files, compare my draft with the README and show mismatches.
Use the exact service, route, JSON, status, and table names in the README.
If the spec is unclear or the code differs, flag the decision for the team.
Keep the plan inside my assigned scope. I will write the submitted code.
```

Use the same revision of this file across the team. An AI answer can help a member plan, but agreement is checked in the shared repository. Review changes against the contract and run the agreed API and end-to-end checks before merging.

## Two-week delivery plan

| When | Team checkpoint |
|---|---|
| **Kickoff** | Confirm the scope and service split with the supervisor, fill in the nine owners, and agree on the first API examples. Record the chosen JDK, Node.js and MySQL Server versions and the local setup commands in the repo once the project skeleton runs. |
| **Days 1–3** | Design login and homepage in parallel. Set up the Reports schema and APIs, then connect sign-in with a demo account, photo upload, found reporting, and the feed. Check that a saved report survives refresh. |
| **Days 4–7** | Finish registration, lost reporting, My Reports, and filters. Connect Matching to Reports and verify a known lost and found pair. |
| **Days 8–10** | Connect contact requests, consent, and handover. Run the recovery flow as two different students and confirm the linked reports close correctly. |
| **Days 11–14** | Run the app from a fresh setup, fix integration issues, and tag the commit used for the coursework demo. Prepare the report and recording. |

[See the login-to-homepage handoff](docs/03-homepage-and-login.md)

# Branches and responsibilities for nine team members

Use one shared GitHub repository. Start each task from `main`, open a pull request back into `main`, and ask a teammate to review it. Use `main` for integration. Create new short-lived branches for follow-up work after the starter branches merge.

```mermaid
flowchart LR
    MAIN["main"]
    MAIN --> FE1["Frontend 2 · Homepage"]
    MAIN --> FE2["Frontend 1 · Login"]
    MAIN --> BE1["Backend 1 · Authentication"]
    MAIN --> BE2["Backend 2 · Reports API"]
    MAIN --> BE3["Backend 3 · Matching"]
    MAIN --> BE4["Backend 4 · Contact and consent"]
    MAIN --> BE5["Backend 5 · Handover"]
    MAIN --> DB1["Database 1 · Accounts and reports"]
    MAIN --> DB2["Database 2 · Matching and recovery"]
```

Each branch below opens a pull request into `main`. The role labels can be replaced with teammate names at kickoff.

| Member | Starter branch | Owns and demos | Coordinates with |
|---|---|---|---|
| **Frontend 2 · Homepage designer** | `feat/frontend/homepage` | Builds the homepage from the prototype, including the hero, campus feed, search and filters. Connects the feed to the Reports API and wires its buttons to the reporting route. | Backend 2 and Frontend 1 |
| **Frontend 1 · Login designer** | `feat/frontend/login-page` | Designs login and connects it to the API. Builds registration next, then the lost and found forms and photo upload UI on `feat/frontend/report-forms`. | Backend 1 for login and registration. Frontend 2 and Backend 2 for forms. |
| **Backend 1 · Authentication** | `feat/backend/auth-api` | Owns the account module inside Reports. Implements registration, login, password verification, and the agreed authentication mechanism. Coordinates access rules with the other backend owners. | Frontend 1 and Database 1 |
| **Backend 2 · Reports** | `feat/backend/reports-api` | Owns report creation, photo uploads and validation, and the campus feed. Provides My Reports, candidate lookup for Matching, and authorized report closure for Recovery. | Both frontend members, Backend 3 and 5, and Database 1 |
| **Backend 3 · Matching** | `feat/backend/matching-service` | Owns the rule-based algorithm that scores candidates by category, location, and time. Builds candidate lookup, ranking tests, and the results API. | Backend 2 and Database 2 |
| **Backend 4 · Contact and consent** | `feat/backend/recovery-contact` | Owns the Recovery contact flow, ownership check, and consent to share contact details. Defines the Recovery state transitions with Backend 5. | Backend 5, Database 2, and Frontend 2 for the recovery screen |
| **Backend 5 · Handover** | `feat/backend/recovery-handover` | Owns handover confirmation and the REST call that closes the linked reports. Tests retrying confirmation after a service failure. | Backend 2 and 4, and Database 2 |
| **Database 1 · Accounts, reports, and photos** | `feat/database/reports-schema` | Owns migrations for accounts, reports, and photo records, plus constraints, indexes, and fictional demo data. | Backend 1 and 2 |
| **Database 2 · Matching and recovery** | `feat/database/matching-recovery-schema` | Owns separate migrations and constraints for Matching and Recovery. Verifies each service can start against a fresh schema. | Backend 3, 4, and 5 |

Frontend 2 can pick up the match and recovery screens on `feat/frontend/recovery-ui` after the homepage feed works. Posters, priority scoring, and group sharing get their own branches if the team selects them.

## Future AI matching

Once the rule-based flow works on `main`, the team can assign AI-assisted image matching to one existing member on a new, short-lived `feat/backend/ai-image-matching` branch. Backend 3 is the default owner. If another teammate picks it up, Backend 3 reviews the change and the interface it uses. Start with fictional test images, compare results with the rule-based baseline, and keep the rule-based path available when image analysis is unavailable.

## How to work together

1. Agree on the project layout and contract examples on `main`. Assign one owner each for shared frontend routing, the Reports data model, and the Recovery data model before editing those files in parallel.
2. Branch from the latest `main`. Commit under your own GitHub account and open a draft pull request early so the team can see changes as they develop.
3. List the affected screens, endpoints, migrations, and checks in the pull request. Mention any dependency and pull the latest `main` when it merges. Database owners coordinate migration versions within each service.
4. Ask a teammate who consumes the change to review it. Merge once the affected parts build and the agreed behavior has been checked. Delete the merged branch and start the next task from `main`.

## First integration order

1. Agree on the starter routes and field names. Both frontend members can design in parallel with sample responses.
2. Merge the Reports schema and seed data, then the sign-in and report API changes once they work with that schema. Keep the first API PRs small enough to review independently.
3. Connect the login page, reporting form, and homepage feed. Sign in, submit a found report, refresh, and confirm it appears in search.
4. Connect Matching to Reports. Then connect Recovery to Matching and Reports. Demonstrate one item from report through return. Tag the tested version for the coursework demo.

The team project brief proposes a `develop` branch. This guide follows the proposed two-week workflow of pull requests into `main` for integration.

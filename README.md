<p align="center"><img src="frontend/public/logo.svg" alt="ReturnTrail" height="90"></p>

# ReturnTrail

**A lost-and-found web app for NSBM students.** Report something you lost or found on campus, see likely matches, prove ownership safely, and get it back to the right person.

## Who is it for?

NSBM students (and staff) who lose belongings such as chargers, earphones, calculators, ID cards and phones, or who find something and want to return it. Instead of notice boards and group chats, there is one searchable place, and contact details are only shared when the finder agrees.

## Screenshots

| Home and campus feed | Possible matches |
|---|---|
| ![Home page in dark mode](docs/screenshots/home-dark.jpg) | ![Possible matches with scores and reasons](docs/screenshots/matches.jpg) |
| **Report a found item** | **Light mode** |
| ![Report form](docs/screenshots/report-form.jpg) | ![Home page in light mode](docs/screenshots/home-light.jpg) |

## What students can do

- **Report a lost or found item** with category, place, time, description and photos (found items need 2 or 3 photos).
- **Browse and search** the campus feed, and filter by Lost or Found.
- **See possible matches.** Each match gets a score out of 100 from the place (30), the time (20) and how alike the items are (50, judged by an AI service from the name and description), with a plain list of why it matched. If the AI is unavailable, a simple rule takes over.
- **Prove ownership.** The owner sends a private detail only the real owner would know. The finder checks it and decides whether to share a phone number.
- **Hand over.** The finder confirms the handover and both reports become **Returned**.
- **Manage your account** from the Profile screen, with light and dark themes.

## How it works

A React website talks to three independent Spring Boot services over REST. Each service has its own MySQL database and a controller, service and repository structure. An optional AI service improves the ranking.

| Part | Port | Job |
|---|---|---|
| `frontend/` | 5173 | The website (React + Vite) |
| `services/reports/` | 8081 | Accounts, sign-in, profile, reports, photos, the campus feed |
| `services/matching/` | 8082 | Ranks possible matches |
| `services/recovery/` | 8083 | Contact requests, ownership check, consent, handover |
| repository root (`src/`) | 8084 | Optional AI similarity service (Google Gemini, text only) |

**Tech:** Java 21, Spring Boot, Spring Security (JWT), Spring Data JPA, MySQL, Flyway, React, Vite.

## Run it

You need Java 21+, Node.js and MySQL running locally. From the repository root, in PowerShell:

```powershell
.\scripts\start-all.ps1 -DbPassword your-mysql-password -Seed
```

This creates the databases, starts everything and adds demo students and reports. Then open http://localhost:5173/login.html and sign in with a demo account (password `Demo@1234`): **10002** (Sara, lost earbuds), **10001** (Nimal, found earbuds) or **10003** (Kasun). Stop everything with `.\scripts\stop-all.ps1`.

If registration says "Registration failed", the Reports service probably did not start. Check `logs/reports.log` (a wrong MySQL password is the usual cause). More details, settings and the optional AI key are in [docs/DEMO-RUN.md](docs/DEMO-RUN.md).

## Current scope and next steps

Everything above works end to end. Planned next:

- A finder inbox with notifications, so finders are alerted without needing the request ID.
- Photo-based matching (a prototype already exists in the AI service), plus tuning on real campus data.
- Email verification and password reset by email.
- A direct "Take photo" button for phones, tested on real devices.
- Missing-item posters, priority scoring and offline access.

## Team and docs

Built by Group 8 for PUSL2109 Advanced Software Engineering. Each member worked on their own branch (frontend, authentication, reports, matching, AI, recovery, databases); see [docs/02-branching-and-team-ownership.md](docs/02-branching-and-team-ownership.md).

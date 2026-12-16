# ReturnTrail

ReturnTrail is a mobile-friendly lost-and-found web app for NSBM students. It gives students one place to report missing belongings, check what’s been found, and arrange a return.

## What students can do

- **Report a lost or found item** with details like its campus location and photos.
- **Browse campus reports** and search by item name or location.
- **Review possible matches**, verify ownership, and arrange a handover.

## How it works

Three Spring Boot services (plus an optional AI service) behind a React website:

| Part | Port | Job |
|---|---|---|
| `frontend/` | 5173 | The website (React + Vite) |
| `services/reports/` | 8081 | Accounts, sign-in, profile, reports, photos, the campus feed |
| `services/matching/` | 8082 | Ranks possible matches (place and time rules, plus AI item similarity) |
| `services/recovery/` | 8083 | Contact requests, ownership check, consent, handover |
| repository root (`src/`) | 8084 | Optional AI similarity service (Google Gemini, text only). If it is off, matching uses the plain rule score. |

## Run it

You need Java 21+, Node.js and MySQL running locally. From the repository root, in PowerShell:

```powershell
.\scripts\start-all.ps1 -DbPassword your-mysql-password -Seed
```

This creates the databases, starts everything and adds demo students and reports. Then open http://localhost:5173/login.html. Stop it with `.\scripts\stop-all.ps1`. Details, settings, the optional AI key and the demo walkthrough are in [docs/DEMO-RUN.md](docs/DEMO-RUN.md).

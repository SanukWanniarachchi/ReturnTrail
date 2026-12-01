# How the frontend, backend, and database connect

Use the NSBM Lost & Found prototype as the reference for the homepage and reporting experience. The team project connects those screens to Java services so a report submitted from one browser is available to other users.

```mermaid
flowchart LR
    UI["React frontend"] -->|"REST and JSON"| R["Reports service"]
    UI -->|"REST and JSON"| M["Matching service"]
    UI -->|"REST and JSON"| H["Recovery service"]
    M -->|"Read candidate reports"| R
    H -->|"Read the selected match"| M
    H -->|"Close linked reports after handover"| R
    R --> RD[("Reports SQL Server database")]
    M --> MD[("Matching SQL Server database")]
    H --> HD[("Recovery SQL Server database")]
```

## What each layer owns

| Layer | Responsibility | Found-item example |
|---|---|---|
| React frontend | Display screens, send requests, and show loading, empty, success, and error states. | Send the form to the Reports API and refresh the homepage feed after it saves. |
| Java and Spring Boot | Validate requests, enforce access rules, apply business logic, and return JSON. | Validate the report, associate it with the signed-in account, save it, and return its ID and public fields. |
| Microsoft SQL Server | Store records with constraints and indexes. Change the schema through committed migrations. | Store the report in the Reports service database so the feed can retrieve it later. |

Each Spring Boot service has a controller, a service layer, and a repository. The proposed local setup uses one Microsoft SQL Server instance with three separate databases. Each service owns its database and migrations. Service-to-service data exchange goes through REST.

## Proposed service boundaries

| Service | Owns | Calls |
|---|---|---|
| Reports | Registration and sign-in, lost and found reports and their photos, campus feed, search and filters, and My Reports. | Provides report data and authorized report-status updates to other services. |
| Matching | Candidate scoring and ranked suggestions. Start with report category, campus location, and approximate time. | Calls Reports to get opposite-type candidates. |
| Recovery | Contact requests, ownership checks, explicit consent to share contact details, and handover state. | Calls Matching for the selected match and Reports to close the linked reports after handover. |

Account management lives inside the Reports service in this proposed three-service split. The backend team should agree on how the other services verify the signed-in user and enforce permissions. A self-entered student ID identifies an account in the proposed flow. Verified enrolment would require a separate check.

## The contract the team shares

Use the [master README](../README.md#shared-contract) for field names, types, required fields, allowed values, and errors. Update the contract in the same pull request as any agreed API change. See the [Homepage and login integration guide](03-homepage-and-login.md) for the screen handoff.

| Concept | JSON and Java | Microsoft SQL Server | Example |
|---|---|---|---|
| Item name | `itemName` | `item_name` | `"Black earbuds"` |
| Report type | `reportType` | `report_type` | `"LOST"` or `"FOUND"` |
| Campus location | `campusLocation` | `campus_location` | `"Student Centre"` |

Frontend components use the API's JSON names. The Java layer maps them to database columns. API examples and seed data should use fictional accounts and items. Keep contact information and private ownership details out of the public feed and any shareable poster.

Confirm the feature scope and the three service boundaries with the supervisor before implementation. The project proposal includes AI-assisted matching and sharing features. The first integration milestone uses basic matching, and the team can confirm the remaining scope with the supervisor.

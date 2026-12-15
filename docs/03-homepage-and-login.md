# Homepage and login integration guide

The two frontend members can design their pages in parallel. Build both against agreed sample responses, then switch to the real Java APIs when the backend is ready. Agree on shared fonts, colors, form controls, and route names before both pages are styled.

| Screen | Frontend owner | Backend partner | First working result |
|---|---|---|---|
| Homepage `/` | Frontend 2, the homepage designer | Backend 2 | The feed loads real reports and filters them by type or search text. |
| Registration `/register` | Frontend 1, the login designer | Backend 1 | A student creates an account and is sent to the sign-in page. |
| Login `/login` | Frontend 1, the login designer | Backend 1 | Valid credentials open the homepage, and invalid credentials show an error in the form. |
| Reporting `/reports/new` | Frontend 1, after login | Backend 2 | Both report forms save through the same API. The homepage opens each form with its type selected. |

## Starter API contract for team review

Use the [master README contract](../README.md#shared-contract) for the complete request and response shapes.

| Screen action | Request | Expected result |
|---|---|---|
| Register | `POST /api/auth/register` with `studentId`, `displayName`, and `password` | `201` with the new account ID and display name, or `409` for a duplicate student ID. |
| Sign in | `POST /api/auth/login` with `studentId` and `password` | `200` with the bearer token and user summary, or `401` for invalid credentials. |
| Load the campus feed | `GET /api/reports` | `200` with an array of public report summaries. An empty feed returns `[]`. |
| Search and filter | `GET /api/reports?reportType=FOUND&q=earbuds` | `200` with matching reports. Omit `reportType` for All. |
| Upload one image | `POST /api/reports/photos` with the multipart field `file` | `201` with the `photoId` to attach on submission. |
| Submit a report while signed in | `POST /api/reports` with the report fields | `201` with the saved report summary, `400` for invalid fields, or `401` when signed out. |
| Load My Reports while signed in | `GET /api/reports/mine` | `200` with reports for the account identified by the server. |

Example report submission:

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

The saved public summary includes `id`, `itemName`, `reportType`, `category`, `campusLocation`, `occurredAt`, and `status`. An existing photo is optional for a lost report. A found report requires two or three clear photos that show the whole item from different angles.

## Handoff between the two frontend members

1. **Homepage owner:** Build the hero and feed with sample data. Wire the hero buttons to `/reports/new?type=LOST` and `/reports/new?type=FOUND`. Replace the sample feed with the Reports API and handle loading, empty, and error states.
2. **Login owner:** Build the sign-in form with pending and error states. Connect it to Backend 1's API. After a successful login, update the shared signed-in state and open the homepage. For actions that require sign-in, agree on whether to return the user to the form they originally opened.
3. **Together:** Agree on the shared API client and navigation. Only one person should change the shared router or authentication state in a given pull request, with the other reviewing the change.

## Joint acceptance check

- Register a fictional demo student and sign in. Confirm that invalid credentials leave the user on the login page with a clear message.
- From the homepage, open **I found an item**. Check that one photo is rejected and two or three photos can be submitted with a completed report. Check that a lost report can be saved without a photo.
- Refresh the homepage. Confirm the saved report appears and that the **Found** filter and item search can find it.
- Open the campus feed from a separate browser session and confirm the report is visible. Check that My Reports and private recovery data require sign-in and that one student cannot read another student's private information.

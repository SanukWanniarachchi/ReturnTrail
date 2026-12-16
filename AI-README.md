# ReturnTrail AI similarity service

Stateless Spring Boot service. It compares supplied source and candidate items using Gemini embeddings; it does not access a database.

## How matching works, from the user's side

This service is one step in the ReturnTrail flow. Users never call it directly; another ReturnTrail backend calls it.

1. **A user reports an item.** Someone who lost a wallet fills in the report form: item name ("black leather wallet"), category ("PERSONAL_ITEMS") and an optional description ("has a student ID inside"). Someone who found a wallet files a "found" report the same way. The reports are saved by the Reports backend, not by this service.
2. **The backend asks for matches.** When a report needs matching, the calling backend sends this service the new report (the *source*) and up to 50 existing reports to compare it with (the *candidates*), plus the internal service token.
3. **This service checks the request.**
   - Wrong or missing token → `401 UNAUTHORIZED`. Nothing else happens.
   - Missing fields, no candidates, or more than 50 → `400 Bad Request`.
4. **Each item becomes text.** Every item is turned into one block of text:
   ```
   Item: black leather wallet
   Category: PERSONAL_ITEMS
   Description: has a student ID inside
   ```
5. **Gemini turns the text into numbers.** The text is sent to the Gemini embedding model, which returns a list of numbers (a vector) that captures the *meaning* of the text. Items that mean the same thing get similar vectors, even when the words differ ("wallet" vs "billfold"). Vectors are kept in a memory cache, so text that is still in the cache is not sent to Gemini again.
6. **The vectors are compared.** For each candidate, the service measures how close its vector is to the source vector (*cosine similarity*, from -1 to 1, higher = more alike).
7. **The cosine becomes a 0–100 score.** `similarityScore = (cosine - floor) / (ceiling - floor) * 100`, limited to 0–100. A cosine at or below the floor scores 0 (not a match); at or above the ceiling scores 100 (very likely the same item).
8. **Results go back.** The service returns, for each candidate, its `reportId`, the raw `cosine` and the `similarityScore`. The calling backend decides what to show the user, for example "Possible match: 92%".
9. **If Gemini is down**, slow (5 s to connect, 15 s to answer) or returns something unexpected, the service returns `503 AI_UNAVAILABLE`, so the caller can show "matching is temporarily unavailable" instead of wrong results.

**Photos (optional).** Each item may include up to 3 `photos`, each `{"mimeType":"image/png" or "image/jpeg","data":"<base64>"}`, at most 1 MiB. When `GEMINI_VISION_MODEL` is set, Gemini describes each photo in words (for example "a black leather wallet with red stitching"), the description is added to the item text as `Photo: ...`, and that text is embedded like any other. This is an *extra* text for the item, and the score uses the best pair, so a photo can raise a match but never lower it. Descriptions are cached by a hash of the image. When `GEMINI_VISION_MODEL` is not set, photos are accepted but ignored. A bad photo (wrong type, not base64, too big, more than 3) gives `400`; a Gemini failure while describing a photo gives `503 AI_UNAVAILABLE`.

## How the code runs

All classes are in the `lk.nsbm.returntrail.matching` package.

### At startup

`MatchingApplication` starts Spring Boot on port 8084 (set in `application.yml`) and reads every other setting from environment variables. Each class checks its own settings and stops startup with a clear message if one is wrong:

| Class | Checks |
|---|---|
| `config.GeminiConfig` | `GEMINI_API_KEY` and `GEMINI_EMBEDDING_MODEL` are set; `GEMINI_EMBEDDING_DIMENSIONS` is at least 1. |
| `security.InternalTokenFilter` | `INTERNAL_SERVICE_TOKEN` is set. |
| `service.EmbeddingService` | `EMBEDDING_CACHE_SIZE` is at least 1. |
| `service.MatchingService` | `SIMILARITY_FLOOR` and `SIMILARITY_CEILING` are between -1 and 1, and the floor is lower than the ceiling. |

These checks catch a value that is **set but empty or out of range**. A variable that is **missing** behaves differently:

| Missing variable | What happens |
|---|---|
| `INTERNAL_SERVICE_TOKEN`, `SIMILARITY_FLOOR`, `SIMILARITY_CEILING` | Startup fails with `Could not resolve placeholder '<NAME>'`. |
| `GEMINI_EMBEDDING_DIMENSIONS` | Startup fails with `Failed to bind properties under 'gemini.dimensions'`. |
| `EMBEDDING_CACHE_SIZE` | Defaults to `1000`. |
| `GEMINI_API_KEY`, `GEMINI_EMBEDDING_MODEL` | **The service still starts.** Spring passes the text `${GEMINI_API_KEY}` (or `${GEMINI_EMBEDDING_MODEL}`) through as the value, so the check doesn't fire. Every request then fails at Gemini and returns `503 AI_UNAVAILABLE`. |

`GeminiEmbeddingClient` builds one HTTP client for `https://generativelanguage.googleapis.com/v1beta`, with a 5 second connect timeout and a 15 second read timeout.

### For each request

```
POST /api/similarity
   │
   ▼
① InternalTokenFilter ── wrong/missing token ──► 401 {"code":"UNAUTHORIZED"}
   │ token OK
   ▼
② MatchingController ── invalid body ──► 400 Bad Request
   │ body OK
   ▼
③ MatchingService.score()
   │   for the source and for each candidate:
   │      EmbeddingService.get(item)
   │         ├─ text in cache? ──► use cached vector
   │         └─ not cached ──► GeminiEmbeddingClient.embed(text) ──► Gemini
   │                              └─ error / timeout / bad reply ──► AiUnavailableException
   │      cosine(source, candidate) ──► scale() ──► 0–100
   ▼
④ 200 [{"reportId", "cosine", "similarityScore"}, ...]

   AiUnavailableException anywhere ──► ApiExceptionHandler ──► 503 {"code":"AI_UNAVAILABLE"}
```

1. **Token check: `security.InternalTokenFilter`.** Runs on every `/api/...` request before the body is read. It compares the `X-Internal-Service-Token` header with `INTERNAL_SERVICE_TOKEN` using a constant-time comparison, so the token can't be guessed from response timing. If they don't match it returns `401` and stops.
2. **Validation: `controller.MatchingController`.** Spring turns the JSON into a `dto.SimilarityRequest` and checks the annotations on it. `source` is required and `candidates` must hold 1–50 items. In each item, `reportId`, `itemName` and `category` must not be blank; `description` is optional. If any check fails, the response is `400`.
3. **Item → text: `SimilarityRequest.Item.text()`.** Builds the text that is embedded:
   ```
   Item: <itemName>
   Category: <category>
   Description: <description, or empty>
   ```
4. **Text → vector: `service.EmbeddingService`.** Looks the text up in an in-memory LRU cache (up to `EMBEDDING_CACHE_SIZE` entries; the least recently used entry is dropped first). On a miss it calls `GeminiEmbeddingClient.embed()` and caches the result.
5. **Gemini call: `service.GeminiEmbeddingClient`.** Sends `POST /models/{model}:embedContent` with the `x-goog-api-key` header, `taskType: SEMANTIC_SIMILARITY` and `outputDimensionality` set to `GEMINI_EMBEDDING_DIMENSIONS`. It throws `AiUnavailableException` if the call fails, times out, or returns a vector that is missing, empty or the wrong length.
6. **Scoring: `service.MatchingService`.** Gets the source vector once, then for each candidate:
   - computes the **cosine similarity** (`dot product / (length A × length B)`, from -1 to 1);
   - scales it with `scale()`: `similarityScore = clamp((cosine - floor) / (ceiling - floor) × 100, 0, 100)`;
   - returns a `dto.SimilarityResult(reportId, cosine, similarityScore)`.

   If the two vectors have different lengths, it treats that as an AI failure.
7. **Errors: `controller.ApiExceptionHandler`.** Turns any `AiUnavailableException` into `503 {"code":"AI_UNAVAILABLE"}`. The whole request fails, so the caller never gets a partial or wrong list. Vectors fetched before the failure stay in the cache, so a retry calls Gemini only for the rest.

Results come back in the same order as the candidates were sent. The service does not sort them; the Matching microservice ranks them by final score.

## Connecting to the rest of ReturnTrail

This guide is based on the team's current code: Reports on 8081, Matching on 8082, Recovery on 8083, this service on 8084, and the frontend dev server on 5173. Steps marked **(to do)** are not in the code yet.

### Which modules are involved

```
Frontend (React, 5173)
   │  /api/matches/...  (the Vite dev server forwards to 8082)
   ▼
Matching service (8082)
   │ 1. GET  /internal/reports/{id}/matching-context ──► Reports service (8081) ──► Reports MySQL
   │ 2. POST /api/similarity                         ──► AI similarity service (8084, this project) ──► Gemini
   │ 3. combine with priority score, save            ──► Matching MySQL (matching_results)
   ▼
ranked matches back to the frontend
```

| Microservice / module | Port | Role in AI matching |
|---|---|---|
| AI similarity microservice (this project) | 8084 | Scores 1 source against 1–50 candidates and returns a 0–100 `similarityScore` for each. Stores nothing. |
| Matching microservice | 8082 | Gets the reports, calls the AI similarity microservice, combines the result with the priority score and saves it. This is the only module that calls port 8084. |
| Reports microservice | 8081 | Supplies the source report and its open candidates through `/internal/reports/{id}/matching-context`. |
| Matching database module | MySQL | Holds the `matching_results` table. `similarity_score DECIMAL(5,2)` fits the 0–100 score. |
| Frontend module | 5173 | Calls `/api/matches` only. Never calls 8084: the service token would be exposed in the browser. |

### Service handoffs

| Handoff | Data exchanged |
|---|---|
| Matching → Reports | `GET /internal/reports/{id}/matching-context` returns the source report and each candidate with `id`, `itemName`, `reportType`, `category`, `description`, `campusLocation`, `occurredAt`, `status`, and `ownerId`. |

### How the AI microservice communicates without a database

The AI similarity microservice talks to the application over HTTP, not through a database. It works like a calculator: the Matching microservice sends it the data, it sends back the scores, and it keeps nothing.

```
Matching microservice                         AI similarity microservice
        │                                                 │
        │ ① POST /api/similarity                          │
        │   header: X-Internal-Service-Token              │
        │   body:   source report + candidate reports  ─► │
        │                                                 │ ② turns each report into text
        │                                                 │ ③ asks Gemini for embeddings
        │                                                 │ ④ compares them → 0–100 score
        │ ◄─ ⑤ HTTP response:                             │
        │    [{"reportId":"F1","similarityScore":92.7}]   │
        │                                                 │   (keeps nothing)
        ▼
 ⑥ Matching saves the score in MySQL (matching_results)
```

1. **Data comes in with the request.** The AI microservice never looks anything up. The Matching microservice gets the reports from the Reports microservice first and puts the item name, category and description in the request body.
2. **The answer goes back in the response.** The scores come back as JSON in the same HTTP call.
3. **Matching does the saving.** It combines the AI score with the priority score and writes the result to `matching_results`. The frontend reads it through `/api/matches`.

The only thing the AI microservice keeps is an in-memory cache of embeddings, so the same text is not sent to Gemini twice. The cache only speeds things up: it is lost on restart, and nothing depends on it.

### Why the hybrid design is better

ReturnTrail uses a hybrid design. The AI microservice only calculates: it scores how similar the text of two reports is. The Matching microservice owns everything else: it stores the results, adds the rule-based scores (priority, and date and location if used) and falls back to its text-based score when the AI is unavailable. This works better than having the AI microservice store results itself, or using only AI or only rules:

- **Simpler and safer.** The AI microservice needs no database password and cannot change or corrupt report data. Its only secrets are the Gemini API key and the internal service token.
- **One owner per piece of data.** The Reports microservice owns reports and the Matching microservice owns match results. If the AI microservice also wrote to the database, two services would be changing the same data.
- **Easy to replace or restart.** Restarting it, running more copies, or replacing Gemini with another model loses nothing, because no state lives there.
- **Matching keeps working if the AI is down.** The AI microservice returns `503 AI_UNAVAILABLE`, and the Matching microservice falls back to its text-based score, so users still get matches.
- **Each method does what it is good at.** AI understands meaning ("wallet" and "billfold" match), which exact-text rules cannot do. Rules handle dates, locations and priority, which a text-embedding model cannot judge.

### Step 1: Shared secrets

Every internal call uses the header `X-Internal-Service-Token`, but each service reads its own variable:

| Service | Variable it checks | Who must send the same value |
|---|---|---|
| AI similarity (this) | `INTERNAL_SERVICE_TOKEN` | Matching service |
| Reports | `REPORTS_INTERNAL_SERVICE_TOKEN` | Matching service |

So the Matching service needs **both** values. Generate each with `openssl rand -hex 32` (they can be the same or different). Share them in person or through a private channel, and never commit them.

### Step 2: Reports service, add `description` to the matching context (done on this branch)

The updated Reports files are on this branch at their real paths under `services/reports/`, ready to merge with `feat/backend/reports-api`. The team `README.md` (Matching → Reports row of the service handoffs table) should also list `description` when merged. `MatchingContextResponse.Entry` now returns `id, itemName, reportType, category, description, campusLocation, occurredAt, status, ownerId`. Before this change the AI saw only the item name and category. The change:

```java
public record Entry(String id, String itemName, String reportType, String category,
                    String description, String campusLocation, Instant occurredAt,
                    String status, String ownerId) {
    private static Entry from(Report report) {
        return new Entry(report.getId(), report.getItemName(), report.getReportType(),
                report.getCategory(), report.getDescription(), report.getCampusLocation(),
                report.getOccurredAt(), report.getStatus(), report.getOwnerId());
    }
}
```

`InternalReportsControllerTest` and `ReportsApiDatabaseTest` check that `description` is returned.

### Step 3: Matching service, configuration (to do)

`application.properties` sets no `server.port`, so the service starts on 8080 while the frontend proxy sends `/api/matches` to 8082. Add:

```properties
server.port=8082
reports.base-url=http://localhost:8081
reports.token=${REPORTS_INTERNAL_SERVICE_TOKEN}
ai.base-url=http://localhost:8084
ai.token=${INTERNAL_SERVICE_TOKEN}
```

### Step 4: Matching service, call this service (to do)

Add a client that calls `POST /api/similarity` and returns `null` when the AI is unavailable, so the caller can fall back:

```java
@Service
public class AiSimilarityClient {
    private final RestClient http;

    public AiSimilarityClient(@Value("${ai.base-url}") String baseUrl,
                              @Value("${ai.token}") String token) {
        this.http = RestClient.builder().baseUrl(baseUrl)
                .defaultHeader("X-Internal-Service-Token", token).build();
    }

    public record Item(String reportId, String itemName, String category, String description) {}
    public record Result(String reportId, double cosine, double similarityScore) {}

    /** Returns null on 503 AI_UNAVAILABLE, timeouts or any other failure. */
    public List<Result> score(Item source, List<Item> candidates) {
        try {
            return http.post().uri("/api/similarity")
                    .body(Map.of("source", source, "candidates", candidates))
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Result>>() {});
        } catch (RestClientException e) {
            return null;
        }
    }
}
```

Then add a flow to `MatchingService` (for example behind `POST /api/matches/run/{reportId}`):

1. Call `GET {reports.base-url}/internal/reports/{reportId}/matching-context` with the Reports token. Reports returns only `OPEN` candidates of the opposite type (LOST ↔ FOUND) that belong to other users.
2. Map each entry: `id` → `reportId`; `itemName`, `category` and `description` stay the same.
3. Send the candidates in batches of **at most 50**.
4. If the client returns `null`, fall back to the existing `SimilarityScoringService` score, so matching still works when Gemini is down.
5. For each candidate, compute `finalScore = similarityScore × 0.70 + priorityScore × 0.30`, set the match level (HIGH ≥ 80, MEDIUM ≥ 60, LOW ≥ 40, otherwise WEAK), and save it. Keep the existing duplicate-pair check. When the source is a FOUND report, the candidate is the lost report.

Gemini compares text only. A good split is to use `similarityScore` for item name, category and description, and to keep the existing date and location rules alongside it.

Example request from the Matching service:

```http
POST http://localhost:8084/api/similarity
X-Internal-Service-Token: <shared token>
Content-Type: application/json

{"source":{"reportId":"<lost report id>","itemName":"Black earbuds","category":"ELECTRONICS","description":"..."},
 "candidates":[{"reportId":"<found report id>","itemName":"Wireless earphones","category":"ELECTRONICS","description":"..."}]}
```

Response: `[{"reportId":"<found report id>","cosine":0.83,"similarityScore":92.7}]`

| Response from this service | What the Matching service should do |
|---|---|
| `200` with results | Use `similarityScore` (already 0–100). |
| `401 UNAUTHORIZED` | The token is wrong. Fix the configuration; don't retry. |
| `400` | The request is invalid (missing fields, 0 or more than 50 candidates). |
| `503 AI_UNAVAILABLE` | Use the text-based fallback score. |

### Step 5: Database

- No tables are needed for this service; it stores nothing.
- Apply `V1__create_matching_results.sql` to the Matching database before starting the Matching service.
- `report_photos` is not read by this service. To use photos, the Matching service loads each report's photo files from the Reports service and sends them base64-encoded in the request.

### Step 6: Frontend

- Keep calling `/api/matches`; the Vite proxy already forwards it to 8082.
- If the Matching service reports that the AI is down, show a friendly message such as "Matching is temporarily unavailable".

### Step 7: Start everything in order

1. MySQL, with the Reports and `matching_results` schemas applied.
2. This service: export the variables from **Setup** below, then run `mvn spring-boot:run` (port 8084).
3. Reports service with `REPORTS_INTERNAL_SERVICE_TOKEN` (port 8081).
4. Matching service with `INTERNAL_SERVICE_TOKEN` and `REPORTS_INTERNAL_SERVICE_TOKEN` (port 8082).
5. Frontend: `npm run dev` (port 5173).

### Step 8: Check each connection

1. **This service alone:** run the `curl` in **Run and check** below.
2. **Matching → Reports:**
   ```bash
   curl -s http://localhost:8081/internal/reports/<report-uuid>/matching-context \
     -H "X-Internal-Service-Token: $REPORTS_INTERNAL_SERVICE_TOKEN"
   ```
   The response should include `description` for the source report and each candidate.
3. **End to end:** call the new Matching endpoint for a real report, then `GET http://localhost:8082/api/matches/ranked` and check that the `similarity_score` values come from the AI.
4. **Fallback:** stop this service and run matching again. It should still return scores (text-based), not an error.

### What was built and checked

See `CHANGES.md` for the full edit log. In short: a compile error was fixed; the token check now happens before anything else; empty or invalid settings stop the service from starting; Gemini failures return 503; and the port in `application.yml` was changed from 8082 (which clashed with the Matching microservice) to 8084. There are 21 offline tests (5 in `ConfigValidationTest`, 12 in `MatchingApiTest`, 4 in `SimilarityAccuracyTest`) and 1 live test, `LiveGeminiAccuracyTest`, which is skipped without a Gemini key. The last recorded `mvn test` run: 21 passed, 1 skipped. The accuracy test with real Gemini embeddings has not been run yet, so `SIMILARITY_FLOOR` and `SIMILARITY_CEILING` are still estimates.

## Configuration

Set `GEMINI_API_KEY`, `GEMINI_EMBEDDING_MODEL`, `GEMINI_EMBEDDING_DIMENSIONS`, `INTERNAL_SERVICE_TOKEN`, `SIMILARITY_FLOOR`, and `SIMILARITY_CEILING` in the environment. There are no application defaults for these values. `EMBEDDING_CACHE_SIZE` is optional and defaults to `1000`. The service refuses to start if one is empty or invalid, if `SIMILARITY_FLOOR` is not lower than `SIMILARITY_CEILING`, or if either is outside -1 to 1. It also refuses to start if any of them is missing, **except** `GEMINI_API_KEY` and `GEMINI_EMBEDDING_MODEL`: without those it starts, but every request returns `503 AI_UNAVAILABLE` (see **At startup** above). The service listens on port 8084 (`server.port` in `application.yml`). Gemini uses a 5 second connect timeout and a 15 second read timeout.

## Setup: service token and Gemini API key

The service needs two secrets before it will start: an **internal service token** and a **Gemini API key**. Never commit either one to Git, `application.yml`, or any README.

### 1. Generate the internal service token from the terminal

The token is a random secret that the Matching service sends in the `X-Internal-Service-Token` header. Generate one in the terminal (macOS / Linux):

```bash
openssl rand -hex 32
```

This prints a 64-character value such as `3f9c...e21a`. Copy it. If `openssl` is not available, either of these works too:

```bash
python3 -c "import secrets; print(secrets.token_hex(32))"
uuidgen
```

On Windows PowerShell:

```powershell
[guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N")
```

Generate it **once** and share it with the person running the Matching service in person or through a private channel. Both services must use the **same** value.

### 2. Get a Gemini API key

1. Open [Google AI Studio → API keys](https://aistudio.google.com/apikey) and sign in with a Google account.
2. Click **Create API key** and choose (or create) a Google Cloud project.
3. Copy the key. Treat it like a password. If it is ever pasted into a file, chat or commit, delete it in AI Studio and create a new one.

### 3. Set the configuration in the terminal

Every setting is read from environment variables; `application.yml` only contains placeholders such as `${GEMINI_API_KEY}`. Do not paste the real key into `application.yml`.

macOS / Linux (zsh or bash), in the same terminal you will run the service from:

```bash
export GEMINI_API_KEY="paste-your-gemini-key-here"
export GEMINI_EMBEDDING_MODEL="gemini-embedding-001"
export GEMINI_EMBEDDING_DIMENSIONS=768
export INTERNAL_SERVICE_TOKEN="paste-the-token-from-step-1"
export EMBEDDING_CACHE_SIZE=1000
export SIMILARITY_FLOOR=0.25
export SIMILARITY_CEILING=0.80
export GEMINI_VISION_MODEL="gemini-2.5-flash"   # optional: turns on photo matching
```

Windows PowerShell:

```powershell
$env:GEMINI_API_KEY="paste-your-gemini-key-here"
$env:GEMINI_EMBEDDING_MODEL="gemini-embedding-001"
$env:GEMINI_EMBEDDING_DIMENSIONS="768"
$env:INTERNAL_SERVICE_TOKEN="paste-the-token-from-step-1"
$env:EMBEDDING_CACHE_SIZE="1000"
$env:SIMILARITY_FLOOR="0.25"
$env:SIMILARITY_CEILING="0.80"
$env:GEMINI_VISION_MODEL="gemini-2.5-flash"
```

| Variable | Meaning | Suggested value |
|---|---|---|
| `GEMINI_API_KEY` | Key from step 2 | your key |
| `GEMINI_EMBEDDING_MODEL` | Gemini embedding model name | `gemini-embedding-001` |
| `GEMINI_EMBEDDING_DIMENSIONS` | Vector length requested from Gemini (`gemini-embedding-001` supports 768, 1536 or 3072) | `768` |
| `INTERNAL_SERVICE_TOKEN` | Token from step 1, shared with the Matching service | your token |
| `EMBEDDING_CACHE_SIZE` | How many embeddings to keep in memory (optional, defaults to 1000) | `1000` |
| `SIMILARITY_FLOOR` | Cosine at or below which the score is 0 | `0.25` (placeholder) |
| `SIMILARITY_CEILING` | Cosine at or above which the score is 100 | `0.80` (placeholder) |
| `GEMINI_VISION_MODEL` | Optional. A Gemini model that reads images, used to describe photos. Leave unset to ignore photos | `gemini-2.5-flash` (check the current model list) |

`export` only lasts for the current terminal window. To avoid retyping, put the lines in a file such as `.env.local` **outside Git** (add it to `.gitignore`) and load it with `source .env.local` before starting.

### 4. Run and check

```bash
mvn spring-boot:run
# or: mvn package && java -jar target/ai-matching-0.1.0.jar
```

If a variable is empty or invalid, startup stops with a message such as `GEMINI_API_KEY must be set`. Most missing variables stop startup with `Could not resolve placeholder`; a missing `GEMINI_API_KEY` or `GEMINI_EMBEDDING_MODEL` does not, so check both are exported. Once it is running, test it from a second terminal (with `INTERNAL_SERVICE_TOKEN` exported there too):

```bash
curl -s -X POST http://localhost:8084/api/similarity \
  -H "Content-Type: application/json" \
  -H "X-Internal-Service-Token: $INTERNAL_SERVICE_TOKEN" \
  -d '{"source":{"reportId":"L1","itemName":"black leather wallet","category":"PERSONAL_ITEMS","description":"has a student ID inside"},
       "candidates":[{"reportId":"F1","itemName":"dark leather billfold","category":"PERSONAL_ITEMS","description":"contains an NSBM card"}]}'
```

- `[{"reportId":"F1","cosine":...,"similarityScore":...}]`: everything works.
- `{"code":"UNAUTHORIZED"}`: the token in the header does not match `INTERNAL_SERVICE_TOKEN`.
- `{"code":"AI_UNAVAILABLE"}`: Gemini rejected the call. Check that `GEMINI_API_KEY` and `GEMINI_EMBEDDING_MODEL` are exported and correct, and that the dimensions are supported by the model.

After this works, run `mvn test -Dtest=LiveGeminiAccuracyTest` (see below) to replace the placeholder floor and ceiling with measured values.

## API

`POST /api/similarity` requires `X-Internal-Service-Token` matching `INTERNAL_SERVICE_TOKEN`. A missing or wrong token returns HTTP 401 with `{"code":"UNAUTHORIZED"}`, checked before the request body is validated.

```json
{
  "source": {"reportId":"source-1","itemName":"wireless headphones","category":"ELECTRONICS","description":"black headphones in a blue case"},
  "candidates": [{"reportId":"candidate-1","itemName":"earbuds","category":"ELECTRONICS","description":"dark wireless earphones found inside blue pouch"}]
}
```

Candidates must contain 1–50 items. Each result has `reportId`, raw `cosine`, and `similarityScore`, where `similarityScore = clamp((cosine - floor) / (ceiling - floor) * 100, 0, 100)`. Gemini failures return HTTP 503 with `{"code":"AI_UNAVAILABLE"}`. Embeddings are cached in an LRU memory cache with the configured maximum size.

## Accuracy test

`mvn test` runs offline tests only. To measure accuracy with real Gemini embeddings and get a suggested floor and ceiling, set `GEMINI_API_KEY`, `GEMINI_EMBEDDING_MODEL` and `GEMINI_EMBEDDING_DIMENSIONS`, then run:

```
mvn test -Dtest=LiveGeminiAccuracyTest
```

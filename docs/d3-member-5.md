# Deliverable 3 architecture contribution

## Assumptions and changes

- The existing D2 reminder command keeps its signature. An unknown trail returns a command rejection, and the hike ID must be a canonical UUID. Reminder batches and notifications are committed atomically. The scheduler calls the command and the delivery worker handles the queued messages.
- Notification and trail import restoration reconstitutes persisted state without emitting new domain events. The existing season policy defaults are seeded by Flyway.
- Report dates include both endpoints in America/Toronto. Hikes and confirmed participants are counted for non-cancelled hikes. Cancelled hikes have their own count. Participant counts are per confirmed registration, including repeat participants across hikes. The D2 report facade supplies these semantics.
- The NCC ArcGIS layer publishes line features. Each eligible named feature in a recognized NCC portfolio maps to one trail, identified by its published OBJECTID, prefixed with `ncc-`. A trail name may appear on multiple features, and the ID distinguishes the entries. The longest vertex sequence for a multipart feature is used as the route, with its first point as the meeting point. Unknown season, difficulty or eligibility excludes a feature. The published hiking flag governs hiking permission.
- The NCC import job assumes Spring scheduling is enabled. Its six-hour refresh interval is shorter than D2's seven-day freshness threshold. An administrator can report on historic and unlisted trails by ID.
- The report controller expects the team's authentication adapter to set the verified `actorContext` request attribute. The application command resolves the domain actor and checks administrator permissions before reading a trail. Neither the caller's input roles nor client-provided HTTP headers grant access.

## Unavailability of external services

| External service | Mechanism | Observable behavior |
|---|---|---|
| Open-Meteo | Configurable connect and read timeouts. Unavailable, unsuccessful, or unusable forecasts yield no warning. The lookup occurs before the write transaction. | Confirmed hikers still receive the base reminder when the delivery worker can reach SMTP. |
| SMTP | Notifications are persisted before dispatch. The delivery worker reads due entries, checks the hike and signup before sending a reminder, and records success or the next retry through the notification facade. | SMTP failure leaves the original use case committed and the notification eligible for retry. Delivery can repeat if SMTP accepted a message before the application could commit the success. |
| NCC ArcGIS | Fetch the complete snapshot before changing projections. Apply it in one PostgreSQL transaction with an advisory lock. A failed fetch or write preserves the last successful snapshot. Features missing from a successful import remain available to historical records, with listing disabled. | Existing hikes can still be browsed and reminded. New hikes can use a fresh last-successful snapshot. D2 blocks creation when that snapshot expires or no successful import exists. |

References: [NCC Recreational Paths and Trails](https://open.canada.ca/data/en/dataset/bbe5770e-a82c-4a8f-a344-0e895f3e2c40), [NCC ArcGIS layer](https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/Pistes_et_sentiers_de_la_CCN/FeatureServer/1), [Open-Meteo Forecast API](https://open-meteo.com/en/docs), [Mailpit Docker images](https://mailpit.axllent.org/docs/install/docker/).

## Deployment

The Angular single-page client handles rendering and calls a same-origin API. The backend handles authorization and domain transactions, while PostgreSQL versions writes and enforces unique reminder batches and notification keys. Scheduler tasks run in the backend.

```mermaid
flowchart LR
    Browser["Local browser"]
    Weather["Open-Meteo"]
    NCC["NCC ArcGIS"]
    subgraph Compose["Docker Compose"]
        Frontend["frontend · Nginx and Angular"]
        Backend["backend · Spring Boot and scheduler"]
        Database[("db · PostgreSQL 16")]
        Mail["mail · Mailpit"]
    end
    Browser -->|"HTTP localhost:8080"| Frontend
    Frontend -->|"HTTP /api/* :8080"| Backend
    Backend -->|"JDBC :5432"| Database
    Backend -->|"SMTP :1025"| Mail
    Browser -->|"Inbox localhost:8025"| Mail
    Backend -->|"HTTPS forecast"| Weather
    Backend -->|"HTTPS trail features"| NCC
```

## Integration contract

- Member 1 supplies the runnable Spring Boot application, the trusted actor resolver and the request attribute, a UTC `Clock` bean, and shared facade wiring. Scan `adapters` and `infrastructure`, with the existing JPA entity and DAO packages. `MemberFiveConfiguration` owns the `TrailsFacade`, `GenerateTrailUsageReport` and `SendHikeReminder` beans.
- Member 3 supplies the Angular workspace at `frontend/`. Register the supplied `TrailUsageReportComponent` under an administrator-only route using the shared authentication interceptor and HttpClient provider. The component sends a same-origin GET to `/api/reports/trail-usage?trailId=ncc-1&from=2026-01-01&through=2026-12-31`. Display `hikeCount`, `participantCount` and `cancelledHikeCount` from the response.
- Member 4 enables Spring scheduling and invokes `SendHikeReminder.sendHikeReminder(id, systemContext)` and `CloseHike.closeHike(id, systemContext)` with a trusted job context. Dispatch via `NotificationsFacade.due`, `readyForDispatch`, the existing `EmailService` and `recordAttempt`. Use the Compose `SPRING_MAIL_*` settings for local SMTP. Coordinate dispatcher concurrency to avoid sending the same due row concurrently.
- Other member modules supply hike and roster repositories and `HikesFacade` and `NotificationsFacade`. Existing contract stubs remain in the test source set.

## AI declaration contribution

OpenAI Codex assisted with Member 5 Kotlin adapters and tests, container configuration, and architecture documentation. It was asked to preserve the D2 interface and match D3's deployment and external-service requirements. Verification included the D2 Cucumber suite, local HTTP failure simulations, Spring Data tests against PostgreSQL, and Compose configuration and infrastructure smoke checks.

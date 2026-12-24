<!-- SEG3102 Project. Haojian Wang, 300411829 -->

# Cairn Hiking Event Management System (CAR-HMS)

## 1. Cover page

**Team:** Group 03 
**Product:** Cairn Hiking Event Management System (CAR-HMS) 
**Deliverable:** 3: Infrastructure and complete system 
**Course:** SEG 3102, Fall 2026 
**Institution:** University of Ottawa 
**Professor:** Boqi Chen 
**Date:** December 6, 2026

| Team member | GitHub username | Student number |
|---|---|---|
| Lige Xiao | LigeX | 300339746 |
| Haojian Wang | Whj1an | 300411829 |
| Katie Liu | WhoIsKatie | 300126321 |
| Mark Chen | marks-code | 300354734 |
| Miller Ding | mding022 | 300361017 |

## 2. Executive summary

This document describes Deliverable 3 of CAR-HMS. It is written for the course evaluator and the team. Deliverable 3 adds infrastructure around the domain and application layers of Deliverables 1 and 2 [R2, R3]: an Angular single-page application, a Spring Boot web API, PostgreSQL persistence, a scheduler, and the email and weather services. The document lists the new assumptions and the changes to the domain and application layers, explains how the architecture handles the three quality attributes of the requirements [R1], and shows the user interface design, the generative AI declaration and the demonstration video. Section 5.4 lists what is missing or incomplete in this version.

## 3. Team and roles

The work was split by use case into five parts. Each part covers a few use cases from the Angular page down to the database, plus one piece of shared infrastructure and part of this document. Katie Liu could not be reached, so Haojian Wang did part 1 as well as part 2 (see below).

| Member | Use cases | Infrastructure and document | Share / hours |
|---|---|---|---|
| Katie Liu | None (part 1 was assigned; could not be reached) | None | 0% |
| Haojian Wang | Part 1: Sign In, Sign Out. Part 2: Register Hiker, Update Hiker (profile, membership status, leader certification): the `/api/hikers` REST API and the Angular pages Register, Profile and Manage hikers? | PostgreSQL, Flyway migrations, persistence conventions, seed data, shared `TransactionRunner`, `DomainOperations` and `Clock` beans, shared `WebExceptionHandler`; sections 1–4, 9, and the integration of this document. For part 1: `/api/session`, the sign-in page, the Sign out button, the route guard, accounts and sessions (V10, V91), BCrypt password hashing, the request filter, the Spring Boot application class, and sections 5.1.1 and 5.1.2 | 40% / 22 hours |
| Mark Chen | Part 3: Browse Hikes, Create Hike, Cancel Hike: the `/api/hikes` and `/api/trails` REST API and the Angular pages Browse hikes, Create a hike and Cancel a hike | Hike persistence (V30), Angular application skeleton (layout, navigation bar, `ApiService`, `AuthService`, routes), shared `CommandResponses`; sections 5.2.1 and 5.3 | 20% / 18 hours |
| Miller Ding | Part 4: Sign Up for Hike, Cancel Sign-Up, Close Hike | Roster and sign-up persistence, scheduler and manual triggers, SMTP and Mailpit, wireframe and storyboards | 20% / 18 hours |
| Lige Xiao | Part 5: Send Hike Reminder, Generate Trail Usage Report, with the Trail usage report page | Notification and trail persistence (V50, V60), NCC trail import, Open-Meteo weather service, Dockerfiles, nginx, Docker Compose and README; sections 5.1.3 and 5.2.2 | 20% / 19 hours |

**Unbalanced share.** Katie Liu (part 1) could not be reached during Deliverable 3 and did not contribute to it. Haojian Wang did part 1 (Sign In, Sign Out, password hashing, sessions and the Spring Boot application class) in addition to part 2, which is why Haojian Wang's share is 40%.

## 4. Assumptions

### 4.1 Assumptions carried over

Assumptions A01–A15 of Deliverable 1 [R2, section 4], assumptions A16–A20 and design decisions D01–D31 of Deliverable 2 [R3, section 4] remain in force.

### 4.2 New assumptions

| ID | Assumption |
|---|---|
| A21 | The club issues invitation codes outside the system (D10). For testing and the demonstration, a set of unused codes is loaded by a database migration and listed in the README. |
| A22 | The administrator, organizer and hiker test accounts and their data are loaded by database migrations (V90–V99). They exist only for testing and the demonstration. |
| A23 | One PostgreSQL database stores every subdomain. Each aggregate has its own tables. Aggregates refer to each other by ID without foreign keys (D03), so each aggregate is loaded and saved on its own. |
| A24 | Optimistic concurrency (D23) uses a version column on each aggregate root table. Saving an aggregate whose version is stale raises a conflict and rolls back the whole command (A12). |
| A25 | Instants are stored in UTC (`TIMESTAMPTZ`). Rules that depend on a local date keep using America/Toronto (A04, A05). |
| A26 | No hike is loaded by a migration (V93 is not used). Trail IDs (`ncc-<OBJECTID>`) come from the live NCC import, so a seeded hike could refer to a trail that does not exist in a given import, and it would be in the past after a few weeks. For testing and the demonstration, the organizer creates hikes with Create Hike. |
| A27 | The expected duration of a hike is stored in seconds. The web API and the form use minutes. |
| A28 | The title (200 characters), the description (4000) and the cancellation reason (1000) of a hike are limited by the database columns. The controller rejects a longer value with `INVALID_INPUT` instead of letting the insert fail. |
| A29 | The browser shows and enters times in its local time zone, which is Ottawa for the club. The web API exchanges ISO-8601 instants with an offset. The browse date filter is applied in America/Toronto (A04). |
| A30 | The browse view has no organizer ID (D2 `HikeSummary`), so the *Cancel hike* action is shown to every organizer and administrator. The backend rejects anyone who is not the organizer of that hike or an administrator (`FORBIDDEN`). |
| A31 | The lifecycle history of a hike belongs to the hike aggregate, so it is stored in a child table, `hike_lifecycle_events`, with a foreign key and an order column. The history is append-only: an update only inserts the new entries. |
| A32 | Send Hike Reminder rejects an unknown trail (`NOT_FOUND`) and requires a canonical UUID for the hike. A reminder batch and its notifications are committed together. The scheduler calls the command, and a delivery worker sends the queued messages. |
| A33 | A Trail Usage Report includes both end dates, in America/Toronto. It counts the hikes that were not cancelled and their confirmed participants, one per confirmed sign-up (a hiker on two hikes counts twice). Cancelled hikes are counted separately. |
| A34 | Each named NCC trail feature in a recognized NCC portfolio becomes one trail, identified by its published OBJECTID with the prefix `ncc-` [R13]. For a feature in several parts, the longest part is the route and its first point is the meeting point. A feature with an unknown season, difficulty or eligibility is left out. The published hiking flag decides whether hiking is permitted. |
| A35 | The NCC trails are imported every six hours, within the seven-day freshness limit of D2. An administrator can still report on a trail that is no longer listed, by its ID. |
| A36 | The default season policy is loaded by a Flyway migration. |
| A37 | A session is identified by a random UUID, which is also the token the browser sends in the `Authorization: Bearer` header. The browser keeps it in `sessionStorage`, so it survives a page refresh and is gone when the tab is closed. A session lasts 8 hours (`carhms.session.hours`) and Sign Out ends it at once. |
| A38 | Administrator accounts are only created by a database migration (V91). There is no page to create one. All the test accounts use the demo password listed in the README. |
| A39 | Spring Security grants organizer access to a hiker whose leader certification is valid today (America/Toronto). Create Hike also checks the certification for the scheduled hike. |
| A40 | (Bonus) The meeting point of a hike must be within 2 km of the route of its trail, measured to the closest vertex of the route. Without a choice, the group meets at the trail's starting point. |
| A41 | (Bonus) Trail routes are published NCC open data, so anyone can read them, like Browse Hikes. |
|  |  |

### 4.3 Changes to the domain and application layers

| ID | Change | File | Reason |
|---|---|---|---|
| C01 | Added `Hiker.restore(...)` to the companion object. It rebuilds a stored hiker, including its ID, membership, certification, audit fields and version, without recording an event. | `domain/hikers/Hikers.kt` | The constructor of `Hiker` is private, and `register` creates a new hiker: it sets the membership to ACTIVE and records `HikerRegistered`. A repository adapter needs a way to rebuild a hiker that already exists. |
| C02 | Added a `consumedBy: HikerId? = null` parameter to the `Invitation` constructor. | `domain/hikers/Hikers.kt` | `consumedBy` could only be set by `consume()`, which records an event and fails on a used invitation, so a used invitation could not be rebuilt from the database. The default keeps every existing caller unchanged. |
| C03 | Added the `ViewHiker` query: `viewHiker(hikerId, actor)` for the hiker themselves or an administrator, and `findHikerByEmail(email, actor)` for an administrator. It returns `HikerDetails` (profile, membership status, certification, never the password). | `application/usecases/ViewHiker.kt`, `application/usecases/implementation/ViewHikerImpl.kt`, `application/dtos/results/HikerDetails.kt` | The Update Hiker form must show the current data before it is changed, and an administrator must find a hiker before changing their membership or certification. Controllers may only call application commands, so this read needs its own use case. It applies the same access rule as `updateHiker`, which keeps hiker information confidential. |
| C04 | Added `HikersFacade.findByEmail(email)`. | `domain/hikers/HikersFacade.kt` | Used by `findHikerByEmail` in C03. It only reads, through the existing `HikerRepository.findByEmail`. |
| C05 | Added event-free restoration of rosters and sign-ups. | `domain/registrations/Registrations.kt` | Rebuilds stored versions, waitlist order, cancellation state and audit history. |
| C06 | Added an actor-scoped active sign-up lookup to browse results. | `RegistrationsFacade.kt`, `BrowseHikesImpl.kt`, `Results.kt` | Lets a signed-in hiker see and cancel their own sign-up after a refresh. |
| C07 | Cancellation returns promotion and ineligibility events to the command. | `RegistrationsFacade.kt`, `CancelSignUpImpl.kt` | Queues email from the committed cancellation outcome when the repository returns detached copies. |
| C08 | Added an application operation for running due hike jobs. | `RunHikeJobs.kt`, `RunHikeJobsImpl.kt` | Scheduled and administrator-triggered runs use the same due-date checks and existing commands. |
| C09 | Added `Hike.restore(...)` to the companion object. It rebuilds the status, the cancellation reason and the lifecycle history, without recording events or applying the creation policy. | `domain/hikes/Hikes.kt` | The constructor of `Hike` is private, and only its methods can set its status. The persistence adapter needs to rebuild a stored hike, which was already validated when it was created. Same pattern as C01. |
| C10 | Added the `ListTrails` query (`ListTrailsImpl`, `TrailSummary`, `ListTrailsResult`). It returns the trails of the latest import that permit regional hiking, to any signed-in user. | `application/usecases/ListTrails.kt`, `application/usecases/implementation/ListTrailsImpl.kt`, `application/dtos/results/TrailResults.kt` | To create a hike, the organizer must choose an NCC trail, and no D2 command lists the trails. The query goes through `TrailsFacade`, so the controller never reaches the domain. Create Hike still checks every trail rule (fresh import, hiking permitted, season). |
| C11 | Added `Notification.restore(...)` and `TrailDataImport.restore(...)`. | `domain/notifications/Notifications.kt`, `domain/trails/Trails.kt` | Same as C01: the repository adapters rebuild stored notifications and trail imports without recording events. |
| C12 | `SendHikeReminderImpl` returns `NOT_FOUND` for an unknown trail instead of failing, and reads the hike ID with the shared `parseId`. | `application/usecases/implementation/SendHikeReminderImpl.kt` | A missing trail must not stop the scheduled job (A32). |
| C13 | Added the `GenerateTrailUsageReport` command (`GenerateTrailUsageReportImpl`). It checks that the caller is an administrator, then reads the counts through the D2 reports facade. | `application/usecases/GenerateTrailUsageReport.kt`, `application/usecases/implementation/GenerateTrailUsageReportImpl.kt` | Generate Trail Usage Report was left out of the previous deliverables [R4]. |
| C14 | Added the `SignIn`, `SignOut` and `CurrentSession` application interfaces with separate implementations. `SignedInUser` returns the session token, user ID, display name and roles. | `application/usecases/SignIn.kt`, `SignOut.kt`, `implementation/SignInImpl.kt`, `implementation/SignOutImpl.kt`, `implementation/CurrentSessionImpl.kt` | The web adapter calls the application interfaces, which use `IdentityFacade` to authenticate, resolve and revoke sessions. |
| C15–C22 | Changes for the bonus hiking map. | See section 10 (B01–B08). | Section 10 lists each change with its reason. |

The existing Cucumber contracts still pass with `./gradlew test`. Personalized browse results expose only the caller’s own sign-up.

## 5. Architecture justification

### 5.1 Quality attributes

#### 5.1.1 Authentication and authorization

- **Sign In.** The sign-in page sends the email and the password to `POST /api/session`. The `SignIn` command (C14) calls `IdentityFacade.authenticate`, which finds the account by its normalized email and checks the password. If they match, it creates a `Session` with a random UUID and an expiry time (A37), stored in the `sessions` table, and returns its ID as the session token. A wrong email and a wrong password get the same answer (401, "Wrong email or password"), so the page does not reveal which emails have an account.
- **Passwords.** Passwords are hashed with BCrypt (`BCryptPasswordAdapter`, Spring Security Crypto [R17]), which salts each hash. Register Hiker hashes the password through `PasswordHasher` before the account is saved, and Sign In checks it through `PasswordVerifier`. Only the hash is stored (`user_accounts.password_hash`). The plain password is never stored, logged or returned, and `PasswordCredential.toString()` hides the hash.
- **Each request.** The Angular interceptor sends the opaque bearer token with authenticated API calls. Spring Security resolves it through `CurrentSessionImpl` and checks the session's expiry, revocation and account status. The actor context filter then supplies the verified `ActorContext` to the controllers. Commands use `SpringAuthenticatedActorResolver` to retrieve the verified domain actor.
- **Roles.** Spring Security enforces roles on API routes. Application commands enforce ownership and other domain rules. For example, only the hiker or an administrator can read or change a hiker profile, and Cancel Hike is limited to the hike's organizer or an administrator. Guests can browse open hikes and view their trail maps (A41), register with an unused invitation code and sign in.
- **Sign Out.** The Sign out button calls `DELETE /api/session`. The session is marked as revoked in the database, so the token no longer works, even if someone copied it. The browser also forgets the token.
- **In the browser.** A route guard sends a visitor who opens a signed-in page to the sign-in page. This is only for convenience: the backend checks every call.

#### 5.1.2 Confidentiality of hiker information

| Data | Who can see it | How it is protected |
|---|---|---|
| Hike list (Browse Hikes) | Everyone | The `HikeSummary` result has only hike data and the organizer's name (D26). It has no email, phone, address or date of birth of any hiker. |
| A hiker's profile, membership and certification | The hiker, or an administrator | `ViewHiker` and `UpdateHiker` check that the actor is that hiker or an administrator, otherwise `FORBIDDEN`. Finding a hiker by email is for administrators only. |
| A hiker's own sign-ups | The hiker | Browse results only include the caller's own sign-up (C06). |
| Password | Nobody | Only a BCrypt hash is stored. No result DTO (`HikerDetails`, `SignedInUser`) contains the password or the hash. |
| Session token | The signed-in browser | A random UUID, ended by Sign Out or after 8 hours. |

The database is only reached by the backend through JPA. In Docker Compose, its port is bound to `127.0.0.1` for development and is not published on the network. The domain events that are logged (`HikerRegistered`, `HikerProfileUpdated`) only contain IDs, not personal data.

#### 5.1.3 Unavailability of external services

Each external service is reached through an adapter in `adapters.services`. Each adapter has a fallback, so the main use cases keep working when the service is down:

| External service | Mechanism | Observable behavior |
|---|---|---|
| Open-Meteo weather [R14] | Configurable connect and read timeouts. An unavailable, unsuccessful or unusable forecast gives no warning. The lookup happens before the write transaction. | Confirmed hikers still receive the reminder, without the weather warning (A08), as soon as the delivery worker can reach SMTP. |
| SMTP (Mailpit in Docker Compose) [R15] | Notifications are stored before they are sent. The delivery worker reads the due notifications, checks the hike and the sign-up before sending a reminder, and records the success or the next retry through the notifications facade. | An SMTP failure leaves the use case committed, and the notification is retried later. A message can be sent twice if SMTP accepted it just before the success could be recorded. |
| NCC ArcGIS trail data [R12, R13] | The import fetches the complete snapshot before changing anything, then applies it in one PostgreSQL transaction with an advisory lock. A failed fetch or write keeps the last successful snapshot. Trails missing from a new snapshot stay available to past records but are no longer listed. | Existing hikes can still be browsed and reminded. New hikes can use the last successful snapshot while it is fresh. D2 blocks Create Hike when that snapshot is too old or no import has succeeded. |

Sending a reminder while the weather service is unreachable is on the demonstration list (section 8).

For the bonus map (section 10), the browser loads the map tiles from OpenStreetMap through the `MapProvider` adapter of the frontend. If the tile server cannot be reached, the map background stays blank, but the trail route and the meeting point are still drawn, because they come from our own API. Every use case keeps working without the map.

### 5.2 Concurrency and deployment

#### 5.2.1 Concurrency architecture style

**Style: single-page application (rich client) with a stateless REST backend.**

- The Angular application is downloaded once and runs in the browser. It renders every view and does the input checks that need no server state (required fields, deadline before start, at most 14 days before). It talks to the backend only through JSON calls under `/api`. Moving between views does not reload the page.
- The backend keeps no conversation state per user. Each request carries the session credential (section 5.1.1), and each command is one short transaction. Tomcat serves requests concurrently, with one thread per request.
- **Concurrent writes** are handled by optimistic locking (A24). Each aggregate table has a `version` column (`@Version`). A save compares it with the version that was read, and a stale copy raises `ConcurrentUpdateException`. The command then returns `CONFLICT`, which the web adapter maps to HTTP 409. Every save of one command runs in a single transaction (`DomainOperations` through `SpringTransactionRunner`), so, for example, a hike cancellation and the roster change commit or roll back together.
- **Background work** (Close Hike and Send Hike Reminder from the scheduler, the NCC trail import) runs in the backend process. It goes through the same commands and the same transactions as user requests.

**Why this style:**

1. The requirements impose Angular for the frontend [R1], and Angular is built for single-page applications.
2. Browse Hikes and Create Hike are interactive: filters, a search in the NCC trail list, and schedule checks. The browser can check simple input right away, and the server still checks every business rule.
3. A stateless backend lets several users work at once without holding database locks between requests. Optimistic locking catches the few conflicts, such as two administrators cancelling the same hike at the same time.
4. A separate frontend container and a JSON API keep the user interface out of the clean-architecture core. The same commands serve the browser, the tests and the scheduler.

#### 5.2.2 Deployment

The Docker Compose setup has four containers. The Angular client is served by Nginx, which forwards the `/api` calls to the backend on the same origin. The backend handles authorization and the domain transactions and runs the scheduled jobs. PostgreSQL stores every aggregate, with version columns for concurrent writes and unique keys for reminder batches and notifications.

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

### 5.3 Code structure and conformance to clean architecture

The diagram shows the layers, with the hike use cases as an example. The other use cases follow the same path.

```mermaid
flowchart LR
    subgraph Frontend["frontend/ (Angular)"]
        Pages["hikes pages"] --> HikeService --> ApiService
    end
    ApiService -- "HTTP JSON /api" --> Controllers
    subgraph Backend["Spring Boot backend"]
        Controllers["adapters.web<br/>HikeController, TrailController"]
        Commands["application.usecases<br/>BrowseHikes, CreateHike, CancelHike, ListTrails"]
        Facades["domain<br/>HikesFacade, Hike, HikeRepository, HikeFactory"]
        Adapters["adapters.repositories / factories<br/>HikeJpaAdapter, HikeFactoryAdapter"]
        Infra["infrastructure.jpa<br/>HikeJpaEntity, HikeJpaRepository"]
        Controllers --> Commands --> Facades
        Adapters -. implements .-> Facades
        Adapters --> Infra
    end
    Infra -- JDBC --> DB[("PostgreSQL")]
```

- **Packages match the layers.** The packages are the layers of D1 and D2: `domain`, `application` (commands, DTOs, service interfaces), `adapters` (web, repositories, factories, services, scheduling, configuration) and `infrastructure` (JPA entities and Spring Data DAOs). In the frontend, each feature has its own folder (`hikes`, `hikers`, `reports`) with its pages and a service, and `core` holds the shared `ApiService`, `AuthService` and models.
- **Dependencies point inwards.** `domain` and `application` import nothing from Spring, JPA, `adapters` or `infrastructure` (we checked this by searching the imports). The changes in section 4.3 are plain Kotlin. Repositories, factories and services are interfaces in `domain` and `application`, implemented in `adapters`, e.g. `HikeJpaAdapter` implements `HikeRepository`. JPA entities never leave the adapters: reads return domain objects.
- **Dependencies are injected.** The facades and the commands are plain classes. Configuration classes in `adapters.configuration` (`HikersConfiguration`, `HikesConfiguration`, `RegistrationsConfiguration`, ...) create them and pass the adapters to their constructors, and Spring injects the commands into the controllers.
- **Controllers only call application commands.** Each controller translates HTTP to a command DTO, calls the command and translates the `CommandResult` back with the shared `CommandResponses`. It does not call a repository, a facade or a domain object. The acting user is read from the `actorContext` request attribute, which the security filter sets (section 5.1.1), not from the request body.

| Controller | Path | Application commands |
|---|---|---|
| `HikeController` | `/api/hikes` | `BrowseHikes`, `CreateHike`, `CancelHike` |
| `TrailController` | `/api/trails` | `ListTrails` |
| `HikerController` | `/api/hikers` | `RegisterHiker`, `UpdateHiker`, `ViewHiker` |
| `RegistrationController` | `/api/hikes/{hikeId}/sign-ups`, `/api/sign-ups/{signUpId}` | `SignUpForHike`, `CancelSignUp` |
| `HikeJobsController` (and the scheduler `HikeScheduler`) | `/api/admin/hike-jobs` | `RunHikeJobs`, which calls `CloseHike` and `SendHikeReminder` |
| `TrailUsageReportController` | `/api/reports/trail-usage` | `GenerateTrailUsageReport` |
| `SessionController` | `/api/session` | `SignIn`, `SignOut`, `CurrentSession` |

The persistence part of the backend is organized as follows [R7]:

| Layer | Package | Content |
|---|---|---|
| Domain | `domain.*` | Repository and factory interfaces, `TransactionRunner`. No import from Spring, JPA or any adapter. |
| Adapters | `adapters.repositories`, `adapters.factories`, `adapters.transactions` | Implementations of the domain interfaces, e.g. `HikerJpaAdapter` implements `HikerRepository`. Converters map JPA entities to and from domain objects, so entities never leave the adapters. |
| Infrastructure | `infrastructure.jpa.entities`, `infrastructure.jpa.dao` | JPA entities (table rows) and Spring Data repositories. |
| Database schema | `src/main/resources/db/migration` | Flyway migrations. Hibernate only validates the schema against the entities. |

The D2 test stubs stay in `src/test`. The contracts use the stubs, and the persistence tests run the real adapters against a PostgreSQL container.

### 5.4 Known limitations

What the submitted version does not do, or does only in part:

- Sign In has no lockout or rate limit after failed attempts, and there is no "forgot password" or password change page.
- Docker Compose serves the application over plain HTTP on `localhost`. A real deployment would need HTTPS in front of Nginx, because the session token travels in a header.
- The session token is kept in `sessionStorage`, which a script injected into the page could read. Angular escapes the values it displays, which limits this risk, but there is no Content Security Policy.
- MockMvc tests cover the controllers, guest registration and role enforcement in the Spring Security filter chain. Angular tests cover selected services and pages.
- A reminder email can be sent twice if SMTP accepts it just before the success is recorded (section 5.1.3).
- The *Cancel hike* action is shown to every organizer. The backend refuses anyone who is not the hike's organizer or an administrator (A30).
- No hikes are loaded as seed data (A26). They have to be created in the application.
- (Bonus) The meeting point is checked against the vertices of the trail route, not the line between them (A40). NCC routes have dense vertices, so the difference is small.

## 6. User experience design

### 6.1 User interface wireframe

The hike list is the main screen. The session controls are in the header, search and filters sit above the results, and each card groups a hike's details with the actions available to the signed-in user.

```text
┌──────────────────────────────────────────────────────────────────┐
│ Cairn   Hikes   Create hike¹   My profile²   Manage hikers³      │
│                                                Sign in / Sign out│
├──────────────────────────────────────────────────────────────────┤
│ Browse hikes                                                     │
│ Trail [           ]   Date [          ]   Difficulty [ Any  ▼ ] │
│ □ Show full hikes²    □ Match my skill²       [Search] [Clear]  │
│                                                                  │
│ Scheduled jobs³                                                  │
│ [Close due hikes] [Send due hike reminders]                       │
│ ──────────────────────────────────────────────────────────────── │
│ Sign-up or job result                                            │
│ ┌──────────────────────────────────────────────────────────────┐ │
│ │ Hike title                           Difficulty · Open/Full │ │
│ │ Trail · Start · Duration · Meeting point · Organizer         │ │
│ │ Places left · Registration deadline                          │ │
│ │ [Sign up] / [Join waitlist] / [Cancel sign-up]²                │ │
│ │ [Cancel hike]¹ ³                                             │ │
│ └──────────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────────┘
```

¹ Organizer, with cancellation restricted to the hike's organizer or an administrator. ² Hiker controls, with **Show full hikes** available to signed-in users. ³ Administrator only.

### 6.2 Storyboards

#### 6.2.1 Sign In

```mermaid
flowchart LR
    A["Hikes as a visitor"] -->|"Sign in"| B["Sign-in form<br/>Email and password"]
    B -->|"Valid credentials"| C["Hikes<br/>Account menu and role actions appear"]
    B -->|"Invalid credentials"| D["Sign-in form<br/>Error and retry"]
    D --> B
```

#### 6.2.2 Sign Out

```mermaid
flowchart LR
    A["Any signed-in view<br/>Session controls in header"] -->|"Sign out"| B["Session ends"]
    B --> C["Public hikes<br/>Header offers Sign in"]
```

#### 6.2.3 Create Hike

```mermaid
flowchart LR
    A["Organizer's hike list"] -->|"Create hike"| B["Create form<br/>Trail, title, description,<br/>start, duration, deadline and capacity"]
    B -->|"Create"| C{"Accepted?"}
    C -->|"Yes"| D["Hikes<br/>New hike appears as open"]
    C -->|"No"| E["Create form<br/>Shows reason and retains entered values"]
    E --> B
```

#### 6.2.4 Sign Up for Hike

```mermaid
flowchart LR
    A["Signed-in hiker<br/>Browse hike cards"] --> B{"Place available?"}
    B -->|"Sign up"| C["Same hike card<br/>Confirmed and Cancel sign-up"]
    B -->|"Join waitlist"| D["Same hike card<br/>Waitlist position and Cancel sign-up"]
    B -->|"Eligibility or deadline rejection"| E["Hikes<br/>Shows rejection reason"]
```

## 7. Generative AI declaration

The Deliverable 3 instructions allow generative AI for the implementation and the user interface design [R4]. Each member declares their own use below, following [R6].

| Member | Tool and version | Parts of the code | What it was asked to do | How the result was checked |
|---|---|---|---|---|
| Haojian Wang | Claude Code 2.1.334, model Claude Opus 5.5 | Summary and generated by AI: Hiker and invitation persistence (Flyway V20 and V90, JPA entities, adapters, `SpringTransactionRunner`), `HikerController`, `WebExceptionHandler`, the `ViewHiker` query (C03, C04), the Angular hiker pages, and their tests. Also Sign In and Sign Out: the application class, accounts and sessions (V10, V91)?, BCrypt hashing, `SignIn`/`SignOut`/`CurrentSession` (C14)?, `SessionController`, `SessionFilter`. | Write the code from our D2 design and the course example [R5], write persistence conventions the team could follow, and turn notes into document text. | I read and changed the code and the text before each commit. Before PR #14, `./gradlew test` (with PostgreSQL in Docker), `ng test` and `ng build` all passed. Access rules (401 and 403) and sign out behave as described in section 5.1 |
| Lige Xiao | OpenAI Codex | Member 5 Kotlin adapters and tests, the container configuration (Dockerfiles, Nginx, Docker Compose), and the architecture notes for sections 5.1.3 and 5.2.2 | Keep the D2 interfaces unchanged, and meet the D3 deployment and external-service requirements | Ran the D2 Cucumber contracts, simulated HTTP failures of the external services locally, ran the Spring Data tests against PostgreSQL, and smoke-tested the Docker Compose configuration |
| Katie Liu | None | Could not be reached; no Deliverable 3 work. | | |
| Mark Chen | Claude Code, Opus 5 | Used it to build the the three hike pages, including filters, hike cards and the Create Hike form with input validation | Design the hike pages: filters, hike cards and the Create Hike form with its input checks. | I chose the design decisions: no seeded hikes, durations stored in seconds, the field length limits and the Cancel Hike visibility rule. I check and tested, so ./gradlew test passed: all Cucumber contracts, the persistence tests against PostgreSQL 16 in Docker, and the controller tests. Also, tested ng test and ng build. |
| Miller Ding | OpenAI Codex (GPT-6.2-Sol) | Registration persistence, web and Angular sign-up controls, scheduled jobs and manual triggers, SMTP and Mailpit setup, and the Section 6 wireframe and storyboards. (within allowance as per the instructions) | Implement the assigned features using the team's existing domain model and use cases, sketch the four UI flows, and document how to run the jobs locally. | Checked the assisted changes with the Gradle suite, including the Cucumber contracts and PostgreSQL tests, the Angular build and tests, and a local SMTP test message received by Mailpit. |

## 8. Demonstration

**Video:** _To complete: link (YouTube, OneDrive or Google Drive with link sharing)._

The video (about 10 minutes) shows:

- Browse Hikes without signing in
- Register Hiker with an invitation code
- Sign In and Sign Out, for each role
- Update Hiker: own profile; membership status and leader certification as an administrator
- Create Hike and Cancel Hike as an organizer
- Sign Up for Hike (confirmed and waitlisted) and Cancel Sign-Up (with promotion from the waitlist)
- Close Hike and Send Hike Reminder, triggered manually
- Send Hike Reminder while the weather service is unreachable: the reminder is sent without the weather warning
- Generate Trail Usage Report as an administrator
- A page the user's role cannot reach is refused
- Bonus: the trail route and the meeting point on the map in Create Hike (choosing the meeting point) and Browse Hikes

## 9. References

- **[R1]** SEG 3102, Fall 2026. *The Cairn Hiking Event Management System (CAR-HMS): Initial requirements document*, CAR-Req-01, supplied file `initial-requirements-CAR.pdf`.
- **[R2]** Group 03. *Deliverable 1 - Initial Domain*, `docs/Deliverable1_InitialAnalysisReport.md`, October 11, 2026.
- **[R3]** Group 03. *Deliverable 2 - Domain*, `docs/deliverable-2.md`, November 8, 2026.
- **[R4]** SEG 3102, Fall 2026. *Deliverable 3: Infrastructure and complete system* instructions, `docs/deliverable-3.pdf`.
- **[R5]** SEG 3102, Fall 2026. *Auction system (Spring MVC)* example, https://github.com/SEG3102-Fall2026/auction-system-spring-mvc.
- **[R6]** *Guidelines for declaring the use of generative AI in software engineering*, https://llmguidelines.org/guidelines/declare-usage/.
- **[R7]** Group 03. *Persistence conventions (D3)*, `docs/persistence-conventions.md`.
- **[R8]** Spring Boot 3.5 reference documentation, https://docs.spring.io/spring-boot/3.5/.
- **[R9]** Flyway documentation, https://documentation.red-gate.com/flyway.
- **[R10]** Testcontainers for Java, https://java.testcontainers.org/.
- **[R11]** Angular documentation, https://angular.dev/.
- **[R12]** National Capital Commission. *Recreational Paths and Trails* (open data), https://open.canada.ca/data/en/dataset/bbe5770e-a82c-4a8f-a344-0e895f3e2c40.
- **[R13]** National Capital Commission. *Pistes et sentiers de la CCN* (ArcGIS feature layer), https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/Pistes_et_sentiers_de_la_CCN/FeatureServer/1.
- **[R14]** Open-Meteo. *Weather Forecast API*, https://open-meteo.com/en/docs.
- **[R15]** Mailpit. *Docker installation*, https://mailpit.axllent.org/docs/install/docker/.
- **[R16]** Mermaid diagram syntax, https://mermaid.js.org/.
- **[R17]** Spring Security reference. *Password storage* (BCrypt), https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html.
- **[R18]** Leaflet, https://leafletjs.com/.
- **[R19]** OpenStreetMap. *Tile usage policy*, https://operations.osmfoundation.org/policies/tiles/.





## 10. Bonus feature: Hiking map

The club asked for a map so that new members can find the trails and the meeting point [R4, section 4].

**What the user sees**

- **Create Hike:** when the organizer chooses a trail, its route is drawn on a map (blue line, white dot at the trail start). A click on the map chooses the meeting point (red marker). *Use the trail start* goes back to the default.
- **Browse Hikes:** each hike card has a map with the route of its trail and the meeting point, for visitors too.
- **Generate Trail Usage Report:** the report shows the route of its trail on a map, so a trail is shown on a map wherever it is presented.

**Changes to the design**

| ID | Change | Where | Reason |
|---|---|---|---|
| B01 | `Hike` has a `meetingPoint: GeoPoint`. `Hike.create` takes an optional meeting point; without one, the hike uses the trail's starting point. `Hike.restore` takes the stored point. | `domain/hikes/Hikes.kt` | The meeting point belongs to the hike, not to the trail: two hikes on the same trail can meet at different places. The default keeps the D2 behaviour when no point is chosen. |
| B02 | New rule `HikeSchedulingPolicy.checkMeetingPoint`: the point must be within 2 km of the trail route (A40), otherwise the new rejection `MEETING_POINT_TOO_FAR` (added to `DomainRejectionReason` and `RejectionCode`). `GeoPoint.distanceMetersTo` and `RouteGeometry.distanceMetersTo` compute the distance (haversine formula). | `domain/hikes/Hikes.kt`, `domain/trails/Trails.kt`, `domain/common/DomainRejection.kt`, `application/common/CommandResult.kt` | A meeting point far from the trail would send hikers to the wrong place. It is a business rule, so it is in the domain and checked by the contract. |
| B03 | `HikeFactory.create` and `HikesFacade.create` take the optional meeting point. | `domain/hikes/HikeFactory.kt`, `domain/hikes/HikesFacade.kt`, `adapters/factories/HikeFactoryAdapter.kt`, test stub `HikeFactoryStub` | The facade passes the organizer's choice to the aggregate. |
| B04 | **`createHike` contract updated.** `HikeCreateDto` has an optional `meetingPoint: GeoPointDto` (latitude, longitude). Four new scenarios in `createHike.feature`: a chosen point is stored; without a choice the trail start is stored; a point 3 km away is rejected with `MEETING_POINT_TOO_FAR`; invalid coordinates are rejected with `INVALID_INPUT`. | `application/dtos/queries/HikeCreateDto.kt`, `GeoPointDto.kt`, `CreateHikeImpl.kt`, `src/test/resources/contracts/createHike.feature`, `CreateHikeSteps.kt` | The instructions ask for the contract to record the meeting point. The parameter is optional, so the existing scenarios and callers are unchanged. |
| B05 | `HikeSummary` (Browse Hikes) has the `meetingPoint`, and its `startingPoint` text is now the meeting point. | `application/dtos/results/Results.kt`, `BrowseHikesImpl.kt` | Other users see where the group meets. |
| B06 | New query `ViewTrailRoute` (`ViewTrailRouteImpl`, `TrailRouteResult`): the route and starting point of a trail, read through `TrailsFacade`. Web endpoint `GET /api/trails/{trailId}/route`, public (A41). | `application/usecases/ViewTrailRoute.kt`, `application/usecases/implementation/ViewTrailRouteImpl.kt`, `application/dtos/results/TrailResults.kt`, `adapters/web/TrailController.kt` | The route is needed wherever a trail is shown, and controllers may only call application commands. A separate query keeps the hike list small, and each route is loaded once per trail. |
| B07 | Migration `V70__add_hike_meeting_point.sql`: columns `meeting_latitude` and `meeting_longitude` on `hikes`. Existing hikes get their trail's starting point. | `src/main/resources/db/migration`, `HikeJpaEntity`, `HikeJpaConverter` | Stores B01. It is numbered after V60 because it reads the `trails` table. |
| B08 | **Map provider adapter.** The pages draw maps only through the `MapProvider` port (`frontend/src/app/maps/map-provider.ts`), implemented by `LeafletMapProvider` (Leaflet [R18] with OpenStreetMap tiles [R19]). The `TrailMap` component draws through the port and loads routes with `TrailRouteService`. The adapter is chosen in one line of `app.config.ts`. | `frontend/src/app/maps`, `app.config.ts`, `hikes/create-hike`, `hikes/browse-hikes`, `reports/trail-usage-report.component.ts` | As the instructions suggest, the map service is reached through an adapter outside the domain and application layers: replacing the map provider only means writing another `MapProvider`. The tests use a fake provider. |

The backend never calls the map provider: the browser fetches the tiles, and the route and meeting point come from our API. The map provider stays out of the domain and the application, and if it is down, no use case is affected (section 5.1.3).

**Tests:** four new contract scenarios, two new MockMvc tests (the meeting point reaches Create Hike; the route endpoint is public and answers 404 for an unknown trail), two Angular tests of `TrailMap` with a fake `MapProvider`, and the persistence tests, which validate the V70 columns against the entity. `./gradlew test` (151 tests), `ng test` (23 tests) and `ng build` pass, and the feature was checked by hand in Docker Compose.

ALL Done - whj1an

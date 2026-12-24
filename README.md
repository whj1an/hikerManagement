# SEG 3102 CAR-HMS - Group 03

The Cairn Hiking Event Management System helps the Cairn Hiking Club publish NCC-trail hikes, match hikers to suitable events, manage registrations and waitlists, and send reminders.

## Deliverable 1

- [Initial domain analysis report](docs/Deliverable1_InitialAnalysisReport.md)
- [Use-case interfaces](src/main/kotlin/application/usecases)
- [Command input DTOs](src/main/kotlin/application/dtos/queries)
- [Domain boundaries](src/main/kotlin/domain/README.md)
- [Initial Cucumber contracts](src/test/resources/contracts/README.md)
- [Requirement-to-command traceability](docs/Deliverable1_Traceability.md)

## Deliverable 3

- [Frontend (Angular single page application)](frontend/README.md): `cd frontend && npm ci && npm start`, then open <http://localhost:4200>.
- [Persistence conventions](docs/persistence-conventions.md)

## Team

| Name | GitHub username | Student number |
|---|---|---|
| Lige Xiao | LigeX | 300339746 |
|Chen Mark| marks-code | 300354734 |
|Ding Miller | mding022 | 300361017 |
|Liu Katie | WhoIsKatie | 300126321 |
|Wang Haojian | Whj1an | 300411829 |


## Registration, scheduled jobs and local email

Run `docker compose up -d db mail` for the development database and Mailpit. For a backend running on the host, SMTP defaults to `localhost:1025`. For a backend in Compose, set `SPRING_MAIL_HOST=mail` and `SPRING_MAIL_PORT=1025`. Open the Mailpit inbox at <http://localhost:8025> to inspect test messages.

- Sign in as a hiker and open **Hikes**. Use **Sign up** on an open hike or enable **Show full hikes** and choose **Join waitlist**. Your card shows your current status and a **Cancel sign-up** action while registration is open.
- Sign in as an administrator and open **Hikes → Scheduled jobs**. **Close due hikes** runs the deadline check immediately. Use a test hike that starts in the future and already has a past registration deadline. **Send due hike reminders** runs the next-day check immediately. Use a hike that starts tomorrow in Toronto and has a confirmed participant. The buttons report jobs' results and use the same eligibility rules as scheduled runs.
- The close job checks every 30 seconds. The reminder job runs at 09:00 America/Toronto. The delivery job checks for queued mail every 10 seconds. SMTP failures leave messages queued for retry.
- Run `./gradlew test` for the backend tests and Cucumber contracts. PostgreSQL tests require Docker. Run `npm test -- --watch=false` from `frontend` for Angular tests.

## Build and test

Install JDK 17 or newer and Docker with Compose. Use the checked-in Gradle wrapper.

```bash
./gradlew test
```

On Windows PowerShell, use `.\gradlew.bat test`. PostgreSQL integration tests use Docker and skip when it is unavailable.

## Run locally

With the team Spring Boot entry point and application wiring in place, build and start all services.

```bash
docker compose up --build -d
```

Open the application at <http://localhost:8080> and Mailpit at <http://localhost:8025>. Follow startup and the first NCC import with `docker compose logs -f backend`. Stop the stack with `docker compose down`. The database survives restarts.

Run the database and inbox alone with `docker compose up -d db mail`. The backend reads PostgreSQL settings from `application.yml`. For host-based SMTP, set `SPRING_MAIL_HOST=localhost` and `SPRING_MAIL_PORT=1025`.

### Test accounts and invitations

All test accounts use the demo password `Cairn-demo-2026` (seeded by V91, stored as a BCrypt hash).

| Role | Sign-in email |
|---|---|
| Administrator | `admin@cairn.test` |
| Hiker who can organize (valid leader certification) | `organizer@cairn.test` |
| Hiker (intermediate) | `hiker@cairn.test` |
| Hiker (beginner) | `beginner@cairn.test` |

V90 creates the hiker profiles and the unused invitation codes `CAIRN-2026-A1`, `CAIRN-2026-B2`, `CAIRN-2026-C3`, `CAIRN-2026-D4` and `CAIRN-2026-E5`. To test guest registration, select **Register** while signed out and use one of these codes.

### Bonus: hiking map

Every trail is drawn on a map (Leaflet with OpenStreetMap tiles, so the browser needs internet access for the map background). In **Create hike**, choose a trail and click the map to choose the meeting point (within 2 km of the trail). Each hike card in **Hikes** and the **Trail usage report** show the trail route and the meeting point. See section 10 of the [Deliverable 3 document](docs/deliverable-3.md).

### Demonstrate scheduled commands

With the integrated backend running, use the operator-only demo profile to invoke a command immediately. Its normal time rules apply. Use a hike starting tomorrow in Toronto for reminders and a future hike whose registration deadline has passed for closing.

```bash
docker compose run --rm backend --spring.profiles.active=demo-jobs --server.port=0 --demo.hike-command=reminder --demo.hike-id=YOUR_HIKE_UUID
docker compose run --rm backend --spring.profiles.active=demo-jobs --server.port=0 --demo.hike-command=close --demo.hike-id=YOUR_HIKE_UUID
```

Stop the one-off process after it logs the result. The running delivery worker sends queued reminders to Mailpit. The Cucumber suite exercises both commands with a fixed clock.

For the outage demo, point `CARHMS_WEATHER_URL` at an unused local HTTP port and recreate the backend. Trigger a reminder for a different eligible hike to avoid deduplicating an existing batch. In Mailpit, check that the reminder contains the trail and start information and omits the weather warning. Restore the forecast URL and recreate the backend when finished.

[Deployment and service failure behavior](docs/d3-member-5.md)

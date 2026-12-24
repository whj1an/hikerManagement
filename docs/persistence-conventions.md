<!-- SEG3102 Project. Haojian Wang, 300411829 -->

# Persistence conventions (D3)

Every member implements the repositories and factories of their own aggregates. Follow these rules so the pieces fit together. The hikers implementation is the reference example.

## Stack

- PostgreSQL 16, Spring Data JPA (Hibernate), and Flyway for the schema.
- Spring Boot 3.5. The Gradle plugins and dependencies are already in `build.gradle.kts`.
- Hibernate only validates the schema (`ddl-auto: validate`). **Every table comes from a Flyway migration.** If an entity does not match its table, the application fails at startup.

## Running the database locally

Start the database:

```bash
docker compose up -d db
```

Reset the data and rerun every migration:

```bash
docker compose down -v
```

The connection settings are in `src/main/resources/application.yml`. The defaults are `localhost:5432`, database `carhms`, user `carhms`, password `carhms`.

## Package layout

This layout follows the course example (`auction-system-spring-mvc`).

| What | Package | Hikers example |
|---|---|---|
| JPA entity (table row) | `infrastructure.jpa.entities.<area>` | `HikerJpaEntity`, `InvitationJpaEntity` |
| Spring Data DAO | `infrastructure.jpa.dao` | `HikerJpaRepository` |
| Entity ↔ domain mapping | `adapters.repositories.converters` | `HikerJpaConverter` |
| Domain repository implementation | `adapters.repositories` | `HikerJpaAdapter` implements `HikerRepository` |
| Domain factory implementation | `adapters.factories` | `HikerFactoryAdapter` implements `HikerFactory` |
| `TransactionRunner` | `adapters.transactions` | `SpringTransactionRunner` (already done, shared) |

`domain` and `application` never import anything from `adapters` or `infrastructure`. JPA entities never leave the adapters: reads return domain objects, never entities.

## Flyway migrations

Migrations live in `src/main/resources/db/migration`, named `V<number>__<description>.sql`. Each member owns a version range, so nobody's numbers clash:

| Range | Owner | Tables |
|---|---|---|
| V1–V9 | Member 2 | Shared (reserved) |
| V10–V19 | Member 1 | User accounts, sessions |
| V20–V29 | Member 2 | Hikers, invitations (**V20 done**) |
| V30–V39 | Member 3 | Hikes, hike lifecycle events (**V30 done**) |
| V40–V49 | Member 4 | Rosters, sign-ups |
| V50–V59 | Member 5 | Notifications, reminder batches |
| V60–V69 | Member 5 | Trails, trail imports, season policy |
| V90–V99 | Everyone | Seed data: V90 hikers and invitations (done), V91 accounts, V92 trails, V93 hikes |

- `out-of-order: true` is on, so a lower number merged later still runs.
- **Never edit a migration that is already on `main`.** Add a new one instead. If your local database complains, reset it with `docker compose down -v`.
- **No foreign keys between aggregates.** Aggregates refer to each other by ID only, as in the domain model. Foreign keys inside one aggregate (e.g. a roster and its sign-ups) are fine.

## Rules for a repository adapter

1. **Rebuilding an aggregate.** Most aggregates have a private constructor, or state that only a domain method can set. Add a `restore(...)` function to the companion object that rebuilds the object without recording events (see `Hiker.restore`). Also add a line to the Assumptions section of the D3 document (send it to Member 2).
2. **Versions.** The entity has `@Version var version: Long? = null`. `save(aggregate, expectedVersion)` works like this:
   - No row yet: require `expectedVersion == 0`, then `rows.save(newEntity)`. Hibernate inserts it with version 0.
   - Row exists: if `row.version != expectedVersion`, throw `ConcurrentUpdateException`. Otherwise copy the fields onto the managed row, and Hibernate increments the version at commit.
3. **Transactions.** Mark reads `@Transactional(readOnly = true)` and saves `@Transactional`. The use case's `DomainOperations` opens the outer transaction through `SpringTransactionRunner`, so all saves of one command commit or roll back together.
4. **Value classes and enums.** Store IDs as `UUID` and enums as `VARCHAR` (`@Enumerated(EnumType.STRING)`). Store an `ActorRef` with the shared `ActorRefEmbeddable` and `ActorRefJpaConverter`: three columns, `<prefix>_kind`, `<prefix>_account_id`, `<prefix>_job_id`.
5. **Timestamps.** Use `Instant` ↔ `TIMESTAMPTZ` and `LocalDate` ↔ `DATE`. Hibernate stores times in UTC.
6. **The D2 stubs stay in `src/test`.** Do not delete or change them. `./gradlew test` must still pass all contracts.

## Testing your adapter

Copy `src/test/kotlin/persistence/HikerJpaAdapterTest.kt`. It starts a throwaway PostgreSQL container (Testcontainers), runs every migration, validates the entities against the schema, and commits for real. It is skipped when Docker is not running, so the contracts still pass anywhere.

## Wiring (Member 1)

The application class is in its own package, so it must name the packages to scan:

```kotlin
@SpringBootApplication(scanBasePackages = ["adapters", "infrastructure"])
@EntityScan("infrastructure.jpa.entities")
@EnableJpaRepositories("infrastructure.jpa.dao")
```

The adapters are `@Component`s. The domain facades and use cases are plain classes; create them in a `@Configuration` and pass the adapters to their constructors.

## Seed data (V90)

| Who | Email | ID |
|---|---|---|
| Administrator | (account only, seeded in V91 by Member 1) | account `00000000-0000-0000-0000-00000000a001` |
| Organizer (certified, every difficulty) | `organizer@cairn.test` | hiker `00000000-0000-0000-0000-00000000b001` |
| Hiker (intermediate) | `hiker@cairn.test` | hiker `00000000-0000-0000-0000-00000000b002` |
| Hiker (beginner) | `beginner@cairn.test` | hiker `00000000-0000-0000-0000-00000000b003` |

Unused invitation codes for Register Hiker: `CAIRN-2026-A1`, `CAIRN-2026-B2`, `CAIRN-2026-C3`, `CAIRN-2026-D4`, `CAIRN-2026-E5`.

The V91 accounts must use the IDs above for `hiker_id`, with passwords hashed by the real `PasswordHasher` (BCrypt).

## Web adapters

Controllers live in `adapters.web` and call application commands only. `HikeController` and `HikerController` are examples.

- **The signed-in user.** Read it from the `actorContext` request attribute (`@RequestAttribute(name = HikeController.ACTOR, required = false)`), never from the body. If it is null and the command needs a user, return `unauthenticated()` (401).
- **Results.** End each endpoint with `return result.toResponse { it }`, or `result.toResponse(HttpStatus.CREATED) { it }` for a creation (`CommandResponses.kt`). A rejection becomes `{"code": "...", "message": "..."}`.
- **Bad input.** `WebExceptionHandler` turns unreadable JSON and failed domain checks into a 400 for every controller.
- **Beans.** Put your `@Configuration` in `adapters.configuration`. `Clock` and `DomainOperations` are defined once in `SharedConfiguration`, and the `DomainEventEmitter` is `adapters.events.LoggingDomainEventEmitter`: inject them, do not declare them again. `HikersFacade` is a bean in `HikersConfiguration`.
- **Hikers API.** `POST /api/hikers` (register, open to visitors), `GET /api/hikers/{id}`, `GET /api/hikers?email=` (administrator), `PUT /api/hikers/{id}/profile`, `PUT /api/hikers/{id}/membership`, `PUT /api/hikers/{id}/certification`.

<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->
<!-- SEG3102 Project. Haojian Wang, 300411829 (D2: executable contracts) -->

# Application contracts

These Gherkin features are the Deliverable 1 contracts, updated in Deliverable 2 so that every scenario runs with `./gradlew test`. There is one feature per application command: nine use-case interfaces contain eleven commands because UpdateHiker has three separately authorized operations.

## How they run

- Runner: `src/test/kotlin/contracts/CucumberContracts.kt` (JUnit Platform suite, glue package `contracts`).
- Step definitions: `src/test/kotlin/contracts/steps`, one class per command plus `CommonSteps`. All step classes share one `World` per scenario (picocontainer).
- Stubs: `src/test/kotlin/contracts/testStubs/{factories,repositories,services}` implement the domain factories and repositories, the domain event emitter, the transaction runner and the `application.services` interfaces (clock, password hasher, email, weather).
- Givens build state through the domain facades, never through the use case under test. The When step calls the `application.usecases.implementation` class.

## Conventions the use case implementations must follow

- `ActorContext.userId` is a UUID string. For a hiker (with or without `ORGANIZER`) it is the `HikerId`, which the use case realizations convert before calling the facades (D2 section 6.1). An administrator has no hiker profile, so for `ADMINISTRATOR` it is the `AccountId`; the account of a hiker is found with `UserAccountRepository.findByHikerId`. A visitor is passed as `null` where the interface allows it, otherwise as `ActorContext("anonymous", emptySet())`, which must be rejected with `UNAUTHENTICATED`.
- `ActorContext.roles` carries `HIKER` for hikers, `ORGANIZER` for hikers with a leader certification, `ADMINISTRATOR` for administrators.
- The server time is `ServerClock.now()`; local dates use America/Toronto.
- Emails are queued as `Notification` outbox entries through `NotificationsFacade` (`SIGN_UP_CONFIRMED`, `WAITLISTED`, `PROMOTED`, `REMOVED_INELIGIBLE`, `HIKE_CANCELLED`, `REMINDER`). Dispatching through `EmailService` is optional; a failure must leave the entry stored for retry.
- A waitlist email body contains the position number. A reminder body contains the ISO local date, the `HH:mm` local start time, the trail name and the starting point latitude and longitude. A cancellation email body contains the reason.

## Rejection invariant

Rejected commands must not mutate state, add success lifecycle events, consume invitation codes or queue success emails. The step `the command is rejected with "<CODE>"` checks this for every rejection: no domain event was emitted and no notification was queued by the command.

## Changes from Deliverable 1

- The Background step "rejected commands leave business state and success notification queues unchanged" is replaced by the automatic check above.
- Removed because they cannot be checked at the application layer: concurrent sign-up (needs real transactions), untrusted system callers for closeHike and sendHikeReminder (the interfaces only accept a `SystemContext` from the trusted scheduler adapter), suppression of stale reminders by the notification dispatcher (not one of the eleven commands), and cross-command follow-ups in closeHike, updateMembershipStatus and recordLeaderCertification.
- createHike: removed "not-yet-effective certificate" (the domain cannot record a certificate that is not valid on the recording date); the "deadline too early" scenario now uses a server time that leaves only the 14-day rule broken.
- registerHiker: the invalid-or-used invitation scenario is split in two; all scenarios use the same profile and waiver steps.
- signUpForHike: duplicate sign-up is split into confirmed and waitlisted cases.
- Step wording is unified across features (for example one "invoked" form per command, parameterized membership status and certificate data).

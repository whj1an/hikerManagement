# Cairn Hiking Event Management System (CAR-HMS)

## 1. Cover page

**Team:** Group 03  
**Product:** Cairn Hiking Event Management System (CAR-HMS)  
**Deliverable:** 2: Domain   
**Course:** SEG 3102, Fall 2026  
**Institution:** University of Ottawa  
**Professor:** Boqi Chen  
**Date:** November 8, 2026

| Team member | GitHub username | Student number |
|---|---|---|
| Lige Xiao | LigeX | 300339746 |
| Haojian Wang | Whj1an | 300411829 |
| Katie Liu | WhoIsKatie | 300126321 |
| Mark Chen | marks-code | 300354734 |
| Miller Ding | mding022 | 300361017 |

## 2. Executive summary

This document presents the tactical design of CAR-HMS for the course evaluator, the Cairn Hiking Club stakeholders and the development team. Starting from the six subdomains, assumptions and initial contracts of Deliverable 1 [R2], it records the additional assumptions and design decisions taken, and gives one UML class diagram per subdomain showing entities, value objects, aggregates and their roots, in-aggregate aggregations, cross-aggregate id references and all multiplicities.

## 3. Team and roles

| Member | Tasks for this deliverable | Share / hours |
|---|---|---|
| Lige Xiao | Implemented 11 application commands across nine use cases and defined the external service interfaces for email, weather, and password hashing | 20% / 6 hours |
| Haojian Wang | Test and CI | 6 hours |
| Katie Liu | Use case realizations | 20% / 12 hours |
| Mark Chen | Section 4 and 5 of Doc | 20% / 4 hours |
| Miller Ding | Implement domain entities, value objects, events, factories, repositories, services, and facades in the codebase. | 20% / 6 hours total |

## 4. Assumptions and design decisions

### 4.1 Assumptions carried over from Deliverable 1

Assumptions A01-A15 of the Deliverable 1 report [R2, section 4] remain in force unchanged. In summary:

| ID | Assumption (short form) |
|---|---|
| A01 | Browse, invitation-based Register Hiker and Sign In are public; everything else needs a server-verified identity. |
| A02 | Skill and difficulty map to ranks 0-3; a hiker may join hikes with difficulty ≤ skill + 1; an organizer may lead difficulty ≤ organizer level. |
| A03 | Default browsing lists OPEN hikes; an explicit includeFull filter adds FULL hikes before their deadline. |
| A04 | Provisional seasons (America/Toronto): summer April 1-November 30, winter December 1-March 31, year-round all dates. |
| A05 | Server clock; start > now, now < deadline < start, deadline ≥ start - 14 × 24 h; sign-up and cancellation are rejected at now = deadline. |
| A06 | Automatic transitions are audited as SYSTEM with job ID; promotions also record the triggering cancellation actor; COMPLETED is derived. |
| A07 | Capacity excludes the leader; one active sign-up per hiker and hike; promotion rechecks eligibility and skips ineligible entries in FIFO order. |
| A08 | Last NCC snapshot is kept; creation requires a snapshot ≤ 7 days old; weather failure only omits the warning; failed emails are retried. |
| A09 | Reminders run daily at 09:00 for hikes on the next local date; one logical reminder per hike and hiker. |
| A10 | Email is trimmed and lower-cased; a hiker edits their own profile; membership and certification are administrator-only commands. |
| A11 | Age is computed on the registration date; under-18 needs a named guardian; one invitation code authorizes one account. |
| A12 | Invalid input or authorization failure has no side effect; stale concurrent writes return CONFLICT. |
| A13 | Membership or leader changes do not retroactively cancel existing sign-ups or hikes. |
| A14 | Trail usage report: inclusive local-date range on hike start; participants = confirmed sign-ups of non-cancelled hikes. |
| A15 | Actor and system context come from trusted adapters, never from DTO fields. |

### 4.2 New assumptions

| ID | Assumption |
|---|---|
| A16 | No use case edits a hike after creation, so title, description, trail, schedule and capacity are immutable once the hike is created. |
| A17 | A hiker holds at most one current leader certification; recording a new one replaces the previous one. A history of past certificates is not required. |
| A18 | Administrator accounts are created outside the use cases and need not have a hiker profile. |
| A19 | The NCC trail identifier is stable across imports. A trail that disappears from a later NCC import is marked as no longer listed rather than deleted, so existing hikes keep a valid reference. |
| A20 | The weather forecast itself is not stored; only the resulting warning (rain or snow) is kept with the reminder. |

### 4.3 Design decisions

These decisions shape the class diagrams and do not follow directly from the contracts or the requirements.

| ID | Decision | Rationale |
|---|---|---|
| D01 | Each aggregate is a consistency boundary, and by default a command modifies one aggregate per transaction. The only exceptions are D05, D06 and D09. | Keeps transactions small; the exceptions are required by the atomicity in A07 and A11. |
| D02 | Identifiers are typed value objects (`HikeId`, `HikerId`, `SignUpId`, `TrailId`, `AccountId`, …) wrapping a UUID, except `TrailId`, which wraps the NCC identifier (A19). DTO `String` ids are converted at the application boundary. Typed ids are not drawn as separate classes, to keep the diagrams readable. | Prevents mixing ids of different aggregates; matches the existing DTOs. |
| D03 | References between aggregates are id references only, shown as attributes typed with an id (or `Set`/`List` of ids for "many"). Each diagram is followed by a table giving the multiplicity of every id reference. | Required by the deliverable; aggregates load and lock independently. |
| D04 | Registrations are modelled as a `HikeRoster` aggregate: one roster per hike, holding all its `SignUp` entities. The roster is the single authority for seat counting and FIFO order. | Capacity and waitlist order are invariants over *all* sign-ups of a hike, so they must live in one aggregate (A07). |
| D05 | When a roster becomes full or releases a seat, the application service changes the `Hike` status (FULL / OPEN) in the same transaction, using the domain events in section 5.2. | The requirement records the FULL/OPEN transitions on the hike, and A07 requires seat and state changes to be atomic. |
| D06 | Cancel Hike modifies `Hike` and its `HikeRoster` in the same transaction. | The use case sets the hike and every active sign-up to cancelled together. |
| D07 | The hike's capacity is copied into its roster at creation. | Capacity is immutable (A16), so the copy cannot diverge; the roster can enforce it without loading the hike. |
| D08 | The hike difficulty is copied from the trail at creation. | The glossary defines hike difficulty as trail difficulty; the copy keeps eligibility stable if a later NCC import changes the trail. |
| D09 | Register Hiker creates `Hiker` and `UserAccount` and consumes the `Invitation` in one transaction. | A11 requires the code to be consumed atomically with account creation. |
| D10 | `Invitation` is a separate aggregate in the hikers subdomain, loaded from the club's external process. | Invitations exist before any hiker; one code ↔ at most one hiker. |
| D11 | Waitlist order uses a per-roster sequence number assigned at sign-up, not only the timestamp. | Two sign-ups may share a timestamp; the sequence gives a strict FIFO order. |
| D12 | Each `SignUp` keeps a list of status changes with cause and actor. | Records the SYSTEM + triggering-actor audit for promotions (A06) and the ineligibility cancellations (A07). |
| D13 | The hike lifecycle audit is a list of `LifecycleEvent` value objects inside `Hike`, each with an `ActorRef`. | Requirement 2.1: record the user who performed each lifecycle step. |
| D14 | `HikeStatus` stores OPEN, FULL, CLOSED and CANCELLED. COMPLETED is never stored; `effectiveStatus(now)` returns it once the start instant has passed for a non-cancelled hike. | A06: completion is derived, not an attendance record. |
| D15 | `LeaderCertification` is an entity (identified by its certificate number) inside the `Hiker` aggregate, with multiplicity 0..1. A hiker is an organizer exactly when it has one; the organizer role is derived, not stored in the account. | Keeps a single source of truth for organizer approval (A17). |
| D16 | The editable profile is a `HikerProfile` value object, replaced as a whole by Update Hiker. Membership, waiver and certification are outside it. | Matches the complete-replacement `HikerProfileInput` DTO and A10. |
| D17 | Email is held by both `Hiker.email` and `UserAccount.loginEmail`; a profile email change updates both in the same transaction. | Administrators have accounts without hiker profiles (A18), so the account needs its own login identifier. |
| D18 | Trails are a read-only projection: `Trail` aggregates are replaced on import, a `TrailDataImport` aggregate records each snapshot for the freshness rule (A08), and a separate `SeasonPolicy` aggregate holds the provisional season windows (A04). | Keeps NCC facts separate from club policy. |
| D19 | Each email is a `Notification` aggregate acting as an outbox entry, with a deduplication key, delivery status and attempts. A `ReminderBatch` aggregate records one reminder run per hike. | Supports retry (A08), no duplicate reminders (A09) and suppression after cancellation. |
| D20 | `UserAccount` and `Session` are separate aggregates; a session refers to its account by id. `AuthenticatedActor`, `SystemActor` and `ActorRef` are value objects owned by identity; `ActorRef` is the audit actor recorded by other subdomains. | An account may have many sessions; audit records must not depend on session lifetime. |
| D21 | Shared value types have one owner and are reused by other subdomains as a published language: `TrailDifficulty` and `OpenSeason` (trails), `SkillLevel`, `EmailAddress` and `MembershipStatus` (hikers), `ActorRef` (identity), `Capacity` (hikes). | Avoids duplicate definitions without adding a seventh subdomain. |
| D22 | The A02 rank rule is a domain service `SkillEligibilityPolicy` in registrations; the creation checks (season, certificate date, organizer level, deadline window) are a domain service `HikeSchedulingPolicy` in hikes. | These rules need data from several aggregates. |
| D23 | Every aggregate root carries a `version` used for optimistic concurrency (A12). It is omitted from the diagrams. | Detects stale writes and returns CONFLICT. |
| D24 | The trail usage report has no aggregate; it is a read model computed from `Hike` and `HikeRoster` (A14). | No use case changes report data; this keeps our six subdomains. |
| D25 | Each command interface is implemented by an application handler that validates the DTO, obtains trusted actor/time context, converts primitive inputs to domain value objects, invokes domain facades, and maps outcomes to result DTOs. | Keeps application orchestration out of entities while following the command interfaces. |
| D26 | Browse Hikes is assembled as a read-only application query over Hikes, Trails, Hikers and Registrations facades; it returns only public fields and emits no state-change events. | The public summary needs data owned by several subdomains, while participant identities remain private. |
| D27 | Committed registration and hike events are consumed by an application notification handler that composes and queues deduplicated outbox messages through NotificationsFacade. | Keeps email composition/delivery outside the transaction that changes hike or roster state; aligns with D19 and A08. |
| D28 | Password hashing is an application service invoked before Register Hiker passes a `PasswordCredential` into HikersFacade. | The domain stores only a credential hash and remains independent of a hashing library. |
| D29 | Send Hike Reminder obtains the forecast through an application service before preparing the reminder batch; forecast failure is treated as no warning. | Keeps the weather provider outside the domain and preserves the non-blocking failure rule. |
| D30 | Close Hike and Send Hike Reminder accept only a scheduler-established `SystemContext`; handlers map it to a `SystemActor` and use server time. | Prevents a public DTO from forging a system identity (A06, A15). |
| D31 | Public Register Hiker uses a trusted `SystemActor` with job ID `public-registration` as the initial audit actor because the visitor has no account that can be referenced by `ActorRef`. | Preserves the current USER/SYSTEM actor model without treating caller-supplied identity as trusted. |

## 5. Domain model

**Notation.** Mermaid class diagrams. Stereotypes: `<<Entity - Aggregate Root>>`, `<<Entity>>`, `<<Value Object>>`, `<<Enumeration>>`, `<<Domain Service>>`. Each aggregate is a named box (namespace). Associations inside an aggregate are UML aggregations (hollow diamond on the owning side) with multiplicities. Associations to other aggregates are id attributes, listed with their multiplicity in the table under each diagram. Dashed arrows are dependencies (uses), not associations.

### 5.1 Hikes (core)

```mermaid
classDiagram
direction LR
namespace HikeAggregate {
  class Hike {
    <<Entity - Aggregate Root>>
    id: HikeId
    title: String
    description: String
    trailId: TrailId
    organizerId: HikerId
    difficulty: TrailDifficulty
    status: HikeStatus
    +create(details, trail, organizer, actor, now) Hike
    +markFull(actor, now)
    +reopen(actor, now)
    +close(systemActor, now) Boolean
    +cancel(reason, actor, now)
    +isJoinableAt(now) Boolean
    +effectiveStatus(now) HikeStatus
  }
  class Schedule {
    <<Value Object>>
    startAt: Instant
    expectedDuration: Duration
    registrationDeadline: Instant
    +localStartDate(zone) LocalDate
  }
  class Capacity {
    <<Value Object>>
    places: Int
  }
  class CancellationReason {
    <<Value Object>>
    text: String
  }
  class LifecycleEvent {
    <<Value Object>>
    fromStatus: HikeStatus?
    toStatus: HikeStatus
    actor: ActorRef
    occurredAt: Instant
  }
}
class HikeStatus {
  <<Enumeration>>
  OPEN
  FULL
  CLOSED
  CANCELLED
  COMPLETED
}
class HikeSchedulingPolicy {
  <<Domain Service>>
  +checkCreation(schedule, trailFacts, organizerQualification, now)
}

Hike "1" o-- "1" Schedule : scheduled by
Hike "1" o-- "1" Capacity : limited by
Hike "1" o-- "0..1" CancellationReason : cancelled for
Hike "1" o-- "1..*" LifecycleEvent : records
HikeSchedulingPolicy ..> Hike : validates creation
```

| Aggregate | Root | Members | Invariants |
|---|---|---|---|
| Hike | `Hike` | `Schedule`, `Capacity`, `CancellationReason`, `LifecycleEvent` | now < deadline < start and deadline ≥ start - 14 days at creation; capacity > 0; first event is OPEN; CANCELLED is final; cancellation only before start; reason present iff CANCELLED; COMPLETED is derived, never stored (D14). |

| Id reference | Target aggregate | Multiplicity |
|---|---|---|
| `Hike.trailId` | `Trail` (trails) | each hike → exactly 1 trail; a trail → 0..* hikes |
| `Hike.organizerId` | `Hiker` (hikers) | each hike → exactly 1 organizer; an organizer → 0..* hikes |
| `LifecycleEvent.actor` (`ActorRef`) | `UserAccount` (identity) or system job | 1 actor per event |

### 5.2 Registrations (core)

```mermaid
classDiagram
direction LR
namespace HikeRosterAggregate {
  class HikeRoster {
    <<Entity - Aggregate Root>>
    hikeId: HikeId
    capacity: Capacity
    nextSequence: Long
    +signUp(hikerId, admission, actor, now) SignUpId
    +cancel(signUpId, actor, now, isStillEligible)
    +cancelAll(actor, now) List~SignUpId~
    +confirmedCount() Int
    +remainingPlaces() Int
    +waitlistPosition(signUpId) Int?
    +activeSignUpOf(hikerId) SignUp?
  }
  class SignUp {
    <<Entity>>
    id: SignUpId
    hikerId: HikerId
    signedUpAt: Instant
    sequence: Long
    status: SignUpStatus
    +isActive() Boolean
  }
  class SignUpStatusChange {
    <<Value Object>>
    status: SignUpStatus
    cause: StatusChangeCause
    actor: ActorRef
    triggeredBy: ActorRef?
    at: Instant
  }
}
class AdmissionFacts {
  <<Value Object>>
  membershipStatus: MembershipStatus
  skillLevel: SkillLevel
  hikeDifficulty: TrailDifficulty
}
class SignUpStatus {
  <<Enumeration>>
  CONFIRMED
  WAITLISTED
  CANCELLED
}
class StatusChangeCause {
  <<Enumeration>>
  SIGNED_UP
  WAITLISTED
  PROMOTED
  CANCELLED_BY_HIKER
  INELIGIBLE_AT_PROMOTION
  HIKE_CANCELLED
}
class SkillEligibilityPolicy {
  <<Domain Service>>
  +isEligible(skill, difficulty) Boolean
  +canJoin(admission) Boolean
}

HikeRoster "1" o-- "0..*" SignUp : holds
SignUp "1" o-- "1..*" SignUpStatusChange : history
HikeRoster ..> AdmissionFacts : uses
HikeRoster ..> SkillEligibilityPolicy : uses
```

| Aggregate | Root | Members | Invariants |
|---|---|---|---|
| HikeRoster | `HikeRoster` | `SignUp`, `SignUpStatusChange` | confirmed count ≤ capacity; at most one CONFIRMED or WAITLISTED sign-up per hiker; waitlist ordered by `sequence`; a WAITLISTED sign-up exists only when the roster is full; a freed confirmed seat goes to the first still-eligible waitlisted sign-up, earlier ineligible ones are cancelled (A07); CANCELLED is final. |

`AdmissionFacts` is a transient value object assembled by the application service from the `Hiker` and `Hike` aggregates; it is not stored.

| Id reference | Target aggregate | Multiplicity |
|---|---|---|
| `HikeRoster.hikeId` (also its identity) | `Hike` (hikes) | 1 roster ↔ 1 hike |
| `SignUp.hikerId` | `Hiker` (hikers) | each sign-up → exactly 1 hiker; a hiker → 0..* sign-ups |
| `SignUpStatusChange.actor`, `.triggeredBy` | `UserAccount` or system job | 1 and 0..1 per change |

**Domain events raised by the roster** (consumed by hikes for D05 and by notifications): `SignUpConfirmed`, `SignUpWaitlisted(position)`, `SignUpPromoted`, `WaitlistEntryRemoved`, `RosterBecameFull`, `SeatReleased`, `RosterCancelled`.

### 5.3 Hikers (supporting)

```mermaid
classDiagram
direction LR
namespace HikerAggregate {
  class Hiker {
    <<Entity - Aggregate Root>>
    id: HikerId
    lastUpdatedBy: ActorRef
    lastUpdatedAt: Instant
    +register(email, profile, waiver, today)$ Hiker
    +updateProfile(email, profile, actor, now)
    +changeMembership(status, actor, now)
    +recordCertification(cert, actor, now)
    +isActiveMember() Boolean
    +canLead(difficulty, date) Boolean
  }
  class EmailAddress {
    <<Value Object>>
    value: String
    +normalized(raw)$ EmailAddress
  }
  class HikerProfile {
    <<Value Object>>
    name: String
    phone: String
    dateOfBirth: LocalDate
    skillLevel: SkillLevel
    +ageOn(date) Int
  }
  class PostalAddress {
    <<Value Object>>
    text: String
  }
  class EmergencyContact {
    <<Value Object>>
    name: String
    phone: String
  }
  class Membership {
    <<Value Object>>
    status: MembershipStatus
    changedBy: ActorRef
    changedAt: Instant
  }
  class WaiverAcceptance {
    <<Value Object>>
    acceptedAt: Instant
    guardianName: String?
  }
  class LeaderCertification {
    <<Entity>>
    certificateNumber: String
    issueDate: LocalDate
    expiryDate: LocalDate
    organizerLevel: TrailDifficulty
    approvedBy: ActorRef
    approvedAt: Instant
    +isValidOn(date) Boolean
  }
}
namespace InvitationAggregate {
  class Invitation {
    <<Entity - Aggregate Root>>
    code: String
    status: InvitationStatus
    consumedBy: HikerId?
    consumedAt: Instant?
    +consume(hikerId, now)
  }
}
class SkillLevel {
  <<Enumeration>>
  BEGINNER
  INTERMEDIATE
  ADVANCED
  EXPERT
  +rank() Int
}
class MembershipStatus {
  <<Enumeration>>
  ACTIVE
  EXPIRED
  SUSPENDED
}
class InvitationStatus {
  <<Enumeration>>
  UNUSED
  USED
}

Hiker "1" o-- "1" EmailAddress : identified by
Hiker "1" o-- "1" HikerProfile : describes
HikerProfile "1" o-- "1" PostalAddress : home
HikerProfile "1" o-- "1" EmergencyContact : contact
Hiker "1" o-- "1" Membership : has
Hiker "1" o-- "1" WaiverAcceptance : signed
Hiker "1" o-- "0..1" LeaderCertification : holds
```

| Aggregate | Root | Members | Invariants |
|---|---|---|---|
| Hiker | `Hiker` | `EmailAddress`, `HikerProfile`, `PostalAddress`, `EmergencyContact`, `Membership`, `WaiverAcceptance`, `LeaderCertification` | email unique after normalization (checked through the repository); birth date not in the future; guardian name present iff age < 18 on registration date; waiver never changed after registration; certificate issue ≤ expiry, number nonblank, valid on the recording date; profile updates cannot touch membership, waiver or certification. |
| Invitation | `Invitation` | — | consumed at most once; `consumedBy` set iff USED. |

| Id reference | Target aggregate | Multiplicity |
|---|---|---|
| `Invitation.consumedBy` | `Hiker` | each invitation → 0..1 hiker; each hiker → exactly 1 invitation |
| `Membership.changedBy`, `LeaderCertification.approvedBy`, `Hiker.lastUpdatedBy` | `UserAccount` (identity) | 1 actor each |

### 5.4 Trails (supporting)

```mermaid
classDiagram
direction LR
namespace TrailAggregate {
  class Trail {
    <<Entity - Aggregate Root>>
    id: TrailId
    name: String
    type: String
    surface: String
    difficulty: TrailDifficulty
    openSeason: OpenSeason
    parkingAvailable: Boolean
    hikingPermitted: Boolean
    inNationalCapitalRegion: Boolean
    listedInLatestImport: Boolean
    lastImportId: TrailImportId
    +isUsableForHiking() Boolean
  }
  class TrailLocation {
    <<Value Object>>
    sector: String
    area: String
  }
  class RouteGeometry {
    <<Value Object>>
  }
  class GeoPoint {
    <<Value Object>>
    latitude: Double
    longitude: Double
  }
}
namespace TrailDataImportAggregate {
  class TrailDataImport {
    <<Entity - Aggregate Root>>
    id: TrailImportId
    startedAt: Instant
    completedAt: Instant?
    outcome: ImportOutcome
    trailIds: Set~TrailId~
    +isFreshAt(now, maxAge) Boolean
  }
}
namespace SeasonPolicyAggregate {
  class SeasonPolicy {
    <<Entity - Aggregate Root>>
    id: SeasonPolicyId
    timeZone: ZoneId
    +isOpen(season, localDate) Boolean
  }
  class SeasonWindow {
    <<Value Object>>
    season: OpenSeason
    startsOn: MonthDay
    endsOn: MonthDay
    +contains(localDate) Boolean
  }
}
class TrailDifficulty {
  <<Enumeration>>
  EASY
  MODERATE
  DIFFICULT
  MOST_DIFFICULT
  +rank() Int
}
class OpenSeason {
  <<Enumeration>>
  YEAR_ROUND
  SUMMER
  WINTER
}
class ImportOutcome {
  <<Enumeration>>
  IN_PROGRESS
  SUCCEEDED
  FAILED
}

Trail "1" o-- "1" TrailLocation : located in
Trail "1" o-- "1" RouteGeometry : follows
Trail "1" o-- "1" GeoPoint : starting point
RouteGeometry "1" o-- "2..*" GeoPoint : points
SeasonPolicy "1" o-- "1..*" SeasonWindow : defines
```

| Aggregate | Root | Members | Invariants |
|---|---|---|---|
| Trail | `Trail` | `TrailLocation`, `RouteGeometry`, `GeoPoint` | read-only to CAR-HMS users; changed only by an import; never deleted (A19). |
| TrailDataImport | `TrailDataImport` | — | `completedAt` and `trailIds` set only when SUCCEEDED; the latest SUCCEEDED import must be ≤ 7 days old for hike creation (A08). |
| SeasonPolicy | `SeasonPolicy` | `SeasonWindow` | one window per seasonal value (SUMMER, WINTER); YEAR_ROUND is always open; windows evaluated in America/Toronto (A04). |

| Id reference | Target aggregate | Multiplicity |
|---|---|---|
| `Trail.lastImportId` | `TrailDataImport` | each trail → exactly 1 import; an import → 0..* trails |
| `TrailDataImport.trailIds` | `Trail` | each import → 0..* trails |

### 5.5 Notifications (generic)

```mermaid
classDiagram
direction LR
namespace NotificationAggregate {
  class Notification {
    <<Entity - Aggregate Root>>
    id: NotificationId
    type: NotificationType
    recipientId: HikerId
    hikeId: HikeId
    signUpId: SignUpId?
    status: DeliveryStatus
    createdAt: Instant
    +recordAttempt(succeeded, error, now)
    +suppress(now)
    +isDue(now) Boolean
  }
  class Recipient {
    <<Value Object>>
    email: EmailAddress
  }
  class MessageContent {
    <<Value Object>>
    subject: String
    body: String
  }
  class DeduplicationKey {
    <<Value Object>>
    value: String
  }
  class WeatherWarning {
    <<Value Object>>
    condition: Precipitation
    forecastDate: LocalDate
  }
  class DeliveryAttempt {
    <<Value Object>>
    attemptedAt: Instant
    succeeded: Boolean
    errorCode: String?
  }
}
namespace ReminderBatchAggregate {
  class ReminderBatch {
    <<Entity - Aggregate Root>>
    id: ReminderBatchId
    hikeId: HikeId
    hikeDate: LocalDate
    runBy: ActorRef
    ranAt: Instant
    weatherWarningIncluded: Boolean
    notificationIds: Set~NotificationId~
    +queuedCount() Int
  }
}
class NotificationType {
  <<Enumeration>>
  SIGN_UP_CONFIRMED
  WAITLISTED
  PROMOTED
  REMOVED_INELIGIBLE
  HIKE_CANCELLED
  REMINDER
}
class DeliveryStatus {
  <<Enumeration>>
  PENDING
  SENT
  RETRYING
  SUPPRESSED
}
class Precipitation {
  <<Enumeration>>
  RAIN
  SNOW
}

Notification "1" o-- "1" Recipient : addressed to
Notification "1" o-- "1" MessageContent : carries
Notification "1" o-- "1" DeduplicationKey : unique by
Notification "1" o-- "0..1" WeatherWarning : warns
Notification "1" o-- "0..*" DeliveryAttempt : attempts
```

| Aggregate | Root | Members | Invariants |
|---|---|---|---|
| Notification | `Notification` | `Recipient`, `MessageContent`, `DeduplicationKey`, `WeatherWarning`, `DeliveryAttempt` | deduplication key unique (for REMINDER: hike + hiker, A09); weather warning only on REMINDER; HIKE_CANCELLED content contains the reason; SENT and SUPPRESSED are final; a pending REMINDER is suppressed if its hike or sign-up is cancelled before dispatch. |
| ReminderBatch | `ReminderBatch` | — | at most one batch per hike and hike date; contains only notifications for confirmed sign-ups. |

| Id reference | Target aggregate | Multiplicity |
|---|---|---|
| `Notification.recipientId` | `Hiker` (hikers) | each notification → exactly 1 hiker |
| `Notification.hikeId` | `Hike` (hikes) | each notification → exactly 1 hike |
| `Notification.signUpId` | `SignUp` within `HikeRoster` (registrations) | each notification → 0..1 sign-up |
| `ReminderBatch.hikeId` | `Hike` | each batch → exactly 1 hike; a hike → 0..1 batch |
| `ReminderBatch.notificationIds` | `Notification` | each batch → 0..* notifications |

### 5.6 Identity (generic)

```mermaid
classDiagram
direction LR
namespace UserAccountAggregate {
  class UserAccount {
    <<Entity - Aggregate Root>>
    id: AccountId
    loginEmail: EmailAddress
    hikerId: HikerId?
    roles: Set~Role~
    enabled: Boolean
    +verify(password) Boolean
    +changeLoginEmail(email)
  }
  class PasswordCredential {
    <<Value Object>>
    hash: String
    algorithm: String
    changedAt: Instant
  }
}
namespace SessionAggregate {
  class Session {
    <<Entity - Aggregate Root>>
    id: SessionId
    accountId: AccountId
    issuedAt: Instant
    expiresAt: Instant
    revokedAt: Instant?
    +isActiveAt(now) Boolean
    +revoke(now)
  }
}
class AuthenticatedActor {
  <<Value Object>>
  accountId: AccountId
  hikerId: HikerId?
  roles: Set~Role~
  +toActorRef() ActorRef
}
class SystemActor {
  <<Value Object>>
  jobId: String
  jobName: String
  +toActorRef() ActorRef
}
class ActorRef {
  <<Value Object>>
  kind: ActorKind
  accountId: AccountId?
  jobId: String?
}
class Role {
  <<Enumeration>>
  HIKER
  ADMINISTRATOR
}
class ActorKind {
  <<Enumeration>>
  USER
  SYSTEM
}

UserAccount "1" o-- "1" PasswordCredential : secured by
AuthenticatedActor ..> ActorRef : produces
SystemActor ..> ActorRef : produces
```

| Aggregate | Root | Members | Invariants |
|---|---|---|---|
| UserAccount | `UserAccount` | `PasswordCredential` | login email unique after normalization; only a hash is stored, never the password (A10); an account with role HIKER has a `hikerId`; organizer permission is derived from the hiker's certification (D15). |
| Session | `Session` | — | active iff not revoked and now < expiresAt; a revoked session cannot be reactivated. |

`AuthenticatedActor`, `SystemActor` and `ActorRef` are value objects outside any aggregate. The first two are transient (built by the trusted adapters, A15); `ActorRef` is the form stored in the audit records of other aggregates. An `ActorRef` of kind USER has an `accountId`; of kind SYSTEM, a `jobId`.

| Id reference | Target aggregate | Multiplicity |
|---|---|---|
| `UserAccount.hikerId` | `Hiker` (hikers) | each account → 0..1 hiker (none for administrators, A18); each hiker → exactly 1 account |
| `Session.accountId` | `UserAccount` | each session → exactly 1 account; an account → 0..* sessions |
| `ActorRef.accountId` | `UserAccount` | 0..1 per actor reference |

### 5.7 Overview of aggregates and id references

```mermaid
flowchart LR
  subgraph hikes
    Hike
  end
  subgraph registrations
    HikeRoster
  end
  subgraph hikers
    Hiker
    Invitation
  end
  subgraph trails
    Trail
    TrailDataImport
    SeasonPolicy
  end
  subgraph notifications
    Notification
    ReminderBatch
  end
  subgraph identity
    UserAccount
    Session
  end
  Hike -->|trailId 1| Trail
  Hike -->|organizerId 1| Hiker
  HikeRoster -->|hikeId 1| Hike
  HikeRoster -->|"signUps[*].hikerId 1 each"| Hiker
  Invitation -->|consumedBy 0..1| Hiker
  Trail -->|lastImportId 1| TrailDataImport
  Notification -->|recipientId 1| Hiker
  Notification -->|hikeId 1| Hike
  ReminderBatch -->|hikeId 1| Hike
  ReminderBatch -->|"notificationIds 0..*"| Notification
  UserAccount -->|hikerId 0..1| Hiker
  Session -->|accountId 1| UserAccount
```

## 6. Use case realizations

### 6.1 UC01 Browse Hikes

#### Level 1

```mermaid
sequenceDiagram
    actor User as Visitor or Registered User
    participant UseCase as «use case»<br/>UC01 Browse Hikes
    participant HF as «facade»<br/>HikesFacade
    participant TF as «facade»<br/>TrailsFacade
    participant PF as «facade»<br/>HikersFacade
    participant RF as «facade»<br/>RegistrationsFacade
    User->>UseCase: browseHikes(hikeSearchDto, actorContext?)
    opt actorContext != null and actorContext.roles contains HIKER or ORGANIZER
        UseCase->>PF: hiker = find(actorContext.userId)
    end
    alt hikeSearchDto.matchingSkillOnly and hiker == null
        UseCase-->>User: Rejected(UNAUTHENTICATED, message)
    else
        UseCase->>HF: hikes = all()
        Note over UseCase: Filter hike.schedule.localStartDate(zone) by hikeSearchDto.date<br/>and hike.difficulty by hikeSearchDto.difficulty when provided
        loop For each hike in hikes
            UseCase->>HF: joinable = isJoinableAt(hike, now)
            opt joinable == true and (hikeSearchDto.includeFull == true or hike.status == OPEN)
                UseCase->>TF: trail = find(hike.trailId)
                UseCase->>UseCase: matchesSkill = null
                opt hiker != null
                    UseCase->>RF: matchesSkill = isSkillEligible(hiker.profile.skillLevel, hike.difficulty)
                end
                opt (hikeSearchDto.trailName == null or trail.name contains hikeSearchDto.trailName)<br/>and (hikeSearchDto.matchingSkillOnly == false or matchesSkill == true)
                    UseCase->>PF: organizer = find(hike.organizerId)
                    UseCase->>RF: remainingSpots = remainingPlaces(hike.id)
                    UseCase->>UseCase: organizerName = organizer.profile.name
                    Note over UseCase: Build HikeSummary from hike, trail, organizerName, remainingSpots and matchesSkill<br/>Append it to browsingResults
                end
            end
        end
        Note over UseCase: Sort browsingResults by HikeSummary.startAt (instant), then HikeSummary.hikeId
        UseCase-->>User: Success(BrowseHikesResult(hikes = browsingResults))
    end
```

#### Level 2

##### HikesFacade.all() and isJoinableAt()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC01 Browse Hikes
    participant HF as «facade»<br/>HikesFacade
    participant HR as :HikeRepository
    participant Hike as hike:Hike
    UseCase->>HF: hikes = all()
    HF->>HR: hikes = findAll()
    loop For each hike in hikes
        UseCase->>HF: joinable = isJoinableAt(hike, now)
        HF->>Hike: joinable = isJoinableAt(now)
    end
```

##### TrailsFacade.find()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC01 Browse Hikes
    participant TF as «facade»<br/>TrailsFacade
    participant TR as :TrailRepository
    loop For each hike in hikes after availability, date and difficulty filtering
        UseCase->>TF: trail = find(hike.trailId)
        TF->>TR: trail = findById(id)
    end
```

##### HikersFacade.find()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC01 Browse Hikes
    participant PF as «facade»<br/>HikersFacade
    participant PR as :HikerRepository
    opt actorContext != null and actorContext.roles contains HIKER or ORGANIZER, before browsing
        Note over UseCase: Convert actorContext.userId to HikerId before calling find
        UseCase->>PF: hiker = find(actorContext.userId)
        PF->>PR: hiker = findById(id)
    end
    loop For each hike in hikes matching the requested filters
        UseCase->>PF: organizer = find(hike.organizerId)
        PF->>PR: organizer = findById(id)
    end
```

##### RegistrationsFacade.isSkillEligible()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC01 Browse Hikes
    participant RF as «facade»<br/>RegistrationsFacade
    participant Policy as :SkillEligibilityPolicy
    loop For each hike in hikes when hiker != null
        UseCase->>RF: matchesSkill = isSkillEligible(hiker.profile.skillLevel, hike.difficulty)
        RF->>Policy: matchesSkill = isEligible(skill, difficulty)
        Note over Policy: Returns difficulty.rank <= skill.rank + 1
    end
```

##### RegistrationsFacade.remainingPlaces()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC01 Browse Hikes
    participant RF as «facade»<br/>RegistrationsFacade
    participant RR as :HikeRosterRepository
    participant Roster as roster:HikeRoster
    loop For each hike in hikes matching the requested filters
        UseCase->>RF: remainingSpots = remainingPlaces(hike.id)
        RF->>RR: roster = findByHikeId(hikeId)
        RF->>Roster: remainingSpots = remainingPlaces()
    end
```

### 6.2 UC02 Register Hiker

#### Level 1

```mermaid
sequenceDiagram
    actor Visitor
    participant UseCase as «use case»<br/>UC02 Register Hiker
    participant HF as «facade»<br/>HikersFacade
    Visitor->>UseCase: registerHiker(dto)
    Note over UseCase: Validate input<br/>map profile, normalized email and accepted waiver
    Note over UseCase: Hash dto.password through a credential adapter
    UseCase->>HF: hiker = register(dto.invitationCode, email, profile, waiver, credential, today, actorRef, now)
    UseCase-->>Visitor: Success(RegisterHikerResult(hiker.id))
```

#### Level 2 — HikersFacade.register()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC02 Register Hiker
    participant HF as «facade»<br/>HikersFacade
    participant Ops as :DomainOperations
    participant IR as :InvitationRepository
    participant HR as :HikerRepository
    participant AR as :UserAccountRepository
    participant HFactory as :HikerFactory
    participant AFactory as :UserAccountFactory
    participant Invitation as invitation:Invitation
    participant Events as :DomainEventEmitter
    UseCase->>HF: hiker = register(code, email, profile, waiver, credential, today, actorRef, now)
    HF->>Ops: hiker = execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        HF->>IR: invitation = findByCode(code)
        Note over HF: Require an unused invitation
        HF->>HR: existingHiker = findByEmail(email)
        HF->>AR: existingAccount = findByEmail(email)
        Note over HF: Require both email lookups to be absent
        HF->>HFactory: hiker = create(email, profile, waiver, today, actorRef, now)
        HF->>AFactory: account = create(email, hiker.id, credential)
        HF->>Invitation: consume(hiker.id, now)
        HF->>HR: save(hiker)
        HF->>AR: save(account)
        HF->>IR: save(invitation)
        Note over HF: Track hiker, account and invitation<br/>return hiker
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

### 6.3 UC05 Sign Up for Hike

#### Level 1

```mermaid
sequenceDiagram
    actor Hiker
    participant UseCase as «use case»<br/>UC05 Sign Up for Hike
    participant RF as «facade»<br/>RegistrationsFacade
    Hiker->>UseCase: signUpForHike(dto, actorContext)
    UseCase->>RF: signUp = signUp(hikeId, actor, now)
    UseCase->>UseCase: waitlistPosition = null
    opt signUp.status is WAITLISTED
        UseCase->>RF: waitlistPosition = waitlistPosition(hikeId, signUp.id)
    end
    UseCase-->>Hiker: Success(SignUpForHikeResult(signUp.id, signUp.status, waitlistPosition))
```

#### Level 2 — RegistrationsFacade.signUp()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC05 Sign Up for Hike
    participant RF as «facade»<br/>RegistrationsFacade
    participant Ops as :DomainOperations
    participant KR as :HikerRepository
    participant HR as :HikeRepository
    participant RR as :HikeRosterRepository
    participant Ids as :SignUpIdFactory
    participant Hike as hike:Hike
    participant Roster as roster:HikeRoster
    participant Policy as :SkillEligibilityPolicy
    participant Events as :DomainEventEmitter
    UseCase->>RF: signUp = signUp(hikeId, actor, now)
    RF->>Ops: signUp = execute(block)
        Note over RF,Ops: Facade callback runs inside the transaction
        RF->>KR: hiker = findById(actor.requireHiker())
        RF->>HR: hike = findById(hikeId)
        RF->>Hike: joinable = isJoinableAt(now)
        Note over RF: Require joinable hike and caller different from organizer
        RF->>RR: roster = findByHikeId(hikeId)
        RF->>Ids: id = nextId()
        RF->>RF: admission = AdmissionFacts(hiker.membership.status, hiker.profile.skillLevel, hike.difficulty)
        RF->>Roster: id = signUp(id, hiker.id, admission, actorRef, now, eligibility)
        Roster->>Policy: eligible = canJoin(admission)
        Note over Roster: Require eligibility and no active duplicate<br/>allocate seat or FIFO entry
        RF->>Roster: remaining = remainingPlaces()
        opt remaining == 0 and hike.status is OPEN
            RF->>Hike: markFull(actorRef, now)
            RF->>HR: save(hike)
        end
        RF->>RR: save(roster)
        Note over RF: Track changed aggregates<br/>return sign-up matching id
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

#### Level 2 — RegistrationsFacade.waitlistPosition()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC05 Sign Up for Hike
    participant RF as «facade»<br/>RegistrationsFacade
    participant RR as :HikeRosterRepository
    participant Roster as roster:HikeRoster
    opt signUp.status is WAITLISTED
        UseCase->>RF: waitlistPosition = waitlistPosition(hikeId, signUp.id)
        RF->>RR: roster = findByHikeId(hikeId)
        RF->>Roster: waitlistPosition = waitlistPosition(signUpId)
    end
```

### 6.4 UC06 Cancel Sign-Up

#### Level 1

```mermaid
sequenceDiagram
    actor Hiker
    participant UseCase as «use case»<br/>UC06 Cancel Sign-Up
    participant RF as «facade»<br/>RegistrationsFacade
    Hiker->>UseCase: cancelSignUp(dto, actorContext)
    UseCase->>RF: hikeStatus = cancel(signUpId, actor, systemActor, now)
    UseCase-->>Hiker: Success(CancelSignUpResult(signUpId, CANCELLED, hikeStatus))
```

#### Level 2 — RegistrationsFacade.cancel()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC06 Cancel Sign-Up
    participant RF as «facade»<br/>RegistrationsFacade
    participant Ops as :DomainOperations
    participant RR as :HikeRosterRepository
    participant HR as :HikeRepository
    participant KR as :HikerRepository
    participant Roster as roster:HikeRoster
    participant Hike as hike:Hike
    participant Policy as :SkillEligibilityPolicy
    participant Events as :DomainEventEmitter
    UseCase->>RF: hikeStatus = cancel(id, actor, systemActor, now)
    RF->>Ops: hikeStatus = execute(block)
        Note over RF,Ops: Facade callback runs inside the transaction
        RF->>RR: roster = findBySignUpId(id)
        Note over RF: Locate entry<br/>require entry.hikerId equals actor.requireHiker()
        RF->>HR: hike = findById(roster.hikeId)
        RF->>Hike: joinable = isJoinableAt(now)
        Note over RF: Require joinable hike
        RF->>Roster: cancel(id, actorRef, systemActor, now, isStillEligible)
        Note over Roster: Require active entry<br/>evaluate candidates before changing state
        opt Entry had a confirmed seat
            loop For each sign-up in waiting (FIFO), until the first eligible hiker
                Roster->>RF: eligible = isStillEligible(hikerId)
                Note over RF: Callback supplied to roster.cancel<br/>not a facade API
                RF->>KR: candidate = findById(hikerId)
                opt candidate exists
                    RF->>RF: admission = AdmissionFacts(candidate.membership.status, candidate.profile.skillLevel, hike.difficulty)
                    RF->>Policy: eligible = canJoin(admission)
                end
                Note over RF: Missing candidate returns false<br/>admission uses current membership and skill
                RF-->>Roster: eligible
            end
        end
        Note over Roster: Cancel selected entry<br/>skip ineligible candidates and promote first eligible candidate
        RF->>Roster: remaining = remainingPlaces()
        opt remaining > 0 and hike.status is FULL
            RF->>Hike: reopen(actorRef, now)
            RF->>HR: save(hike)
        end
        RF->>RR: save(roster)
        RF->>Hike: hikeStatus = effectiveStatus(now)
        Note over RF: Track changed aggregates<br/>return hikeStatus
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

### 6.5 UC07 Update Hiker

#### Level 1

```mermaid
sequenceDiagram
    actor User as Hiker or Administrator
    participant UseCase as «use case»<br/>UC07 Update Hiker
    participant HF as «facade»<br/>HikersFacade
    alt Update profile
        User->>UseCase: updateHiker(dto, actorContext)
        Note over UseCase: Normalize email and map editable profile
        UseCase->>HF: updateProfile(hikerId, email, profile, today, actor, now)
    else Change membership
        User->>UseCase: updateMembershipStatus(dto, actorContext)
        UseCase->>HF: changeMembership(hikerId, status, actor, now)
    else Record certification
        User->>UseCase: recordLeaderCertification(dto, actorContext)
        UseCase->>HF: recordCertification(hikerId, certificate, today, actor, now)
    end
    UseCase-->>User: Success(UpdateHikerResult(dto.hikerId))
```

#### Level 2 — HikersFacade.updateProfile()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC07 Update Hiker
    participant HF as «facade»<br/>HikersFacade
    participant Ops as :DomainOperations
    participant HR as :HikerRepository
    participant AR as :UserAccountRepository
    participant Hiker as hiker:Hiker
    participant Account as account:UserAccount
    participant Events as :DomainEventEmitter
    UseCase->>HF: updateProfile(id, email, profile, today, actor, now)
    HF->>Ops: execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        Note over HF: Require caller is target hiker or administrator
        HF->>HR: hiker = findById(id)
        HF->>AR: account = findByHikerId(id)
        HF->>HR: emailOwner = findByEmail(email)
        HF->>AR: loginOwner = findByEmail(email)
        Note over HF: Require email is unused or belongs to this hiker/account
        HF->>Hiker: updateProfile(email, profile, today, actorRef, now)
        HF->>Account: changeLoginEmail(email, now)
        HF->>HR: save(hiker)
        HF->>AR: save(account)
        Note over HF: Track hiker and account
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

#### Level 2 — HikersFacade.changeMembership()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC07 Update Hiker
    participant HF as «facade»<br/>HikersFacade
    participant Ops as :DomainOperations
    participant HR as :HikerRepository
    participant Hiker as hiker:Hiker
    participant Events as :DomainEventEmitter
    UseCase->>HF: changeMembership(id, status, actor, now)
    HF->>Ops: execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        Note over HF: Require administrator before reading target
        HF->>HR: hiker = findById(id)
        HF->>Hiker: changeMembership(status, actorRef, now)
        HF->>HR: save(hiker)
        Note over HF: Track hiker
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

#### Level 2 — HikersFacade.recordCertification()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC07 Update Hiker
    participant HF as «facade»<br/>HikersFacade
    participant Ops as :DomainOperations
    participant HR as :HikerRepository
    participant Hiker as hiker:Hiker
    participant Events as :DomainEventEmitter
    UseCase->>HF: recordCertification(id, certificate, today, actor, now)
    HF->>Ops: execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        Note over HF: Require administrator before reading target
        HF->>HR: hiker = findById(id)
        HF->>Hiker: recordCertification(certificate, today, actorRef, now)
        HF->>HR: save(hiker)
        Note over HF: Track hiker
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

### 6.6 UC08 Close Hike

#### Level 1

```mermaid
sequenceDiagram
    actor Scheduler
    participant UseCase as «use case»<br/>UC08 Close Hike
    participant HF as «facade»<br/>HikesFacade
    Scheduler->>UseCase: closeHike(hikeId, systemContext)
    UseCase->>HF: changed = close(hikeId, systemActor, now)
    UseCase->>HF: hike = find(hikeId)
    UseCase->>HF: status = effectiveStatus(hike, now)
    UseCase-->>Scheduler: Success(CloseHikeResult(hikeId, status, changed))
```

#### Level 2 — HikesFacade.close()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC08 Close Hike
    participant HF as «facade»<br/>HikesFacade
    participant Ops as :DomainOperations
    participant HR as :HikeRepository
    participant Hike as hike:Hike
    participant Events as :DomainEventEmitter
    UseCase->>HF: changed = close(id, systemActor, now)
    HF->>Ops: changed = execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        HF->>HR: hike = findById(id)
        HF->>Hike: changed = close(systemActor.toActorRef(), now)
        Note over Hike: Require SYSTEM and due deadline<br/>transition only from effective OPEN/FULL
        opt changed
            HF->>HR: save(hike)
            Note over HF: Track hike
        end
    Note over Ops: Commit transaction
    opt Pending events exist
        Ops->>Events: emit(events)
    end
```

#### Level 2 — HikesFacade.effectiveStatus()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC08 Close Hike
    participant HF as «facade»<br/>HikesFacade
    participant HR as :HikeRepository
    participant Hike as hike:Hike
    UseCase->>HF: hike = find(hikeId)
    HF->>HR: hike = findById(id)
    UseCase->>HF: status = effectiveStatus(hike, now)
    HF->>Hike: status = effectiveStatus(now)
```

### 6.7 UC09 Send Hike Reminder

#### Level 1

```mermaid
sequenceDiagram
    actor Scheduler
    participant UseCase as «use case»<br/>UC09 Send Hike Reminder
    participant HF as «facade»<br/>HikesFacade
    participant TF as «facade»<br/>TrailsFacade
    participant NF as «facade»<br/>NotificationsFacade
    Scheduler->>UseCase: sendHikeReminder(hikeId, systemContext)
    UseCase->>HF: hike = find(hikeId)
    UseCase->>TF: trail = find(hike.trailId)
    Note over UseCase: Obtain forecast for trail.startingPoint and local hike date<br/>failure means no warning
    Note over UseCase: Format content and optional rain/snow warning
    UseCase->>NF: queuedCount = prepareReminder(hikeId, systemActor, now, warning, content)
    UseCase-->>Scheduler: Success(SendHikeReminderResult(hikeId, queuedCount, weatherWarningIncluded))
```

#### Level 2 — HikesFacade.find()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC09 Send Hike Reminder
    participant HF as «facade»<br/>HikesFacade
    participant HR as :HikeRepository
    UseCase->>HF: hike = find(hikeId)
    HF->>HR: hike = findById(id)
```

#### Level 2 — TrailsFacade.find()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC09 Send Hike Reminder
    participant TF as «facade»<br/>TrailsFacade
    participant TR as :TrailRepository
    UseCase->>TF: trail = find(hike.trailId)
    TF->>TR: trail = findById(id)
```

#### Level 2 — NotificationsFacade.prepareReminder()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC09 Send Hike Reminder
    participant NF as «facade»<br/>NotificationsFacade
    participant Ops as :DomainOperations
    participant HR as :HikeRepository
    participant RR as :HikeRosterRepository
    participant KR as :HikerRepository
    participant NR as :NotificationRepository
    participant BR as :ReminderBatchRepository
    participant NFactory as :NotificationFactory
    participant BFactory as :ReminderBatchFactory
    participant Policy as :ReminderPolicy
    participant Events as :DomainEventEmitter
    UseCase->>NF: queuedCount = prepareReminder(hikeId, systemActor, now, warning, content)
    NF->>Ops: queuedCount = execute(block)
        Note over NF,Ops: Facade callback runs inside the transaction
        NF->>HR: hike = findById(hikeId)
        Note over NF: Require non-cancelled hike
        NF->>Policy: due = isDue(hike.schedule.startAt, now)
        Note over NF: Require due == true
        NF->>NF: date = hike.schedule.localStartDate(reminderPolicy.zone)
        Note over NF: Require warning == null or warning.forecastDate == date
        NF->>BR: batch = findByHike(hikeId, date)
        alt batch == null
            NF->>RR: roster = findByHikeId(hikeId)
            NF->>NF: createdIds = mutableSetOf()
            loop For each entry in roster.signUps where status is CONFIRMED
                NF->>NF: key = DeduplicationKey.reminder(hikeId, entry.hikerId)
                NF->>NR: existing = findByKey(key)
                opt existing == null
                    NF->>KR: hiker = findById(entry.hikerId)
                    NF->>NF: recipient = Recipient(hiker.email)
                    NF->>NFactory: notification = create(REMINDER, hiker.id, hikeId, entry.id, recipient, content, key, now, warning)
                    NF->>NR: save(notification)
                    Note over NF: Track notification and collect its ID
                end
            end
            NF->>BFactory: batch = create(hikeId, date, systemActor.toActorRef(), now, warning != null, createdIds)
            NF->>BR: save(batch)
            Note over NF: Track batch<br/>return number of new notification IDs
        else
            Note over NF: Return zero<br/>existing reminders remain unchanged
        end
    Note over Ops: Commit transaction
    opt Pending events exist
        Ops->>Events: emit(events)
    end
```

### 6.8 UC10 Create Hike

#### Level 1

```mermaid
sequenceDiagram
    actor Organizer as Hiking Organizer
    participant UseCase as «use case»<br/>UC10 Create Hike
    participant HF as «facade»<br/>HikesFacade
    Organizer->>UseCase: createHike(dto, actorContext)
    Note over UseCase: Map DTO to trailId, schedule and capacity
    UseCase->>HF: hike = create(dto.title, dto.description, trailId, schedule, capacity, actor, now)
    UseCase-->>Organizer: Success(CreateHikeResult(hike.id, hike.status))
```

#### Level 2 — HikesFacade.create()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC10 Create Hike
    participant HF as «facade»<br/>HikesFacade
    participant Ops as :DomainOperations
    participant KR as :HikerRepository
    participant TF as «facade»<br/>TrailsFacade
    participant Policy as :HikeSchedulingPolicy
    participant HFactory as :HikeFactory
    participant RFactory as :HikeRosterFactory
    participant HR as :HikeRepository
    participant RR as :HikeRosterRepository
    participant Events as :DomainEventEmitter
    UseCase->>HF: hike = create(title, description, trailId, schedule, capacity, actor, now)
    HF->>Ops: hike = execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        HF->>KR: organizer = findById(actor.requireHiker())
        HF->>TF: trail = find(trailId)
        HF->>TF: snapshot = freshSnapshot(now)
        HF->>TF: seasons = currentSeasons()
        HF->>Policy: checkCreation(schedule, trail, snapshot, seasons, organizer, now)
        Note over Policy: Check future deadline, fresh permitted trail, season and organizer qualification
        HF->>HFactory: hike = create(title, description, schedule, capacity, trail, snapshot, seasons, organizer, actorRef, now)
        HF->>RFactory: roster = create(hike.id, capacity)
        HF->>HR: save(hike)
        HF->>RR: save(roster)
        Note over HF: Track hike and roster<br/>return hike
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

#### Level 2 — TrailsFacade reads used by creation

```mermaid
sequenceDiagram
    participant HF as «facade»<br/>HikesFacade
    participant TF as «facade»<br/>TrailsFacade
    participant TR as :TrailRepository
    participant IR as :TrailDataImportRepository
    participant SR as :SeasonPolicyRepository
    participant Snapshot as snapshot:TrailDataImport
    HF->>TF: trail = find(trailId)
    TF->>TR: trail = findById(id)
    HF->>TF: snapshot = freshSnapshot(now)
    TF->>IR: snapshot = latestSuccessful()
    Note over TF: Require snapshot exists
    TF->>Snapshot: fresh = isFreshAt(now)
    Note over TF: Require fresh == true
    HF->>TF: seasons = currentSeasons()
    TF->>SR: seasons = current()
```

### 6.9 UC11 Cancel Hike

#### Level 1

```mermaid
sequenceDiagram
    actor User as Hiking Organizer or Administrator
    participant UseCase as «use case»<br/>UC11 Cancel Hike
    participant HF as «facade»<br/>HikesFacade
    User->>UseCase: cancelHike(dto, actorContext)
    UseCase->>HF: cancelledSignUpCount = cancel(hikeId, reason, actor, now)
    UseCase-->>User: Success(CancelHikeResult(dto.hikeId, CANCELLED, cancelledSignUpCount))
```

#### Level 2 — HikesFacade.cancel()

```mermaid
sequenceDiagram
    participant UseCase as «use case»<br/>UC11 Cancel Hike
    participant HF as «facade»<br/>HikesFacade
    participant Ops as :DomainOperations
    participant HR as :HikeRepository
    participant RR as :HikeRosterRepository
    participant Hike as hike:Hike
    participant Roster as roster:HikeRoster
    participant Events as :DomainEventEmitter
    UseCase->>HF: cancelledSignUpCount = cancel(id, reason, actor, now)
    HF->>Ops: cancelledSignUpCount = execute(block)
        Note over HF,Ops: Facade callback runs inside the transaction
        HF->>HR: hike = findById(id)
        Note over HF: Require caller is hike organizer or administrator
        HF->>RR: roster = findByHikeId(id)
        HF->>Hike: cancel(reason, actorRef, now)
        Note over Hike: Require not already cancelled and now before start
        HF->>Roster: cancelledIds = cancelAll(actorRef, now)
        Note over Roster: Cancel active entries only<br/>preserve prior cancellations
        HF->>HR: save(hike)
        HF->>RR: save(roster)
        Note over HF: Track hike and roster<br/>return cancelledIds.size
    Note over Ops: Commit before publishing pending events
    Ops->>Events: emit(events)
```

## 7. Generative AI declaration

<!-- SEG3102 Project. Haojian Wang, 300411829 -->

No generative AI tool was used for the design (domain model, use case realizations, design decisions).

| Member | Tool and version | Parts of the code | What it was asked to do | How the result was checked |
|---|---|---|---|---|
| Haojian Wang | Claude Code | Cucumber step definitions and test stubs (`src/test/kotlin/contracts`), the Gradle test configuration, the GitHub Actions workflow (`.github/workflows/contracts.yml`), the empty use case skeletons used for the first failing run, the D1 contract updates listed in `src/test/resources/contracts/README.md`, and the notification queuing added to `SignUpForHikeImpl`, `CancelSignUpImpl` and `CancelHikeImpl` | Write the step definitions and stubs from our contracts and domain code, wire them to the use case implementations, and add the missing confirmation, waitlist, promotion and cancellation emails required by the contracts | Ran `./gradlew test` locally: 94/94 failing on the empty skeletons, 94/94 passing on the implementations. Injected six deliberate bugs into a throwaway implementation and confirmed each one made a contract fail. Reviewed the code before committing. |
| Lige Xiao | _to complete_ | | | |
| Katie Liu | _to complete_ | | | |
| Mark Chen | _to complete_ | | | |
| Miller Ding | _to complete_ | | | |

### Continuous integration runs

*Haojian Wang: *

- First run, all contracts failing (branch `tdd-red`, step definitions and stubs with empty use case skeletons): https://github.com/SEG3102-Fall2026/seg3102-f26-group-03/actions/runs/42563633534
- Run with all contracts passing (`main`): https://github.com/SEG3102-Fall2026/seg3102-f26-group-03/actions/runs/42563653002

The implementation pull request (#8) reached `main` before the workflow did, so the failing run was executed on `tdd-red`, a branch kept at the last commit before the implementations.

## 8. References

- **[R1]** SEG 3102, Fall 2026. *The Cairn Hiking Event Management System (CAR-HMS): Initial requirements document*, CAR-Req-01, supplied file `initial-requirements-CAR.pdf`.
- **[R2]** Group 03. *Deliverable 1 - Initial Domain*, `docs/Deliverable1_InitialAnalysisReport.md`, October 11, 2026, with the domain READMEs, query DTOs and contracts in this repository.
- **[R3]** SEG 3102, Fall 2026. *Deliverable 2* instructions.
- **[R4]** SEG 3102, Fall 2026. *Deliverable 1: elements of solution*, supplied by the professor.

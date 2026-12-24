# Cairn Hiking Event Management System (CAR-HMS)

## 1. Cover page

**Team:** Group 03  
**Product:** Cairn Hiking Event Management System (CAR-HMS)  
**Deliverable:** 1 - Initial Domain  
**Course:** SEG 3102, Fall 2026  
**Institution:** University of Ottawa  
**Professor:** Boqi Chen  
**Date:** October 11, 2026

| Team member | GitHub username | Student number |
|---|---|---|
| Lige Xiao | LigeX | 300339746 |
| Haojian Wang| Whj1an | 300411829 |
|Katie Liu |WhoIsKatie | 300126321 |
|Mark Chen | marks-code | 300354734 |
|Miller Ding |mding022|300361017|



## 2. Executive summary

This report presents the initial domain analysis of CAR-HMS for the course evaluator, Cairn Hiking Club stakeholders and the development team. It identifies the system boundary, seven subdomains and all twelve use cases, and turns the nine required application use cases into Kotlin interfaces, command input DTOs and initial Cucumber contracts. The model emphasizes organizer eligibility, skill-based admission, capacity and FIFO waitlists, accountable lifecycle transitions and resilient notifications; unresolved requirements are handled by explicit provisional assumptions.

**Intended readers:** the course professor and teaching assistants, the Cairn Hiking Club stakeholders, and the CAR-HMS development team.

The final system must use Angular/TypeScript and Kotlin/Spring Boot [R1, section 2.3]. Deliverable 1 supplies analysis and contract structure rather than a working event-management application [R2, section 2].

## 3. Team and roles

| Member | Deliverable work prepared | Actual share / hours |
|---|---|---|
| Lige Xiao | Prepared this initial report, assumptions and bonus analysis, context diagram, use-case descriptions, domain package READMEs, Kotlin interfaces/input DTOs, initial Cucumber contracts and traceability, with AI assistance. Team review and refinement remain necessary. | 12 hours/more than 50%. |
| Mark Chen| Made completed document for basis of initial report | 4 hours |
|Miller Ding | Collaborated on deliverable documents, worked with the team on reviewing and refining code structure and accuracy.| 4 hours |
| Katie Liu | Created the initial report outline, worked with team to review and refine analysis and initial contracts. | 4 hours |
| Haojian Wang | Merged code structure implementation approach with teams approach. | 4 hours |

 The team must record actual review/implementation contributions and explain any legitimate imbalance before submission. This draft is not evidence of equal participation; GitHub history and the final contribution table should reflect the work actually performed [R2, sections 1 and 5].

## 4. Assumptions

All decisions below are provisional resolutions for the initial model. They are distinct from explicit CAR-Req-01 requirements and should be confirmed with the club.

### A01. Public registration exception

In addition to *Browsing*, the invitation-based *Register Hiker* is available to visitors (unauthenticated users) despite the general authentication rule. Similarly, *Sign In* is publically available. All other services require a server-verified identity.

### A02. Skill and difficulty mapping

Trail difficulty and Hiker skill levels are comparable and can be standardized such that BEGINNER/EASY = 0, INTERMEDIATE/MODERATE = 1, ADVANCED/DIFFICULT = 2, EXPERT/MOST_DIFFICULT = 3, respectively. With this number-based standardized leveling, Hikers (registered users) can register for hikes on trails with difficulty <= skill + 1. This resolves the glossary wording that suggests only the same or next level. An organizer may lead only difficulty <= organizer level.

### A03. Open and full visibility

Default public browsing lists only OPEN hikes. An explicit include Full filter also lists FULL hikes before their deadlines so hikers can discover waitlists; CLOSED, CANCELLED and COMPLETED hikes are excluded from this browse operation. Matching means skill eligibility only; active membership remains a separate admission rule.

### A04. Trail season boundaries

Until NCC provides precise usable dates or the club clarifies them, summer means April 1-November 30 inclusive, winter December 1-March 31 inclusive, and year-round all dates, evaluated in America/Toronto. These dates are a provisional club policy, not an assertion about NCC closures.

### A05. Time and deadline boundaries

Use an authoritative server clock. Store instants/offset timestamps; display and evaluate local dates in America/Toronto. Creation requires start > now, now < deadline < start, and deadline >= start minus 14 x 24 hours. At now == deadline, both sign-up and cancellation are rejected even if the closing job is delayed. A certificate is valid inclusively from issue date to expiry date on the local hike date.

### A06. Automatic audit and completion

Scheduled transitions record the reserved SYSTEM identity, job ID and timestamp. User-triggered transitions record the authenticated user and timestamp. A non-cancelled hike is considered completed once its start instant passes; this is derived, not an attendance record. Waitlist promotions record SYSTEM plus the triggering cancellation actor.

### A07. Capacity, duplication and promotion

Capacity counts hikers, excluding the leader. Only one active sign-up per hiker/hike is allowed. Seat changes and state transitions are atomic. On promotion, recheck membership and skill; cancel and notify ineligible entries, then promote the first eligible remaining entry in original sign-up order. Cancelled entries do not prevent a later new sign-up before the deadline.

### A08. External-service continuity

Retain the last successful NCC snapshot. Existing hikes remain browsable during an NCC outage; new creation needs a known snapshot no older than seven days, otherwise it is rejected without mutation. Weather failure omits the warning only. Email failures leave committed state intact and place a message in a persistent retry queue. Registration requires an externally issued, locally verifiable invitation code; invitation issuance stays outside scope.

### A09. Reminder schedule and retries

A trusted daily job runs at 09:00 America/Toronto for hikes starting on the next local calendar date, rather than exactly 24 hours later. The command checks that date at invocation. One logical reminder per hike/hiker is queued; repeated jobs do not duplicate it. Delivery attempts may retry. Cancelled/completed hikes and non-confirmed sign-ups receive no reminder. Pending reminders are suppressed if the hike/sign-up is cancelled before dispatch.

### A10. Profile and credential changes

Email is trimmed and case-normalized for uniqueness and authentication. Registration collects a password to support Sign In; a later secure adapter hashes it and never logs it. A hiker may update their own full editable profile; administrators may maintain any profile. Membership and certification changes use separate administrator-only commands. Self-service profile edits cannot modify waiver history or leader credentials.

### A11. Liability and invitation validation

Determine age on the registration local date. A named guardian must accept for an under-18 hiker; otherwise the adult accepts. Record the acceptance timestamp from the server. Reject invalid/used invitation codes and consume a valid code atomically with account creation; one code authorizes one account. The club supplies the code validation data through an external administrative process.

### A12. Invalid input and failure effects

Require nonblank identifiers, names, contact/address fields, titles, descriptions, certificate numbers and cancellation reasons; validate email/phone formats, non-future birth date, positive duration/capacity and ordered certificate dates. Failed validation or authorization has no state/audit/email side effects. Concurrent stale writes return CONFLICT or are re-evaluated atomically; they cannot oversubscribe a hike.

### A13. Membership changes and existing hikes

Expired/suspended members cannot make new sign-ups or be promoted. Existing confirmed sign-ups are retained on membership change because retroactive removal is unspecified. Leader approval changes govern subsequent creation, without automatically cancelling previously scheduled hikes. The club must confirm this policy before implementation.

### A14. Trail usage report interpretation

Use an inclusive local-date range on scheduled hike start date. Number of hikes counts all scheduled hikes on the selected trail in that range, including cancelled hikes; cancelled count is a separate subset. Participants counts confirmed sign-ups on non-cancelled hikes at report time, summed per hike, excluding leaders. This measures registrations, not attendance or unique people. Empty periods produce zero counts.

### A15. Protected system execution

ActorContext and SystemContext are supplied by trusted authentication/scheduler adapters and validated at the application boundary. DTOs contain requested data only; clients cannot select their role, current time or automatic-job identity. Browse returns public hike data without participant names/contact details; membership and emergency information require authorized access.

## 5. System context diagram

```mermaid
flowchart LR
    visitor[Visitor / club member without account]
    hiker[Authenticated hiker]
    organizer[Approved hiking organizer]
    admin[Administrator]
    club[Club membership and invitation processes]
    ncc[NCC published trail data]
    weather[Weather forecast service]
    mail[Email delivery service]
    recipient[Hiker email inbox]
    subgraph boundary[CAR-HMS system boundary]
        web[Angular web interface]
        app[Kotlin / Spring Boot backend]
        jobs[Internal scheduler]
        db[(Protected database and notification outbox)]
        web <--> app
        jobs -->|close deadlines and prepare reminders| app
        app <--> db
    end
    visitor -->|browse hikes and invitation-based registration| web
    hiker -->|browse, sign up, cancel own sign-up, update profile| web
    organizer -->|create and cancel own hikes| web
    admin -->|maintain accounts, approve leaders, cancel hikes, request reports| web
    club -->|externally issued invitation and membership records| app
    app -->|read NCC data through an adapter| ncc
    app -->|forecast for trail starting point and hike date| weather
    app -->|confirmation, promotion, cancellation and reminder messages| mail
    mail --> recipient
```

Organizers are hikers with additional approval; administrators are registered users with administrative permissions. Visitor registration is the exception in A01. The internal scheduler and database are inside CAR-HMS; NCC, weather, email and the club's membership/invitation processes are outside. Physical hike execution, attendance tracking, HR management, membership enrollment and invitation issuance are out of scope [R1, sections 1.3-1.5]. The MVP runs locally through current web browsers and protects stored hiker information with authentication and encryption [R1, sections 1.4 and 2.2]. Adapter outages are handled by A08.

## 6. Subdomain decomposition

| Subdomain / package | Classification | Rationale and responsibility |
|---|---|---|
| `domain.hikes` | Core | Scheduling eligible hikes and maintaining their accountable lifecycle are central to the club's event offering. Owns hike information and scheduling/leader rules. [R1, 1.5; Create/Close/Cancel Hike] |
| `domain.registrations` | Core | Matching skill to hike difficulty and allocating capacity/FIFO waitlists directly address the club's desire for control over event matching. Owns sign-ups, queue order and seat allocation. [R1, 1.2 and 1.5; Sign Up/Cancel Sign-Up] |
| `domain.hikers` | Supporting | Profiles, waiver and qualification/status records enable the core workflows but are not the main event-management differentiator. Records existing membership status and administrator-approved leaders. [R1, Register/Update Hiker] |
| `domain.trails` | Supporting | Translating NCC data into usable scheduling constraints enables hikes without making CAR-HMS a trail-authoring system. Owns the read-only local projection and freshness policy. [R1, 1.2, 1.3 and 2.3] |
| `domain.notifications` | Generic | Reliable email delivery and weather-enhanced reminder preparation use widely available mechanisms. They consume hiking outcomes; they do not decide admission or capacity. [R1, Sign Up/Cancel/Reminder summaries] |
| `domain.identity` | Generic | Authentication, sessions and role enforcement are common infrastructure concerns applied to the club's roles. Supplies trusted identity; does not manage club employment or membership enrollment. [R1, 2.2; Sign In/Out] |
| `domain.reports` | Supporting | Trail usage statistics help administrators review how trails are used, but they are not the club's main event-management differentiator. Owns the trail usage report (number of hikes, participants and cancelled hikes for a trail and period); reads hike and sign-up data without owning it. [R1, Generate Trail Usage Report] |

Every listed package has a README under `src/main/kotlin/domain/`. Hike seat/state changes and registrations require an atomic coordination boundary; an implementation must not allow independent updates to oversubscribe capacity. The reports subdomain only reads hike and registration data; it never changes them. The classification is our analysis, not a taxonomy prescribed by the client.

## 7. Use case analysis

Source: CAR-Req-01 section 3.2 [R1]. Priorities retain the document's numbers. Each rejected flow preserves state and sends no success notification unless a committed notification retry is explicitly described. Authentication checks precede protected data access. Server clock and trusted identity apply throughout (A05, A15).

### UC01. Browse Hikes

**Priority:** 5  
**Primary actor:** Visitor or registered user

**Preconditions:** The system has a local projection of hikes. Authentication is optional; a skill-only search requires a hiker account.

**Main flow:**

1. The actor opens the hike list and may enter trail-name, local-date and difficulty filters.
2. The system reads OPEN hikes before their registration deadlines and applies the filters; includeFull additionally permits FULL hikes under A03.
3. The system orders results by start instant ascending (hike ID breaks ties) and returns hike information, organizer name, trail/starting point and remaining capacity.
4. For a signed-in hiker, the system marks skill matches using A02; matchingSkillOnly limits results to those matches.

**Postconditions:** A public list is returned without changing state; no hiker profile or waitlist identities are disclosed.

**Alternative / failure flows:**

- No matches: return an empty list.
- Visitor requests matchingSkillOnly: reject UNAUTHENTICATED.
- NCC service unavailable: browse existing hikes using the stored projection (A08).
- A deadline has passed but the close job has not run: omit the hike from this browse operation.

**Application mapping:** `BrowseHikes.browseHikes(HikeSearchDto, ActorContext?)`

### UC02. Register Hiker

**Priority:** 6  
**Primary actor:** Visitor who is an existing club member

**Preconditions:** The club has issued an invitation code outside CAR-HMS. The visitor can access the public registration operation (A01).

**Main flow:**

1. The member supplies an invitation code, email/password and all profile fields: name, phone, home address, birth date, emergency contact and skill.
2. The member accepts the liability waiver; for a member younger than 18, a legal guardian accepts and supplies their name.
3. The system validates the locally verifiable invitation, normalized email uniqueness, complete valid profile and age-dependent waiver (A10-A12).
4. The system atomically consumes the code, stores the account with a securely hashed credential, records the waiver and creates ACTIVE membership status.

**Postconditions:** A uniquely identified hiker account with ACTIVE membership and waiver evidence exists. The hiker may sign in and then sign up for an eligible hike; registration does not automatically authenticate a session.

**Alternative / failure flows:**

- Invalid/used code: reject INVALID_INVITATION.
- Existing normalized email: reject EMAIL_ALREADY_USED without consuming the code.
- Missing waiver or under-18 guardian: reject WAIVER_REQUIRED or GUARDIAN_REQUIRED.
- Invalid profile/password: reject INVALID_INPUT; no account or invitation consumption occurs.

**Application mapping:** `RegisterHiker.registerHiker(HikerCreateDto)`

### UC03. Sign In

**Priority:** 10  
**Primary actor:** Registered user

**Preconditions:** An account and securely stored credential exist; the user has no valid session for this request.

**Main flow:**

1. The user submits their email and password.
2. The system normalizes the email and validates the credential through the identity adapter.
3. The system establishes a session and trusted roles from stored authorization records, then presents permitted functionality.

**Postconditions:** A valid authenticated session exists with only the user's authorized roles.

**Alternative / failure flows:**

- Unknown email or incorrect password: return a generic authentication failure without creating a session.
- Credential verification/storage unavailable: authentication fails safely; do not grant access.

**Application mapping:** Documented only: excluded from Deliverable 1 interfaces by [R2, section 2].

### UC04. Sign Out

**Priority:** 11  
**Primary actor:** Signed-in registered user

**Preconditions:** The user has an authenticated session.

**Main flow:**

1. The user requests sign out.
2. The system invalidates the session and removes its client authentication state.
3. The interface returns to visitor access.

**Postconditions:** The former session cannot authorize protected commands; public browsing remains available.

**Alternative / failure flows:**

- Already expired/invalid session: clear client authentication state and return visitor access.

**Application mapping:** Documented only: excluded from Deliverable 1 interfaces by [R2, section 2].

### UC05. Sign Up for Hike

**Priority:** 3  
**Primary actor:** Authenticated hiker

**Preconditions:** The actor is an authenticated hiker with ACTIVE membership. The selected hike exists, is OPEN or FULL, is before its deadline and matches A02. No active duplicate sign-up exists.

**Main flow:**

1. The hiker selects a hike from the browse view and confirms sign-up.
2. The system rechecks identity, membership, skill, deadline, state and duplication under an atomic seat-allocation operation.
3. If a place is available, the system creates a CONFIRMED sign-up and records the server timestamp; taking the last place changes the hike to FULL with actor/timestamp audit.
4. Otherwise the system creates a WAITLISTED sign-up at the end of the FIFO queue and determines its current position.
5. The system commits the outcome and queues a confirmation or waitlist-position email.

**Postconditions:** Exactly one active sign-up is created; capacity is not exceeded; the result gives confirmed/waitlisted status and position only when waitlisted. A notification is queued after commit.

**Alternative / failure flows:**

- EXPIRED/SUSPENDED membership: reject INACTIVE_MEMBERSHIP.
- Difficulty above the allowed level: reject SKILL_MISMATCH.
- At/after deadline: reject REGISTRATION_CLOSED; closed/cancelled/completed before deadline: reject HIKE_NOT_JOINABLE.
- Duplicate active sign-up: reject DUPLICATE_SIGN_UP.
- Concurrent last-seat requests: atomically confirm one and waitlist the next; email failure does not roll back either registration.

**Application mapping:** `SignUpForHike.signUpForHike(SignUpCreateDto, ActorContext)`

### UC06. Cancel Sign-Up

**Priority:** 4  
**Primary actor:** Authenticated sign-up owner

**Preconditions:** The selected sign-up belongs to the actor, is CONFIRMED or WAITLISTED, and its hike has not reached the deadline or been cancelled/completed.

**Main flow:**

1. The hiker selects one of their active sign-ups and confirms withdrawal.
2. The system validates ownership and deadline using the server clock, then marks the sign-up CANCELLED.
3. If a confirmed place opened, the system visits waitlisted entries in original order, cancels/notifies those now ineligible under A07, and promotes the first eligible entry to CONFIRMED.
4. The system recalculates remaining spots: the hike stays FULL if capacity remains reached, otherwise becomes OPEN. State/promotion audits identify the triggering actor and system.
5. The system commits atomically and queues the promoted hiker's email and any ineligibility notices.

**Postconditions:** The selected sign-up is cancelled; a free seat is allocated fairly when an eligible waitlisted hiker exists; hike state and capacity agree.

**Alternative / failure flows:**

- Another hiker's sign-up: reject FORBIDDEN.
- At/after deadline: reject REGISTRATION_CLOSED even when the scheduled close job is delayed.
- Already cancelled sign-up: reject SIGN_UP_NOT_ACTIVE.
- Cancelling a waitlisted entry does not release a confirmed seat; remove it from FIFO ordering.
- No eligible waitlist entry: leave a free place and set hike OPEN.

**Application mapping:** `CancelSignUp.cancelSignUp(SignUpCancelDto, ActorContext)`

### UC07. Update Hiker

**Priority:** 7  
**Primary actor:** Authenticated hiker or administrator

**Preconditions:** The target hiker exists. A hiker may edit their own profile; an administrator may maintain profiles, membership status or leader certification.

**Main flow:**

1. The system presents the current permitted hiker information in an authorized form.
2. The actor submits a profile replacement, a membership-status change, or a certification/organizer-level record.
3. The system checks the operation-specific permissions and validates the changed data, including normalized email uniqueness and certificate date ordering.
4. The system stores the update and records the acting user; approved valid leader credentials establish organizer eligibility for subsequent hike creation.

**Postconditions:** Only authorized fields change; membership/leader state cannot be changed through the profile DTO. Existing hike/sign-up treatment follows A13.

**Alternative / failure flows:**

- Hiker edits another profile or submits an administrative command: reject FORBIDDEN.
- Duplicate email or invalid profile: reject EMAIL_ALREADY_USED or INVALID_INPUT.
- Blank certificate number, issue date after expiry, expired/not-yet-effective approval: reject INVALID_CERTIFICATION.
- Concurrent stale update: reject CONFLICT rather than silently overwrite.

**Application mapping:** `UpdateHiker.updateHiker`, `updateMembershipStatus`, `recordLeaderCertification` with their dedicated DTOs and ActorContext.

### UC08. Close Hike

**Priority:** 2  
**Primary actor:** Trusted internal scheduler

**Preconditions:** The target hike exists and the caller is a trusted system job. Server time has reached the registration deadline.

**Main flow:**

1. The scheduler requests closure for the hike.
2. The system rechecks current state and deadline, then atomically changes OPEN/FULL to CLOSED.
3. The system records a lifecycle event with SYSTEM identity, job ID and server timestamp.
4. Subsequent signup/cancellation commands enforce the deadline regardless of scheduler timing.

**Postconditions:** A due joinable hike is CLOSED and no further signup or signup cancellation is accepted. Existing active sign-ups are retained.

**Alternative / failure flows:**

- Before deadline: reject NOT_DUE.
- Already CLOSED/CANCELLED/COMPLETED: return unchanged status with changed=false and no additional lifecycle event.
- Untrusted or user caller: deny system operation.

**Application mapping:** `CloseHike.closeHike(hikeId, SystemContext)`

### UC09. Send Hike Reminder

**Priority:** 9  
**Primary actor:** Trusted internal scheduler; weather and email services are supporting actors

**Preconditions:** A trusted job selects a non-cancelled/non-completed hike starting on the next local calendar date. Reminder timing follows A09.

**Main flow:**

1. At the daily job, the system loads the hike, its NCC starting point and current CONFIRMED sign-ups.
2. The system asks the weather service for the forecast at that starting point for the hike date.
3. For each eligible recipient, the system prepares date, start time, trail and starting-point details; predicted rain/snow adds a warning.
4. If the forecast is unavailable, the system prepares the same reminder without a weather warning.
5. The system durably queues only reminders not already recorded for that hike/hiker; the email adapter sends or retries them.

**Postconditions:** Each confirmed hiker has at most one logical reminder queued, with appropriate warning if available. WAITLISTED/CANCELLED sign-ups receive none.

**Alternative / failure flows:**

- Wrong local day: reject NOT_DUE.
- Cancelled/completed hike: reject HIKE_NOT_JOINABLE.
- Weather outage: reminders still queue without warning.
- Repeated job: queuedCount=0 for already queued recipients; email delivery failure retains retry state.
- No confirmed sign-ups: successful batch queues zero messages.

**Application mapping:** `SendHikeReminder.sendHikeReminder(hikeId, SystemContext)`

### UC10. Create Hike

**Priority:** 1  
**Primary actor:** Authenticated approved hiking organizer

**Preconditions:** The actor is an approved organizer. Their certificate and level allow the selected hike date/difficulty. A fresh usable NCC trail snapshot exists.

**Main flow:**

1. The organizer enters title, description, NCC trail, start date/time, expected duration, deadline and capacity.
2. The system validates a future start, positive capacity/duration, nonblank information and now < deadline < start with the 14-day bound (A05).
3. The system validates an actual NCC National Capital Region trail permitting hiking and its season under A04; difficulty comes from NCC.
4. The system verifies certificate issue <= hike local date <= expiry and organizer level >= trail difficulty.
5. The system assigns a unique hike ID, stores it as OPEN with the acting organizer, and records the creator/time lifecycle event.

**Postconditions:** A complete uniquely identified OPEN hike exists, its difficulty comes from its trail, and eligible hikers may sign up immediately.

**Alternative / failure flows:**

- Unknown/stale NCC snapshot: reject TRAIL_DATA_UNAVAILABLE; known disallowed/non-regional trail: reject TRAIL_NOT_ALLOWED.
- Date outside season: reject TRAIL_OUT_OF_SEASON.
- Invalid certificate or insufficient organizer level: reject INVALID_CERTIFICATION or ORGANIZER_LEVEL_TOO_LOW.
- Invalid dates/capacity/duration/information: reject INVALID_INPUT.
- No created hike, lifecycle event or success notification remains after rejection.

**Application mapping:** `CreateHike.createHike(HikeCreateDto, ActorContext)`

### UC11. Cancel Hike

**Priority:** 8  
**Primary actor:** The hike's organizer or an administrator

**Preconditions:** The target hike exists, has not started and is not already cancelled. The actor is its organizer or an administrator.

**Main flow:**

1. The actor selects the hike and supplies a nonblank cancellation reason.
2. The system validates identity, authority and server time; a CLOSED hike can still be cancelled before start.
3. The system atomically sets the hike to CANCELLED and all CONFIRMED/WAITLISTED sign-ups to CANCELLED, retaining historical records.
4. The system records the actor/time/reason lifecycle event.
5. The system queues an email with the reason for every hiker whose active sign-up was cancelled.

**Postconditions:** The hike and all formerly active sign-ups are cancelled; affected hikers have cancellation notifications queued; no further signup is accepted.

**Alternative / failure flows:**

- Other organizer or ordinary hiker: reject FORBIDDEN.
- At/after start: reject HIKE_ALREADY_STARTED.
- Already cancelled: reject HIKE_ALREADY_CANCELLED without duplicate mail.
- Blank reason: reject INVALID_INPUT.
- Email service failure: keep the cancellation committed and retry notifications.

**Application mapping:** `CancelHike.cancelHike(HikeCancelDto, ActorContext)`

### UC12. Generate Trail Usage Report

**Priority:** 12  
**Primary actor:** Authenticated administrator

**Preconditions:** The actor is an administrator and selects a known trail and valid inclusive local-date range.

**Main flow:**

1. The administrator enters a trail identifier, start date and end date.
2. The system checks authorization and that start date <= end date.
3. The system selects that trail's hikes by scheduled start date within the inclusive range.
4. The system calculates total hikes, cancelled hikes and participants using A14, and presents the statistics and filter period.

**Postconditions:** A report is returned without mutation, explicitly describing participant counts as registrations rather than observed attendance.

**Alternative / failure flows:**

- Non-administrator: deny report access.
- Unknown trail or reversed period: reject the request.
- No hikes in range: return zero counts; current NCC service availability is not required for stored historical records.

**Application mapping:** Documented only: excluded from Deliverable 1 interfaces by [R2, section 2].

## 8. Bonus: requirements analysis

This section explains why source statements require decisions. It is separate from the decisions in section 4, and contains exactly five items [R2, section 3]. Quotes refer to [R1]; PDF line wrapping is normalized.

### B01. Public registration versus authentication

**Source:** Section 2.2: "All access to the CAR-HMS functionalities other than browsing open hikes shall require authentication and authorization." Section 1.5 nevertheless allows a visitor member to register using an invitation code.

**Gap:** A first-time member has no account with which to authenticate registration. Sign In itself also cannot require an existing authenticated session.

**Resolution and impact:** A01 explicitly exempts invitation-based registration and Sign In. RegisterHiker has no ActorContext parameter; its contracts require invitation/waiver checks and do not permit unauthenticated signup for hikes.

**Next client meeting:** Ask the club to approve these public exceptions and confirm how invitation validation information is securely supplied without introducing invitation issuance into scope.

### B02. Skill terminology and eligibility range

**Source:** Section 1.5: "A hiker may only sign up for hikes rated at their skill level or one level above it when their membership is active." The trail difficulty labels differ from hiker skill labels, and section 3.2 describes difficulty as "at most one level above their skill level".

**Gap:** There is no mapping between the two vocabularies; the two eligibility phrases disagree about easier hikes.

**Resolution and impact:** A02 defines an ordinal mapping and permits easier hikes through one level above, following the use-case summary. Browse matching and SignUpForHike contracts use the same mapping, including an expert signing up for an easy hike and a beginner rejected from a difficult hike.

**Next client meeting:** Show the four-level matrix and ask whether easier hikes are allowed, and whether organizer levels use the same trail difficulty scale.

### B03. Discoverability of full hikes

**Source:** Browse Hikes summary: "view the open hikes." Sign Up for Hike summary: "If the hike is already full, the sign-up is waitlisted in order of sign-up."

**Gap:** A FULL hike is no longer OPEN, so a user relying on default browsing cannot discover its waitlist.

**Resolution and impact:** A03 keeps default OPEN browsing and adds an explicit includeFull option for joinable FULL hikes. HikeSearchDto carries the option and its feature specifies zero remaining places while SignUpForHike returns a waitlist position.

**Next client meeting:** Ask whether full hikes should always appear in the default list or only under an explicit waitlist filter, and confirm wording shown to visitors.

### B04. Audit actor for automatic transitions

**Source:** Section 2.1: "The CAR-HMS shall record the user who performed each step of a hike's lifecycle." Close Hike runs when a registration deadline is reached.

**Gap:** Time-triggered closure and waitlist promotion have no interactive user; recording a fictitious human would misrepresent responsibility.

**Resolution and impact:** A06 records SYSTEM/job/timestamp for automated work and links promotions to the triggering cancellation actor. CloseHike accepts trusted SystemContext, reads server time and has an audit/idempotency contract. Time-based completion is derived rather than an attendance operation.

**Next client meeting:** Confirm that SYSTEM is an acceptable audit actor and whether any automatic transitions require an administrator's approval.

### B05. Season boundary definition

**Source:** Section 1.5: "A hike cannot be scheduled outside the open season of its trail." NCC seasons are listed as year-round, summer and winter.

**Gap:** Labels alone do not define exact dates, time zone or whether a trail-specific date interval overrides a broad season label.

**Resolution and impact:** A04 proposes explicit local-date intervals pending clarification. CreateHike contracts cover April 1 and November 30 as summer boundaries and March 31/December 1 as winter boundaries. NCC facts remain read-only; the provisional date policy is stored separately.

**Next client meeting:** Ask the club/NCC data owner for authoritative trail-specific opening dates, confirm the time zone, and replace provisional dates if better source data is available.

## 9. References

- **[R1]** SEG 3102, Fall 2026. *The Cairn Hiking Event Management System (CAR-HMS): Initial requirements document*, document ID CAR-Req-01, supplied file `initial-requirements-CAR.pdf`, sections 1-3, pp. 1-6.
- **[R2]** SEG 3102, Fall 2026. *Deliverable 1: initial domain*, supplied file `deliverable-1.pdf`, sections 1-6, pp. 1-3.

No external trail facts or implementation tutorial are claimed as consulted sources. The NCC source and required stack are taken from [R1]. Assumptions represent this team's provisional model, not additional client requirements.

## 10. Deliverable implementation and submission status

- Twelve use cases are analyzed above. Exactly nine required use-case interfaces are present; UpdateHiker is split into three commands, yielding eleven command contracts.
- All command input DTOs are in `application.dtos.queries`. Trusted execution contexts are separate from input; result views are in `application.dtos.results`.
- Seven domain subpackages each contain a README. Initial contracts are under `src/test/resources/contracts`.
- [Traceability](Deliverable1_Traceability.md) links every command to its use case, DTO and feature.
- Interfaces and initial specifications are Deliverable 1 artifacts, not business implementations or passing behavioral tests.

<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Identity subdomain

**Classification:** Generic. See the report for the classification rationale.

**Candidate concepts:** AuthenticatedActor, Role, Session, SystemActor.

## Responsibility

Authenticates registered users and authorizes commands with identity established by the server.

## Rules

Visitor browsing and initial invitation-based registration are public exceptions under A01. Hiker commands require an authenticated hiker, organizer commands require the relevant organizer, and administrative changes require ADMINISTRATOR. Scheduled commands require trusted system context. Raw actor identifiers supplied in form data cannot establish identity.

## Boundaries and collaboration

Authentication infrastructure supplies application ActorContext/SystemContext. Sign In and Sign Out remain documented use cases but have no Deliverable 1 application interface, as instructed. Credentials must be hashed by a later secure adapter and excluded from responses/logs.

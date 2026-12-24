<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Hikes subdomain

**Classification:** Core. See the report for the classification rationale.

**Candidate concepts:** Hike, HikeId, OrganizerId, HikeStatus, Schedule, LifecycleEvent.

## Responsibility

Owns title, description, NCC trail reference, organizer, start time, duration, registration deadline, capacity and lifecycle audit. Difficulty is derived from the NCC trail, not entered independently.

## Rules

New hikes start OPEN; taking the last place produces FULL; deadlines produce CLOSED; cancellation before start produces CANCELLED. COMPLETED is a derived state after start for a non-cancelled hike; actual attendance is not tracked. Creation validates trail permission/season and leader level/certification. Automated transitions use the system audit identity.

## Boundaries and collaboration

Coordinates with registrations for seat changes; consumes trusted trail snapshots and hiker qualification records; exposes events for notifications. The `reports` subdomain reads this state to compute trail usage statistics.

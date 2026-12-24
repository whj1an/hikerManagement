<!--
Author: Haojian Wang
Student Number: 300411829
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Reports subdomain

**Classification:** Supporting. See the report for the classification rationale.

**Candidate concepts:** TrailUsageReport, ReportPeriod, TrailUsageStatistics.

## Responsibility

Produces trail usage statistics for administrators: for a selected trail and period, the number of hikes held, the number of participants and the number of cancelled hikes.

## Rules

Only administrators may generate a report. The period is an inclusive local-date range whose start is not after its end. Participant counts follow A14. Generating a report never changes hikes, sign-ups or trails.

## Boundaries and collaboration

Reads hike and sign-up data owned by `hikes` and `registrations` and the trail reference owned by `trails`; it owns no hike or sign-up state. Related use case: Generate Trail Usage Report (UC12).

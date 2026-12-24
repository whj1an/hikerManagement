<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Hikers subdomain

**Classification:** Supporting. See the report for the classification rationale.

**Candidate concepts:** Hiker, HikerId, Profile, MembershipStatus, LeaderCertification, OrganizerLevel, LiabilityWaiver.

## Responsibility

Stores account/profile and existing club membership/organizer qualification records required by the hiking workflows.

## Rules

Email is unique after normalization. Registration validates an externally issued invitation code and records waiver acceptance; under-18 registration requires a named legal guardian. Self-service updates cannot alter membership or leader credentials. Administrators may update those records. A leader certificate includes number, issue date and expiry date; issue must not follow expiry.

## Boundaries and collaboration

External club processes issue invitations and manage real-world membership. This package records status and validates registration; it does not enroll members in the club. Identity handles credentials. Notifications consumes email addresses through authorized application services.

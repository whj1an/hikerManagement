<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Registrations subdomain

**Classification:** Core. See the report for the classification rationale.

**Candidate concepts:** SignUp, SignUpId, SignUpStatus, WaitlistEntry.

## Responsibility

Owns registrations, timestamps and FIFO ordering, and enforces capacity together with hikes.

## Rules

Only active members can sign up before the deadline. A02 defines difficulty eligibility. Confirmed seats never exceed capacity, including concurrent requests. A full hike accepts waitlisted sign-ups. A confirmed cancellation promotes the first still-eligible waitlisted hiker; skipped ineligible entries are cancelled under A07. Duplicate active sign-ups are rejected. Cancellation after the deadline is rejected.

## Boundaries and collaboration

Uses hikers for current membership/skill and hikes for schedule/capacity. Promotion and state transitions are atomic; email is queued after commit.

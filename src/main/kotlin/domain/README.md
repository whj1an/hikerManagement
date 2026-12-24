<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Domain structure

The packages below are the initial bounded responsibility areas of CAR-HMS. No persistence or external-service implementation is required in Deliverable 1.

| Package | Classification | Responsibility |
|---|---|---|
| `hikes` | Core | Scheduling, organizer eligibility and hike lifecycle |
| `registrations` | Core | Skill-based admission, capacity and FIFO waitlists |
| `hikers` | Supporting | Hiker profiles, membership status and organizer approval records |
| `trails` | Supporting | Read-only NCC trail information and availability policy |
| `notifications` | Generic | Reliable email delivery and reminder preparation |
| `identity` | Generic | Authentication, authorization and trusted user/system identity |
| `reports` | Supporting | Trail usage statistics for administrators (Generate Trail Usage Report) |

Hikes and registrations coordinate atomically when capacity changes. Notifications receive committed outcomes and cannot roll them back. Trail data comes from NCC; hikers owns account-related records rather than the club's external membership/invitation administration. Identity supplies trusted context to application commands. See report assumptions A01-A15 for provisional policy decisions.

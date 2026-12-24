<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Notifications subdomain

**Classification:** Generic. See the report for the classification rationale.

**Candidate concepts:** Notification, DeliveryStatus, ReminderBatch, WeatherWarning, OutboxMessage.

## Responsibility

Prepares confirmation, waitlist, promotion, cancellation and reminder emails and tracks delivery outcomes.

## Rules

Reminder eligibility is one local calendar day before the hike and only confirmed sign-ups receive it. Weather lookup failure must not block delivery. Rain or snow adds a warning. A09 prevents duplicate logical reminders; A08 queues failed email deliveries for retry. Cancellation emails include the reason.

## Boundaries and collaboration

Receives committed events from hikes/registrations and authorized profile email addresses. Weather service and email provider are external adapters. No provider secrets or hiker personal information belong in domain documentation or public browse responses.

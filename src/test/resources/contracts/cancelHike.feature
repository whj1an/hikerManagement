# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @cancelHike
Feature: Cancel a hike and its active registrations
  Application command: cancelHike
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the target hike exists and starts after server time
    And the hike has two confirmed, one waitlisted and one previously cancelled sign-up

  Scenario: Organizer cancels their hike with a reason
    Given the caller is the authenticated organizer of the target hike
    When cancelHike is invoked with reason "Trail safety concern"
    Then the hike becomes cancelled
    And the two confirmed and one waitlisted sign-ups become cancelled
    And cancelledSignUpCount is three
    And three emails containing "Trail safety concern" are queued
    And no new email is queued for the previously cancelled sign-up
    And the lifecycle event records the caller, time and reason "Trail safety concern"

  Scenario: Administrator may cancel before start after registration closes
    Given the caller is an authenticated administrator
    And the hike is closed
    When cancelHike is invoked with reason "Bridge closed"
    Then the hike becomes cancelled
    And the two confirmed and one waitlisted sign-ups become cancelled

  Scenario: Other organizer may not cancel
    Given the caller is an authenticated organizer of a different hike
    When cancelHike is invoked with reason "Trail safety concern"
    Then the command is rejected with "FORBIDDEN"

  Scenario: Reject cancellation at the start instant
    Given the caller is the authenticated organizer of the target hike
    And server time equals the hike start instant
    When cancelHike is invoked with reason "Trail safety concern"
    Then the command is rejected with "HIKE_ALREADY_STARTED"

  Scenario: Reject repeated cancellation
    Given the caller is the authenticated organizer of the target hike
    And the hike is already cancelled
    When cancelHike is invoked with reason "Trail safety concern"
    Then the command is rejected with "HIKE_ALREADY_CANCELLED"

  Scenario: Require a cancellation reason
    Given the caller is the authenticated organizer of the target hike
    When cancelHike is invoked with reason " "
    Then the command is rejected with "INVALID_INPUT"

  Scenario: Email failure does not undo cancellation
    Given the caller is the authenticated organizer of the target hike
    And the email service is unavailable
    When cancelHike is invoked with reason "Trail safety concern"
    Then the hike becomes cancelled
    And the two confirmed and one waitlisted sign-ups become cancelled
    And three reason notifications are stored for retry

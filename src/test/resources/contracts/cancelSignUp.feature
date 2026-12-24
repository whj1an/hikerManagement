# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @cancelSignUp
Feature: Cancel an owned signup and fairly promote the waitlist
  Application command: cancelSignUp
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the caller is an authenticated hiker
    And the selected sign-up belongs to the caller
    And the hike is before its registration deadline

  Scenario: Promote the first eligible waitlisted hiker
    Given the selected sign-up is confirmed on a full hike
    And eligible hiker "A" joined the waitlist before eligible hiker "B"
    When cancelSignUp is invoked for the selected sign-up
    Then the selected sign-up is cancelled
    And hiker "A" is confirmed and hiker "B" remains waitlisted
    And the hike remains full
    And a promotion email to hiker "A" is queued
    And the promotion audit records SYSTEM and the triggering caller

  Scenario: Reopen when no waitlist exists
    Given the selected sign-up is confirmed on a full hike with no waitlist
    When cancelSignUp is invoked for the selected sign-up
    Then the selected sign-up is cancelled
    And the hike becomes open with one remaining place
    And the transition records the caller and timestamp

  Scenario: Cancel a waitlisted entry without releasing a seat
    Given the selected sign-up is waitlisted on a full hike
    When cancelSignUp is invoked for the selected sign-up
    Then the selected sign-up is cancelled
    And confirmed seats and hike full status remain unchanged
    And subsequent waitlist positions reflect the remaining FIFO order

  Scenario: Skip an ineligible waitlist head
    Given the selected sign-up is confirmed on a full hike
    And the first waitlisted hiker is suspended
    And the second waitlisted hiker is active and skill-eligible
    When cancelSignUp is invoked for the selected sign-up
    Then the first waitlisted entry is cancelled with an ineligibility notice queued
    And the second waitlisted entry is confirmed with a promotion notice queued

  Scenario: Reject cancellation of another hiker signup
    Given the selected sign-up belongs to a different hiker
    When cancelSignUp is invoked for the selected sign-up
    Then the command is rejected with "FORBIDDEN"

  Scenario: Reject cancellation at the deadline
    Given server time equals the deadline
    When cancelSignUp is invoked for the selected sign-up
    Then the command is rejected with "REGISTRATION_CLOSED"

  Scenario: Reject an already cancelled signup
    Given the selected sign-up is already cancelled
    When cancelSignUp is invoked for the selected sign-up
    Then the command is rejected with "SIGN_UP_NOT_ACTIVE"

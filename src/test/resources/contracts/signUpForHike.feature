# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @signUpForHike
Feature: Allocate a confirmed seat or FIFO waitlist entry
  Application command: signUpForHike
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the caller is an authenticated active beginner hiker
    And the selected moderate hike is before its registration deadline
    And the caller has no active sign-up for that hike

  Scenario: Confirm a signup when a place is available
    Given the hike is open with two remaining places
    When signUpForHike is invoked for the selected hike
    Then one confirmed sign-up with server timestamp is created
    And waitlistPosition is absent
    And the hike remains open with one remaining place
    And a confirmation email is queued

  Scenario: The final place makes a hike full
    Given the hike is open with one remaining place
    When signUpForHike is invoked for the selected hike
    Then one confirmed sign-up is created
    And the hike becomes full with a caller and timestamp audit event

  Scenario: A full hike accepts a waitlisted signup
    Given the hike is full with two active waitlisted entries
    When signUpForHike is invoked for the selected hike
    Then a waitlisted sign-up with position three is created
    And no confirmed seat is added
    And an email containing waitlist position three is queued

  Scenario: Reject expired membership
    Given the caller membership is expired
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "INACTIVE_MEMBERSHIP"

  Scenario: Reject suspended membership
    Given the caller membership is suspended
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "INACTIVE_MEMBERSHIP"

  Scenario: Reject difficulty two levels above skill
    Given the selected hike difficulty is difficult
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "SKILL_MISMATCH"

  Scenario: Permit easier hikes under A02
    Given the caller is an active expert hiker
    And the selected hike is easy and open with a remaining place
    When signUpForHike is invoked for the selected hike
    Then one confirmed sign-up is created

  Scenario: Reject duplicate active signup
    Given the caller already has a confirmed sign-up for the selected hike
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "DUPLICATE_SIGN_UP"

  Scenario: Reject duplicate waitlisted signup
    Given the caller already has a waitlisted sign-up for the selected hike
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "DUPLICATE_SIGN_UP"

  Scenario: Reject at the deadline even before scheduled closure
    Given server time equals the deadline and the hike is still stored as open
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "REGISTRATION_CLOSED"

  Scenario: Reject a cancelled hike
    Given the selected hike is cancelled
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "HIKE_NOT_JOINABLE"

  Scenario: Reject unauthenticated signup
    Given the caller is a visitor
    When signUpForHike is invoked for the selected hike
    Then the command is rejected with "UNAUTHENTICATED"

  Scenario: Email outage preserves the signup
    Given the hike is open with two remaining places
    And the email service is unavailable
    When signUpForHike is invoked for the selected hike
    Then one confirmed sign-up is created
    And the confirmation email is stored for retry

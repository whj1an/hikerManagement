# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @closeHike
Feature: Automatically close registration at the deadline
  Application command: closeHike
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the caller is a trusted system job with job ID "close-01"
    And the target hike exists

  Scenario: Close an open hike at the exact deadline
    Given the hike is open and server time equals its deadline
    When closeHike is invoked for the target hike
    Then the hike becomes closed and changed is true
    And its confirmed and waitlisted sign-ups are retained
    And the transition audit records SYSTEM, job ID "close-01" and server time

  Scenario: Close a full hike after its deadline
    Given the hike is full and server time is after its deadline
    When closeHike is invoked for the target hike
    Then the hike becomes closed and changed is true
    And its confirmed and waitlisted sign-ups are retained

  Scenario: Reject premature closure
    Given server time is before the deadline
    When closeHike is invoked for the target hike
    Then the command is rejected with "NOT_DUE"

  Scenario: Do not duplicate closure audit
    Given the hike is already closed and the deadline has passed
    When closeHike is invoked for the target hike
    Then "CLOSED" status is returned with changed false
    And no new lifecycle event is created

  Scenario: Do not overwrite cancellation
    Given the hike is cancelled and the deadline has passed
    When closeHike is invoked for the target hike
    Then "CANCELLED" status is returned with changed false
    And no new lifecycle event is created

  Scenario: Do not close a completed hike
    Given the hike is completed and the deadline has passed
    When closeHike is invoked for the target hike
    Then "COMPLETED" status is returned with changed false
    And no new lifecycle event is created

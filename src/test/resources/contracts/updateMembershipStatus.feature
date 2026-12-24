# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @updateMembershipStatus
Feature: Record membership status with administrator authority
  Application command: updateMembershipStatus
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the target hiker exists

  Scenario: Administrator records suspension
    Given the caller is an authenticated administrator
    And the target hiker has a confirmed sign-up
    When updateMembershipStatus is invoked with "SUSPENDED" status
    Then the recorded membership becomes "SUSPENDED" and records the caller
    And existing confirmed sign-ups remain recorded under A13

  Scenario: Administrator records reactivation
    Given the caller is an authenticated administrator
    And the target membership is expired
    When updateMembershipStatus is invoked with "ACTIVE" status
    Then the recorded membership becomes "ACTIVE" and records the caller

  Scenario: Hiker cannot alter their own membership
    Given the caller is the authenticated target hiker without administrator role
    When updateMembershipStatus is invoked with "ACTIVE" status
    Then the command is rejected with "FORBIDDEN"

  Scenario: Reject unknown target
    Given the caller is an authenticated administrator
    And the requested target hiker does not exist
    When updateMembershipStatus is invoked with "ACTIVE" status
    Then the command is rejected with "NOT_FOUND"

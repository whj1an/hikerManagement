# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @updateHiker
Feature: Update permitted hiker profile fields
  Application command: updateHiker
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the target hiker exists with stored profile, leader certification and waiver history

  Scenario: Hiker updates their own profile
    Given the caller is the authenticated target hiker
    When updateHiker is invoked with complete valid editable profile information
    Then the editable profile is updated
    And membership, leader certification and waiver history are unchanged
    And the authenticated caller is recorded for the update

  Scenario: Administrator maintains a hiker profile
    Given the caller is an authenticated administrator
    When updateHiker is invoked with complete valid editable profile information
    Then the editable profile is updated

  Scenario: Reject another hiker profile update
    Given the caller is an authenticated different hiker
    When updateHiker is invoked with complete valid editable profile information
    Then the command is rejected with "FORBIDDEN"

  Scenario: Reject duplicate normalized email
    Given the caller is the authenticated target hiker
    And the new email " TAKEN@example.test " normalizes to the email of another account
    When updateHiker is invoked with the new email
    Then the command is rejected with "EMAIL_ALREADY_USED"

  Scenario: Reject an invalid emergency contact
    Given the caller is the authenticated target hiker
    When updateHiker is invoked with a blank emergency contact phone
    Then the command is rejected with "INVALID_INPUT"

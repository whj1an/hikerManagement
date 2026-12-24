# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @registerHiker
Feature: Register an existing club member as a hiker
  Application command: registerHiker
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the caller is a visitor
    And server local date is "2026-10-11"
    And valid unused invitation "INV-01" was issued outside CAR-HMS

  Scenario: Register an adult with complete valid information
    Given a complete profile with unique email and birth date "2000-01-01"
    And a valid password and accepted waiver
    When registerHiker is invoked with invitation "INV-01"
    Then one hiker with active membership and a unique identifier is created
    And the waiver acceptance is recorded with server time
    And invitation "INV-01" is consumed by the new hiker
    And the stored credential is hashed rather than plaintext
    And no authenticated session is automatically created

  Scenario: Record a legal guardian for an under-18 member
    Given a complete profile with unique email and birth date "2010-01-01"
    And a valid password and waiver accepted by guardian "Alex Parent"
    When registerHiker is invoked with invitation "INV-01"
    Then an active hiker and guardian name "Alex Parent" are recorded

  Scenario: Reject missing guardian
    Given a complete profile with unique email and birth date "2010-01-01"
    And a valid password and accepted waiver without a guardian
    When registerHiker is invoked with invitation "INV-01"
    Then the command is rejected with "GUARDIAN_REQUIRED"
    And invitation "INV-01" remains unused

  Scenario: Reject missing waiver
    Given a complete profile with unique email and birth date "2000-01-01"
    And a valid password and waiver accepted false
    When registerHiker is invoked with invitation "INV-01"
    Then the command is rejected with "WAIVER_REQUIRED"
    And invitation "INV-01" remains unused

  Scenario: Reject an unknown invitation
    Given a complete profile with unique email and birth date "2000-01-01"
    And a valid password and accepted waiver
    When registerHiker is invoked with invitation "INV-BAD"
    Then the command is rejected with "INVALID_INVITATION"

  Scenario: Reject an already used invitation
    Given invitation "INV-USED" was already used by another hiker
    And a complete profile with unique email and birth date "2000-01-01"
    And a valid password and accepted waiver
    When registerHiker is invoked with invitation "INV-USED"
    Then the command is rejected with "INVALID_INVITATION"

  Scenario: Normalize email before uniqueness validation
    Given "hiker@example.test" is already registered
    And a complete profile with email " HIKER@example.test " and birth date "2000-01-01"
    And a valid password and accepted waiver
    When registerHiker is invoked with invitation "INV-01"
    Then the command is rejected with "EMAIL_ALREADY_USED"
    And invitation "INV-01" remains unused

  Scenario: Reject invalid profile input
    Given a complete profile with unique email and birth date "2026-10-12"
    And a valid password and accepted waiver
    When registerHiker is invoked with invitation "INV-01"
    Then the command is rejected with "INVALID_INPUT"
    And invitation "INV-01" remains unused

  Scenario: An eighteenth birthday requires adult acceptance only
    Given a complete profile with unique email and birth date "2008-10-11"
    And a valid password and accepted waiver without a guardian
    When registerHiker is invoked with invitation "INV-01"
    Then an active hiker is created

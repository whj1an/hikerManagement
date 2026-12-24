# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @recordLeaderCertification
Feature: Approve organizer credentials with administrator authority
  Application command: recordLeaderCertification
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the target hiker exists
    And server local date is "2026-10-11"

  Scenario: Approve a valid leader credential
    Given the caller is an authenticated administrator
    When recordLeaderCertification is invoked with certificate "CERT-01", issue "2026-01-01", expiry "2027-01-01" and organizer level "MODERATE"
    Then certificate number, dates and organizer level are recorded
    And the target is approved as an organizer

  Scenario: Reject self-approval
    Given the caller is the authenticated target hiker without administrator role
    When recordLeaderCertification is invoked with certificate "CERT-01", issue "2026-01-01", expiry "2027-01-01" and organizer level "MODERATE"
    Then the command is rejected with "FORBIDDEN"

  Scenario: Reject reversed certificate dates
    Given the caller is an authenticated administrator
    When recordLeaderCertification is invoked with certificate "CERT-01", issue "2026-12-01", expiry "2026-06-01" and organizer level "MODERATE"
    Then the command is rejected with "INVALID_CERTIFICATION"

  Scenario: Reject an expired certificate
    Given the caller is an authenticated administrator
    When recordLeaderCertification is invoked with certificate "CERT-01", issue "2026-01-01", expiry "2026-10-10" and organizer level "MODERATE"
    Then the command is rejected with "INVALID_CERTIFICATION"

  Scenario: Reject a not-yet-effective approval
    Given the caller is an authenticated administrator
    When recordLeaderCertification is invoked with certificate "CERT-01", issue "2026-10-12", expiry "2027-10-12" and organizer level "MODERATE"
    Then the command is rejected with "INVALID_CERTIFICATION"

  Scenario: Reject an empty certificate number
    Given the caller is an authenticated administrator
    When recordLeaderCertification is invoked with certificate " ", issue "2026-01-01", expiry "2027-01-01" and organizer level "MODERATE"
    Then the command is rejected with "INVALID_CERTIFICATION"

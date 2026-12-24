# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @createHike
Feature: Create an eligible NCC trail hike
  Application command: createHike
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given server time is "2026-10-11T09:00:00-04:00"
    And the caller is an authenticated approved organizer
    And a fresh NCC snapshot contains a hiking-permitted regional moderate year-round trail
    And the caller has moderate organizer level and certification valid from "2026-01-01" through "2026-12-31"
    And the proposed hike has complete information, positive duration and capacity, start "2026-10-25T09:00:00-04:00" and deadline "2026-10-24T09:00:00-04:00"

  Scenario: Create an open hike
    When createHike is invoked with the proposed hike
    Then a unique hike identifier and open status are returned
    And the stored difficulty is the NCC trail difficulty
    And the stored organizer is the authenticated caller
    And the open lifecycle event records the caller and server timestamp

  Scenario: Accept certificate expiry on the hike date
    Given the certificate expires on "2026-10-25"
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Reject certificate expiry before the hike date
    Given the certificate expires on "2026-10-24"
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_CERTIFICATION"

  Scenario: Reject insufficient organizer level
    Given the caller has easy organizer level
    When createHike is invoked with the proposed hike
    Then the command is rejected with "ORGANIZER_LEVEL_TOO_LOW"

  Scenario: Reject a non-organizer
    Given the caller is an authenticated hiker without organizer approval
    When createHike is invoked with the proposed hike
    Then the command is rejected with "FORBIDDEN"

  Scenario: Reject a disallowed trail
    Given the selected NCC trail prohibits hiking
    When createHike is invoked with the proposed hike
    Then the command is rejected with "TRAIL_NOT_ALLOWED"

  Scenario: Reject unusable NCC data
    Given the NCC service is unavailable and the stored snapshot is 8 days old
    When createHike is invoked with the proposed hike
    Then the command is rejected with "TRAIL_DATA_UNAVAILABLE"

  Scenario: Use a fresh cached trail during an outage
    Given the NCC service is unavailable and the stored snapshot is 2 days old
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Accept the exact fourteen-day boundary
    Given server time is "2026-10-10T09:00:00-04:00"
    And the proposed deadline is exactly fourteen times twenty-four hours before start
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Reject a deadline too early
    Given server time is "2026-10-10T09:00:00-04:00"
    And the proposed deadline is fourteen days and one second before start
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_INPUT"

  Scenario: Reject a deadline at the hike start
    Given the proposed deadline equals the proposed start
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_INPUT"

  Scenario: Reject a deadline at the current time
    Given the proposed deadline equals server time
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_INPUT"

  Scenario: Reject zero capacity
    Given the proposed capacity is zero
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_INPUT"

  Scenario: Reject non-positive duration
    Given the proposed duration is zero
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_INPUT"

  Scenario: Reject out-of-season scheduling
    Given the selected trail is summer-only
    And the proposed start local date is "2026-12-01" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then the command is rejected with "TRAIL_OUT_OF_SEASON"

  Scenario: Summer season boundary on 2027-04-01
    Given the selected trail is summer-only
    And the proposed start local date is "2027-04-01" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Summer season boundary on 2026-11-30
    Given the selected trail is summer-only
    And the proposed start local date is "2026-11-30" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Winter season boundary on 2027-03-31
    Given the selected trail is winter-only
    And the proposed start local date is "2027-03-31" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Winter season boundary on 2026-12-01
    Given the selected trail is winter-only
    And the proposed start local date is "2026-12-01" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then an open hike is created

  Scenario: Summer season boundary on 2027-03-31
    Given the selected trail is summer-only
    And the proposed start local date is "2027-03-31" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then the command is rejected with "TRAIL_OUT_OF_SEASON"

  Scenario: Winter season boundary on 2027-04-01
    Given the selected trail is winter-only
    And the proposed start local date is "2027-04-01" with a valid future deadline and valid organizer certification
    When createHike is invoked with the proposed hike
    Then the command is rejected with "TRAIL_OUT_OF_SEASON"

  # D3 bonus (hiking map): the organizer chooses the meeting point on the map.
  Scenario: Record the meeting point chosen on the map
    Given the organizer chooses a meeting point 500 metres east of the trail starting point
    When createHike is invoked with the proposed hike
    Then an open hike is created
    And the stored meeting point is the chosen point

  Scenario: Meet at the trail starting point when no meeting point is chosen
    When createHike is invoked with the proposed hike
    Then an open hike is created
    And the stored meeting point is the trail starting point

  Scenario: Reject a meeting point far from the trail
    Given the organizer chooses a meeting point 3000 metres east of the trail starting point
    When createHike is invoked with the proposed hike
    Then the command is rejected with "MEETING_POINT_TOO_FAR"

  Scenario: Reject an invalid meeting point
    Given the organizer chooses a meeting point at latitude 95 and longitude -75.7
    When createHike is invoked with the proposed hike
    Then the command is rejected with "INVALID_INPUT"

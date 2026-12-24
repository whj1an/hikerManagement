# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @sendHikeReminder
Feature: Prepare reminders with optional weather warning
  Application command: sendHikeReminder
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the caller is a trusted reminder job
    And server local date is "2026-10-11"
    And the target non-cancelled hike starts on local date "2026-10-12"
    And the hike has two confirmed, one waitlisted and one cancelled sign-up

  Scenario: Warn about rain and remind only confirmed hikers
    Given the forecast at the trail starting point for the hike date predicts "RAIN"
    When sendHikeReminder is invoked for the target hike
    Then two logical reminder emails are queued for confirmed hikers only
    And each contains date, start time, trail and starting point
    And each includes a "RAIN" warning for the hike date
    And weatherWarningIncluded is true

  Scenario: Warn about snow
    Given the forecast at the trail starting point for the hike date predicts "SNOW"
    When sendHikeReminder is invoked for the target hike
    Then two logical reminder emails are queued for confirmed hikers only
    And each includes a "SNOW" warning for the hike date
    And weatherWarningIncluded is true

  Scenario: Do not warn on a clear forecast
    Given the forecast predicts neither rain nor snow
    When sendHikeReminder is invoked for the target hike
    Then two logical reminder emails are queued for confirmed hikers only
    And no reminder includes a weather warning
    And weatherWarningIncluded is false

  Scenario: Weather outage does not block reminders
    Given the weather service is unavailable
    When sendHikeReminder is invoked for the target hike
    Then two logical reminder emails are queued for confirmed hikers only
    And no reminder includes a weather warning
    And weatherWarningIncluded is false

  Scenario: Repeated job does not duplicate logical messages
    Given reminders for both confirmed hikers are already queued
    When sendHikeReminder is invoked for the target hike
    Then queuedCount is zero
    And the two existing logical reminders are unchanged

  Scenario: Reject a wrong-day request
    Given the target hike starts on local date "2026-10-13" instead
    When sendHikeReminder is invoked for the target hike
    Then the command is rejected with "NOT_DUE"

  Scenario: Do not remind a cancelled hike
    Given the target hike is cancelled
    When sendHikeReminder is invoked for the target hike
    Then the command is rejected with "HIKE_NOT_JOINABLE"

  Scenario: Queue during an email outage
    Given the email service is unavailable
    When sendHikeReminder is invoked for the target hike
    Then two reminder messages are stored for retry

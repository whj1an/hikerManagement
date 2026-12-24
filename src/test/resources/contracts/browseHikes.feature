# Author: Lige Xiao
# Student Number: 300339746
# Course: SEG 3102 - Fall 2026
# Group: 03
# SEG3102 Project. Haojian Wang, 300411829 (D2: contracts made executable)

@initial_contract @browseHikes
Feature: Browse public hikes and skill matches
  Application command: browseHikes
  Source use case and assumptions are mapped in docs/Deliverable1_Traceability.md.

  Background:
    Given the local hike projection contains open, full, closed, cancelled and completed hikes

  Scenario: Default browsing is public and date ordered
    Given the caller is a visitor
    When browseHikes is invoked with no filters
    Then only open hikes before their deadlines are returned
    And results are ordered by start instant ascending and hike ID for ties
    And each result includes hike information, organizer name and remaining places
    And no hiker profile, contact detail or waitlist identity is returned

  Scenario: Discover full hikes for waitlisting
    Given the caller is a visitor
    When browseHikes is invoked with includeFull true
    Then open and full hikes before their deadlines are returned
    And each full hike has zero remaining places
    And closed, cancelled and completed hikes are excluded

  Scenario: Combine trail, date and difficulty filters
    Given the caller is a visitor
    And an open hike on "Pine Trail" starts on local date "2026-10-20" and has difficulty "MODERATE"
    When browseHikes is invoked with trailName "Pine", date "2026-10-20" and difficulty "MODERATE"
    Then only open hikes matching all three filters are returned

  Scenario: Identify personalized skill matches
    Given the caller is an authenticated beginner hiker
    And open easy, moderate and difficult hikes exist
    When browseHikes is invoked with matchingSkillOnly true
    Then easy and moderate hikes are returned with matchesSkill true
    And difficult hikes are excluded

  Scenario: Require identity for a skill-only search
    Given the caller is a visitor
    When browseHikes is invoked with matchingSkillOnly true
    Then the command is rejected with "UNAUTHENTICATED"

  Scenario: Return an empty list
    Given the caller is a visitor
    When browseHikes is invoked with trailName "No matching trail"
    Then the returned hike list is empty

  Scenario: Continue browsing during NCC outage
    Given the caller is a visitor
    And the NCC service is unavailable
    When browseHikes is invoked with no filters
    Then stored open hike information remains available

  Scenario: Exclude due hikes before the scheduled job runs
    Given the caller is a visitor
    And a hike is stored as open but server time equals its deadline
    When browseHikes is invoked with no filters
    Then that hike is excluded

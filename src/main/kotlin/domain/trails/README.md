<!--
Author: Lige Xiao
Student Number: 300339746
Course: SEG 3102 - Fall 2026
Group: 03
-->

# Trails subdomain

**Classification:** Supporting. See the report for the classification rationale.

**Candidate concepts:** Trail, NccTrailId, TrailDifficulty, OpenSeason, StartingPoint, TrailSnapshot.

## Responsibility

Maintains a read-only local projection of NCC trail data: name, type, surface, difficulty, season, sector, area, parking, geometry, starting point and hiking permission.

## Rules

CAR-HMS cannot edit NCC trail facts. Creation requires a known trail in the National Capital Region with hiking permitted. A04 defines provisional season boundaries. A08 defines cache freshness; an outage does not stop browsing existing hikes, but an unknown or stale trail cannot be used for creation.

## Boundaries and collaboration

An infrastructure adapter imports NCC data later. Hikes consumes verified snapshots; notifications uses the starting point for forecast lookup. Skill-to-difficulty mapping is a club policy, not an alteration of NCC data.

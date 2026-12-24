/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.registrations

import domain.hikes.HikeId

interface HikeRosterRepository {
    fun findByHikeId(hikeId: HikeId): HikeRoster?
    fun findBySignUpId(signUpId: SignUpId): HikeRoster?
    fun save(roster: HikeRoster, expectedVersion: Long = roster.version)
}

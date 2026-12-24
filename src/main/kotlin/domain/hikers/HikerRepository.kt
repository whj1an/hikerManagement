/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikers

/** Saves enforce normalized email uniqueness and optimistic version checks. */
interface HikerRepository {
    fun findById(id: HikerId): Hiker?
    fun findByEmail(email: EmailAddress): Hiker?
    fun save(hiker: Hiker, expectedVersion: Long = hiker.version)
}
interface InvitationRepository {
    fun findByCode(code: String): Invitation?
    fun save(invitation: Invitation, expectedVersion: Long = invitation.version)
}

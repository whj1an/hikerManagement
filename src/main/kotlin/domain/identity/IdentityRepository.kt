/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.identity

import domain.hikers.EmailAddress
import domain.hikers.HikerId

interface UserAccountRepository {
    fun findById(id: AccountId): UserAccount?
    fun findByEmail(email: EmailAddress): UserAccount?
    fun findByHikerId(hikerId: HikerId): UserAccount?
    /** Enforces normalized email uniqueness in addition to version checks. */
    fun save(account: UserAccount, expectedVersion: Long = account.version)
}
interface SessionRepository {
    fun findById(id: SessionId): Session?
    fun save(session: Session, expectedVersion: Long = session.version)
}

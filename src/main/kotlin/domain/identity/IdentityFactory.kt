/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.identity

import domain.hikers.EmailAddress
import domain.hikers.HikerId
import java.time.Instant

interface UserAccountFactory {
    /** Receives a credential already hashed by the credential adapter. */
    fun create(email: EmailAddress, hikerId: HikerId, credential: PasswordCredential): UserAccount
}
fun interface SessionFactory { fun create(accountId: AccountId, issuedAt: Instant, expiresAt: Instant): Session }

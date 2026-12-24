/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.identity

import domain.common.ConcurrentUpdateException
import domain.common.DomainOperations
import domain.hikers.EmailAddress
import java.time.Duration
import java.time.Instant

class InvalidCredentialsException : IllegalArgumentException("Invalid credentials")

class IdentityFacade(private val accounts: UserAccountRepository, private val sessions: SessionRepository,
    private val factory: SessionFactory, private val verifier: PasswordVerifier, private val operations: DomainOperations) {
    fun authenticate(email: EmailAddress, password: String, now: Instant, lifetime: Duration): Session = operations.execute { track ->
        require(!lifetime.isNegative && !lifetime.isZero)
        val account = accounts.findByEmail(email) ?: throw InvalidCredentialsException()
        if (!account.verify(password, verifier)) throw InvalidCredentialsException()
        val session = factory.create(account.id, now, now.plus(lifetime))
        sessions.save(session); track(session)
        session
    }
    fun resolve(sessionId: SessionId, now: Instant): AuthenticatedActor? {
        val session = sessions.findById(sessionId)?.takeIf { it.isActiveAt(now) } ?: return null
        val account = accounts.findById(session.accountId)?.takeIf { it.enabled } ?: return null
        return AuthenticatedActor(account.id, account.hikerId, account.roles)
    }
    fun signOut(sessionId: SessionId, now: Instant) {
        try {
            operations.execute { track ->
                val session = sessions.findById(sessionId) ?: return@execute
                if (session.revokedAt != null) return@execute
                session.revoke(now)
                sessions.save(session); track(session)
            }
        } catch (conflict: ConcurrentUpdateException) {
            val latest = sessions.findById(sessionId) ?: return
            if (latest.revokedAt == null) throw conflict
        }
    }
}

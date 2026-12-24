/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.identity

import domain.common.AggregateRoot
import domain.common.DomainEvent
import domain.hikers.EmailAddress
import domain.hikers.HikerId
import java.time.Instant

enum class Role { HIKER, ADMINISTRATOR }
enum class ActorKind { USER, SYSTEM }

data class ActorRef(val kind: ActorKind, val accountId: AccountId? = null, val jobId: String? = null) {
    init {
        require(when (kind) {
            ActorKind.USER -> accountId != null && jobId == null
            ActorKind.SYSTEM -> accountId == null && !jobId.isNullOrBlank()
        })
    }
}

data class AuthenticatedActor(val accountId: AccountId, val hikerId: HikerId?, val roles: Set<Role>) {
    init { require(Role.HIKER !in roles || hikerId != null) }
    fun toActorRef() = ActorRef(ActorKind.USER, accountId = accountId)
    fun requireAdministrator() { require(Role.ADMINISTRATOR in roles) { "Administrator required" } }
    fun requireHiker(): HikerId = requireNotNull(hikerId).also { require(Role.HIKER in roles) }
}

data class SystemActor(val jobId: String, val jobName: String) {
    init { require(jobId.isNotBlank() && jobName.isNotBlank()) }
    fun toActorRef() = ActorRef(ActorKind.SYSTEM, jobId = jobId)
}

class PasswordCredential(val hash: String, val algorithm: String, val changedAt: Instant) {
    init { require(hash.isNotBlank() && algorithm.isNotBlank()) }
    override fun toString() = "PasswordCredential(algorithm=$algorithm)"
}

fun interface PasswordVerifier { fun matches(password: String, credential: PasswordCredential): Boolean }

data class AccountEmailChanged(val accountId: AccountId, val email: EmailAddress,
    override val occurredAt: Instant) : DomainEvent

class UserAccount(
    val id: AccountId,
    loginEmail: EmailAddress,
    val hikerId: HikerId?,
    roles: Set<Role>,
    val credential: PasswordCredential,
    val enabled: Boolean = true,
    override val version: Long = 0
) : AggregateRoot() {
    val roles: Set<Role> = roles.toSet()
    var loginEmail = loginEmail
        private set
    init { require(Role.HIKER !in roles || hikerId != null) }
    fun verify(password: String, verifier: PasswordVerifier) = enabled && verifier.matches(password, credential)
    fun changeLoginEmail(email: EmailAddress, now: Instant) {
        if (loginEmail == email) return
        loginEmail = email
        record(AccountEmailChanged(id, email, now))
    }
}

data class SessionRevoked(val sessionId: SessionId, override val occurredAt: Instant) : DomainEvent

class Session(val id: SessionId, val accountId: AccountId, val issuedAt: Instant,
    val expiresAt: Instant, revokedAt: Instant? = null, override val version: Long = 0) : AggregateRoot() {
    var revokedAt = revokedAt
        private set
    init { require(expiresAt > issuedAt); require(revokedAt == null || revokedAt >= issuedAt) }
    fun isActiveAt(now: Instant) = revokedAt == null && now >= issuedAt && now < expiresAt
    fun revoke(now: Instant) {
        require(now >= issuedAt)
        if (revokedAt != null) return
        revokedAt = now
        record(SessionRevoked(id, now))
    }
}

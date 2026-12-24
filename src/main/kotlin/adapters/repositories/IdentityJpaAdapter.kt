// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters.repositories

import adapters.repositories.converters.IdentityJpaConverter
import domain.common.ConcurrentUpdateException
import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.identity.AccountId
import domain.identity.Session
import domain.identity.SessionId
import domain.identity.SessionRepository
import domain.identity.UserAccount
import domain.identity.UserAccountRepository
import infrastructure.jpa.dao.SessionJpaRepository
import infrastructure.jpa.dao.UserAccountJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

/** UserAccountRepository on PostgreSQL. Same pattern as HikerJpaAdapter. */
@Component
class UserAccountJpaAdapter(private val rows: UserAccountJpaRepository) : UserAccountRepository {
    @Transactional(readOnly = true)
    override fun findById(id: AccountId): UserAccount? =
        rows.findById(id.value).orElse(null)?.let { IdentityJpaConverter.toDomain(it) }

    @Transactional(readOnly = true)
    override fun findByEmail(email: EmailAddress): UserAccount? =
        rows.findByLoginEmail(email.value)?.let { IdentityJpaConverter.toDomain(it) }

    @Transactional(readOnly = true)
    override fun findByHikerId(hikerId: HikerId): UserAccount? =
        rows.findByHikerId(hikerId.value)?.let { IdentityJpaConverter.toDomain(it) }

    @Transactional
    override fun save(account: UserAccount, expectedVersion: Long) {
        // One account per email. The unique constraint uq_user_accounts_email backs this up.
        val sameEmail = rows.findByLoginEmail(account.loginEmail.value)
        require(sameEmail == null || sameEmail.id == account.id.value) { "Email already used" }

        val row = rows.findById(account.id.value).orElse(null)
        if (row == null) {
            if (expectedVersion != 0L) throw ConcurrentUpdateException()
            rows.save(IdentityJpaConverter.toNewEntity(account))
        } else {
            if (row.version != expectedVersion) throw ConcurrentUpdateException()
            IdentityJpaConverter.copyInto(account, row)
        }
    }
}

/** SessionRepository on PostgreSQL. A session can only be created, then revoked. */
@Component
class SessionJpaAdapter(private val rows: SessionJpaRepository) : SessionRepository {
    @Transactional(readOnly = true)
    override fun findById(id: SessionId): Session? =
        rows.findById(id.value).orElse(null)?.let { IdentityJpaConverter.toDomain(it) }

    @Transactional
    override fun save(session: Session, expectedVersion: Long) {
        val row = rows.findById(session.id.value).orElse(null)
        if (row == null) {
            if (expectedVersion != 0L) throw ConcurrentUpdateException()
            rows.save(IdentityJpaConverter.toNewEntity(session))
        } else {
            if (row.version != expectedVersion) throw ConcurrentUpdateException()
            row.revokedAt = session.revokedAt
        }
    }
}

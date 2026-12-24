// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters.repositories.converters

import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.identity.AccountId
import domain.identity.PasswordCredential
import domain.identity.Role
import domain.identity.Session
import domain.identity.SessionId
import domain.identity.UserAccount
import infrastructure.jpa.entities.identity.SessionJpaEntity
import infrastructure.jpa.entities.identity.UserAccountJpaEntity

// Copies user accounts and sessions between the domain and the table rows.
object IdentityJpaConverter {
    fun toDomain(row: UserAccountJpaEntity): UserAccount {
        // Roles are stored as text, e.g. "HIKER" or "ADMINISTRATOR".
        val roles = row.roles.split(",").filter { it.isNotBlank() }.map { Role.valueOf(it.trim()) }.toSet()
        val credential = PasswordCredential(row.passwordHash, row.passwordAlgorithm, row.passwordChangedAt)
        return UserAccount(
            AccountId(row.id),
            EmailAddress.normalized(row.loginEmail),
            row.hikerId?.let { HikerId(it) },
            roles,
            credential,
            row.enabled,
            row.version ?: 0,
        )
    }

    fun toNewEntity(account: UserAccount): UserAccountJpaEntity {
        val row = UserAccountJpaEntity(
            account.id.value, "", null, "", "", "", account.credential.changedAt, true,
        )
        copyInto(account, row)
        return row
    }

    fun copyInto(account: UserAccount, row: UserAccountJpaEntity) {
        row.loginEmail = account.loginEmail.value
        row.hikerId = account.hikerId?.value
        row.roles = account.roles.joinToString(",") { it.name }
        row.passwordHash = account.credential.hash
        row.passwordAlgorithm = account.credential.algorithm
        row.passwordChangedAt = account.credential.changedAt
        row.enabled = account.enabled
    }

    fun toDomain(row: SessionJpaEntity): Session =
        Session(SessionId(row.id), AccountId(row.accountId), row.issuedAt, row.expiresAt, row.revokedAt, row.version ?: 0)

    fun toNewEntity(session: Session): SessionJpaEntity =
        SessionJpaEntity(session.id.value, session.accountId.value, session.issuedAt, session.expiresAt, session.revokedAt)
}

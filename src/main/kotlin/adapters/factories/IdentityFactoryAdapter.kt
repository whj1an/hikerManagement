// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters.factories

import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.identity.AccountId
import domain.identity.PasswordCredential
import domain.identity.Role
import domain.identity.Session
import domain.identity.SessionFactory
import domain.identity.SessionId
import domain.identity.UserAccount
import domain.identity.UserAccountFactory
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

/** New accounts get a random ID. Register Hiker only creates hiker accounts. */
@Component
class UserAccountFactoryAdapter : UserAccountFactory {
    override fun create(email: EmailAddress, hikerId: HikerId, credential: PasswordCredential): UserAccount =
        UserAccount(AccountId(UUID.randomUUID()), email, hikerId, setOf(Role.HIKER), credential)
}

/** The session ID is also the token the browser sends, so it must be random (UUID v4 uses SecureRandom). */
@Component
class SessionFactoryAdapter : SessionFactory {
    override fun create(accountId: AccountId, issuedAt: Instant, expiresAt: Instant): Session =
        Session(SessionId(UUID.randomUUID()), accountId, issuedAt, expiresAt)
}

// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.factories

import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.identity.*
import java.time.Instant
import java.util.UUID

class UserAccountFactoryStub : UserAccountFactory {
    /** Builds a new hiker account with a random ID. */
    override fun create(email: EmailAddress, hikerId: HikerId, credential: PasswordCredential): UserAccount =
        UserAccount(AccountId(UUID.randomUUID()), email, hikerId, setOf(Role.HIKER), credential)
}

class SessionFactoryStub : SessionFactory {
    /** Builds a new session with a random ID. */
    override fun create(accountId: AccountId, issuedAt: Instant, expiresAt: Instant): Session =
        Session(SessionId(UUID.randomUUID()), accountId, issuedAt, expiresAt)
}

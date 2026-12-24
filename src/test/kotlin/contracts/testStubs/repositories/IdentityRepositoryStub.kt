// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.repositories

import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.identity.*

class UserAccountRepositoryStub : UserAccountRepository {
    private val accounts = linkedMapOf<AccountId, UserAccount>()

    /** Finds an account by ID. */
    override fun findById(id: AccountId): UserAccount? = accounts[id]
    /** Finds an account by login email. */
    override fun findByEmail(email: EmailAddress): UserAccount? = accounts.values.firstOrNull { it.loginEmail == email }
    /** Finds the account of a hiker. */
    override fun findByHikerId(hikerId: HikerId): UserAccount? = accounts.values.firstOrNull { it.hikerId == hikerId }
    /** Stores the account, rejecting a login email another account already uses. */
    override fun save(account: UserAccount, expectedVersion: Long) {
        require(accounts.values.none { it.id != account.id && it.loginEmail == account.loginEmail }) { "Email already used" }
        accounts[account.id] = account
    }

    /** All stored accounts. */
    fun all(): List<UserAccount> = accounts.values.toList()
}

class SessionRepositoryStub : SessionRepository {
    private val sessions = linkedMapOf<SessionId, Session>()

    /** Finds a session by ID. */
    override fun findById(id: SessionId): Session? = sessions[id]
    /** Stores or replaces the session. */
    override fun save(session: Session, expectedVersion: Long) { sessions[session.id] = session }

    /** All stored sessions. */
    fun all(): List<Session> = sessions.values.toList()
}

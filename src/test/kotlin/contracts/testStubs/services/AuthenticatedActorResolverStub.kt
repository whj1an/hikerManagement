// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import contracts.testStubs.repositories.UserAccountRepositoryStub
import domain.hikers.HikerId
import domain.identity.AccountId
import domain.identity.AuthenticatedActor
import java.util.UUID

/**
 * Resolves the context the way the server would: userId is the HikerId of a hiker,
 * or the AccountId of an administrator (contracts/README.md). Anything else is unknown.
 */
class AuthenticatedActorResolverStub(private val accounts: UserAccountRepositoryStub) : AuthenticatedActorResolver {
    /** The verified identity behind the context, or null for a visitor or an unknown ID. */
    override fun resolve(context: ActorContext): AuthenticatedActor? {
        val id = runCatching { UUID.fromString(context.userId) }.getOrNull() ?: return null
        val account = accounts.findByHikerId(HikerId(id)) ?: accounts.findById(AccountId(id)) ?: return null
        return AuthenticatedActor(account.id, account.hikerId, account.roles)
    }
}

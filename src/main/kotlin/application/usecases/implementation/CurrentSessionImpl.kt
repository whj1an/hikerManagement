package application.usecases.implementation

import application.common.Role
import application.dtos.results.SignedInUser
import application.usecases.CurrentSession
import domain.hikers.HikersFacade
import domain.identity.AuthenticatedActor
import domain.identity.IdentityFacade
import domain.identity.SessionId
import java.time.Clock

class CurrentSessionImpl(
    private val identity: IdentityFacade,
    private val hikers: HikersFacade,
    private val clock: Clock
) : CurrentSession {
    override fun find(sessionToken: String): SignedInUser? = resolve(sessionToken)?.user

    fun resolve(sessionToken: String): ResolvedSession? {
        val id = input { SessionId(parseId(sessionToken)) } ?: return null
        val now = clock.instant()
        val actor = identity.resolve(id, now) ?: return null
        val hiker = actor.hikerId?.let(hikers::find)
        val roles = buildSet {
            actor.roles.forEach { add(Role.valueOf(it.name)) }
            if (Role.HIKER in this && hiker?.certification?.isValidOn(now.atZone(clubZone).toLocalDate()) == true) {
                add(Role.ORGANIZER)
            }
        }
        val userId = (actor.hikerId?.value ?: actor.accountId.value).toString()
        val name = hiker?.profile?.name ?: if (Role.ADMINISTRATOR in roles) "Administrator" else "Hiker"
        return ResolvedSession(actor, SignedInUser(sessionToken, userId, name, roles))
    }
}

class ResolvedSession(val actor: AuthenticatedActor, val user: SignedInUser)

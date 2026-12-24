package adapters.security

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.usecases.implementation.ResolvedSession
import domain.identity.AuthenticatedActor
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal
import org.springframework.stereotype.Component

class AuthenticatedActorPrincipal(session: ResolvedSession) : OAuth2AuthenticatedPrincipal {
    internal val actor = session.actor
    val actorContext = ActorContext(session.user.userId, session.user.roles)

    override fun getName() = actor.accountId.value.toString()

    override fun getAttributes(): Map<String, Any> = mapOf("sub" to name)

    override fun getAuthorities() = actorContext.roles.map { SimpleGrantedAuthority("ROLE_${it.name}") }
}

@Component
class SpringAuthenticatedActorResolver : AuthenticatedActorResolver {
    override fun resolve(context: ActorContext): AuthenticatedActor? {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication?.principal as? AuthenticatedActorPrincipal ?: return null
        return principal.actor.takeIf { authentication.isAuthenticated && principal.actorContext == context }
    }
}

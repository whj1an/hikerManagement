package application.common

import domain.identity.AuthenticatedActor

fun interface AuthenticatedActorResolver {
    /** Resolves a trusted adapter context to a verified domain identity, or null if unavailable. */
    fun resolve(context: ActorContext): AuthenticatedActor?
}

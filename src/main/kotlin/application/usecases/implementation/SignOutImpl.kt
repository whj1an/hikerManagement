package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.usecases.SignOut
import domain.common.ConcurrentUpdateException
import domain.identity.IdentityFacade
import domain.identity.SessionId
import java.time.Clock

class SignOutImpl(
    private val identity: IdentityFacade,
    private val clock: Clock
) : SignOut {
    override fun signOut(authenticatedToken: String): CommandResult<Unit> {
        val sessionId = input { SessionId(parseId(authenticatedToken)) }
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Invalid session")
        val now = clock.instant()
        if (identity.resolve(sessionId, now) == null) {
            return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "You are not signed in")
        }
        return try {
            identity.signOut(sessionId, now)
            CommandResult.Success(Unit)
        } catch (_: ConcurrentUpdateException) {
            CommandResult.Rejected(RejectionCode.CONFLICT, "Session changed during sign-out")
        }
    }
}

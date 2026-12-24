// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part, change C14)

package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.SignInDto
import application.dtos.results.SignedInUser
import application.usecases.CurrentSession
import application.usecases.SignIn
import domain.hikers.EmailAddress
import domain.identity.IdentityFacade
import domain.identity.InvalidCredentialsException
import java.time.Clock
import java.time.Duration

class SignInImpl(
    private val identity: IdentityFacade,
    private val sessions: CurrentSession,
    private val clock: Clock,
    private val sessionLifetime: Duration
) : SignIn {
    override fun signIn(request: SignInDto): CommandResult<SignedInUser> {
        val email = input { EmailAddress.normalized(request.email) } ?: return wrongCredentials()
        val session = try {
            identity.authenticate(email, request.password, clock.instant(), sessionLifetime)
        } catch (_: InvalidCredentialsException) {
            return wrongCredentials()
        }
        val user = sessions.find(session.id.value.toString()) ?: return wrongCredentials()
        return CommandResult.Success(user)
    }

    private fun wrongCredentials() =
        CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Wrong email or password")
}

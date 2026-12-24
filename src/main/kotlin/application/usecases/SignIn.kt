// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part, change C14)

package application.usecases

import application.common.CommandResult
import application.dtos.queries.SignInDto
import application.dtos.results.SignedInUser

/** Sign In: checks the email and password and opens a session. */
interface SignIn {
    fun signIn(request: SignInDto): CommandResult<SignedInUser>
}

/** Finds who is signed in with a session token, or null if the token is unknown, expired or closed. */
interface CurrentSession {
    fun find(sessionToken: String): SignedInUser?
}

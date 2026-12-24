package application.usecases

import application.common.CommandResult

interface SignOut {
    /** The authentication adapter supplies the token from the authenticated request. */
    fun signOut(authenticatedToken: String): CommandResult<Unit>
}

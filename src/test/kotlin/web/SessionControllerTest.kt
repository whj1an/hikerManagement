// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package web

import adapters.web.SessionController
import adapters.web.WebExceptionHandler
import application.common.CommandResult
import application.common.RejectionCode
import application.common.Role
import application.dtos.queries.SignInDto
import application.dtos.results.SignedInUser
import application.usecases.CurrentSession
import application.usecases.SignIn
import application.usecases.SignOut
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import kotlin.test.assertEquals

// Tests the HTTP part of Sign In and Sign Out. SecuritySessionTest exercises the security filter chain.
// The use cases are replaced by FakeSessions (below). No database, no Spring context.
class SessionControllerTest {
    val fake = FakeSessions()
    val mvc: MockMvc = MockMvcBuilders
        .standaloneSetup(SessionController(fake, fake, fake))
        .setControllerAdvice(WebExceptionHandler())
        .build()

    val olivia = SignedInUser("token-1", "00000000-0000-0000-0000-00000000b001", "Olivia Organizer",
        setOf(Role.HIKER, Role.ORGANIZER))

    @Test
    fun `sign in returns the user and the token`() {
        fake.signInResult = CommandResult.Success(olivia)

        mvc.perform(post("/api/session").contentType(MediaType.APPLICATION_JSON)
            .content("""{"email":"organizer@cairn.test","password":"secret"}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.sessionToken").value("token-1"))
            .andExpect(jsonPath("$.displayName").value("Olivia Organizer"))
        assertEquals(SignInDto("organizer@cairn.test", "secret"), fake.lastSignIn)
    }

    @Test
    fun `wrong password returns 401`() {
        fake.signInResult = CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Wrong email or password")

        mvc.perform(post("/api/session").contentType(MediaType.APPLICATION_JSON)
            .content("""{"email":"organizer@cairn.test","password":"nope"}"""))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.message").value("Wrong email or password"))
    }

    @Test
    fun `current session needs a valid bearer token`() {
        fake.users["token-1"] = olivia

        mvc.perform(get("/api/session").header("Authorization", "Bearer token-1"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.userId").value(olivia.userId))
        mvc.perform(get("/api/session").header("Authorization", "Bearer unknown"))
            .andExpect(status().isUnauthorized)
        mvc.perform(get("/api/session"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `sign out returns 204 and closes the token's session`() {
        mvc.perform(delete("/api/session").header("Authorization", "Bearer token-1"))
            .andExpect(status().isNoContent)
        assertEquals("token-1", fake.lastSignOut)
    }

}

// Remembers what the controller asked for and returns the prepared answers.
class FakeSessions : SignIn, SignOut, CurrentSession {
    var signInResult: CommandResult<SignedInUser> = CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "no")
    var lastSignIn: SignInDto? = null
    var lastSignOut: String? = null
    val users = mutableMapOf<String, SignedInUser>()

    override fun signIn(request: SignInDto): CommandResult<SignedInUser> {
        lastSignIn = request
        return signInResult
    }

    override fun signOut(authenticatedToken: String): CommandResult<Unit> {
        lastSignOut = authenticatedToken
        return CommandResult.Success(Unit)
    }

    override fun find(sessionToken: String): SignedInUser? = users[sessionToken]
}

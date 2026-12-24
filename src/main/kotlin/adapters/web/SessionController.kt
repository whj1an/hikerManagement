// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters.web

import application.dtos.queries.SignInDto
import application.common.CommandResult
import application.usecases.CurrentSession
import application.usecases.SignIn
import application.usecases.SignOut
import org.springframework.http.HttpHeaders
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// Sign In and Sign Out.
//   POST   /api/session  {email, password}  -> 200 with the user and the session token, or 401
//   GET    /api/session                     -> 200 with the signed-in user, or 401 (used after a page refresh)
//   DELETE /api/session                     -> 204, the session is closed
// The token is sent back in the header "Authorization: Bearer <token>".
@RestController
@RequestMapping("/api/session")
class SessionController(
    private val signIn: SignIn,
    private val signOut: SignOut,
    private val currentSession: CurrentSession,
) {
    @PostMapping
    fun signIn(@RequestBody body: SignInDto): ResponseEntity<Any> {
        val response = signIn.signIn(body).toResponse { it }
        return ResponseEntity.status(response.statusCode).cacheControl(CacheControl.noStore()).body(response.body)
    }

    @GetMapping
    fun current(@RequestHeader(HttpHeaders.AUTHORIZATION, required = false) header: String?): ResponseEntity<Any> {
        val token = bearerToken(header) ?: return unauthenticated()
        val user = currentSession.find(token) ?: return unauthenticated()
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(user)
    }

    @DeleteMapping
    fun signOut(@RequestHeader(HttpHeaders.AUTHORIZATION, required = false) header: String?): ResponseEntity<Any> {
        val token = bearerToken(header) ?: return unauthenticated()
        return when (val result = signOut.signOut(token)) {
            is CommandResult.Success -> ResponseEntity.noContent().build()
            is CommandResult.Rejected -> rejection(result.code, result.message)
        }
    }
}

/** The token from "Authorization: Bearer <token>", or null. */
fun bearerToken(header: String?): String? {
    if (header == null || !header.startsWith("Bearer ", ignoreCase = true)) return null
    val token = header.substring("Bearer ".length).trim()
    return if (token.isEmpty()) null else token
}

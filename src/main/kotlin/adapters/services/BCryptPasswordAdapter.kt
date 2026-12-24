// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters.services

import application.services.PasswordHasher
import domain.identity.PasswordCredential
import domain.identity.PasswordVerifier
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import java.time.Instant

/** Hashes and checks passwords with BCrypt. The plain password is never stored or logged. */
@Component
class BCryptPasswordAdapter : PasswordHasher, PasswordVerifier {
    private val encoder = BCryptPasswordEncoder()

    override fun hash(password: String, now: Instant): PasswordCredential {
        require(password.toByteArray().size <= 72) { "Password must be at most 72 UTF-8 bytes" }
        return PasswordCredential(encoder.encode(password), ALGORITHM, now)
    }

    override fun matches(password: String, credential: PasswordCredential): Boolean {
        if (!credential.algorithm.equals(ALGORITHM, ignoreCase = true) || password.toByteArray().size > 72) return false
        return encoder.matches(password, credential.hash)
    }

    companion object {
        const val ALGORITHM = "bcrypt"
    }
}

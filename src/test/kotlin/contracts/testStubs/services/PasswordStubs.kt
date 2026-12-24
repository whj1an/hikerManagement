// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import application.services.PasswordHasher
import domain.identity.PasswordCredential
import domain.identity.PasswordVerifier
import java.security.MessageDigest
import java.time.Instant

class PasswordHasherStub : PasswordHasher {
    val hashed = mutableListOf<String>()

    /** Hashes the password with SHA-256, which is enough for tests. */
    override fun hash(password: String, now: Instant): PasswordCredential {
        hashed.add(password)
        return PasswordCredential(digest(password), ALGORITHM, now)
    }

    companion object {
        const val ALGORITHM = "stub-sha256"
        /** Hex SHA-256 digest of the password. */
        fun digest(password: String): String = MessageDigest.getInstance("SHA-256")
            .digest(password.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

class PasswordVerifierStub : PasswordVerifier {
    /** Checks the password against the stub hash. */
    override fun matches(password: String, credential: PasswordCredential): Boolean =
        credential.algorithm == PasswordHasherStub.ALGORITHM && credential.hash == PasswordHasherStub.digest(password)
}

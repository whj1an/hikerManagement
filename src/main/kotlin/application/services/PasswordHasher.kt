package application.services

import domain.identity.PasswordCredential
import java.time.Instant

fun interface PasswordHasher {
    fun hash(password: String, now: Instant): PasswordCredential
}

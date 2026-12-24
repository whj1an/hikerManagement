// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package infrastructure.jpa.entities.identity

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

/** Row of the user_accounts table (V10). */
@Entity
@Table(name = "user_accounts")
class UserAccountJpaEntity(
    @Id
    var id: UUID,
    var loginEmail: String,
    var hikerId: UUID?,
    var roles: String,
    var passwordHash: String,
    var passwordAlgorithm: String,
    var passwordChangedAt: Instant,
    var enabled: Boolean,
    @Version
    var version: Long? = null,
)

/** Row of the sessions table (V10). */
@Entity
@Table(name = "sessions")
class SessionJpaEntity(
    @Id
    var id: UUID,
    var accountId: UUID,
    var issuedAt: Instant,
    var expiresAt: Instant,
    var revokedAt: Instant?,
    @Version
    var version: Long? = null,
)

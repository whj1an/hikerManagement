// SEG3102 Project. Haojian Wang, 300411829

package infrastructure.jpa.entities.hikers

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.util.UUID

/** Row of the invitations table (V20). */
@Entity
@Table(name = "invitations")
class InvitationJpaEntity(
    @Id
    var code: String,
    var consumedBy: UUID?,
    @Version
    var version: Long? = null,
)

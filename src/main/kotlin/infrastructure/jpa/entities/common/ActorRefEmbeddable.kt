// SEG3102 Project. Haojian Wang, 300411829

package infrastructure.jpa.entities.common

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import domain.identity.ActorKind
import java.util.UUID

/**
 * Columns of a domain.identity.ActorRef, shared by every aggregate that records who changed it.
 * Map it with @AttributeOverrides to <prefix>_kind, <prefix>_account_id and <prefix>_job_id.
 */
@Embeddable
class ActorRefEmbeddable(
    @Enumerated(EnumType.STRING)
    @Column(name = "kind")
    var kind: ActorKind? = null,
    @Column(name = "account_id")
    var accountId: UUID? = null,
    @Column(name = "job_id")
    var jobId: String? = null,
)

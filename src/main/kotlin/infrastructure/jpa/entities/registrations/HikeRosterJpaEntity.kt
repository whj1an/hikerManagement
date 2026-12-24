package infrastructure.jpa.entities.registrations

import domain.registrations.SignUpStatus
import domain.registrations.StatusChangeCause
import infrastructure.jpa.entities.common.ActorRefEmbeddable
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "hike_rosters")
class HikeRosterJpaEntity(
    @Id val hikeId: UUID,
    val capacity: Int,
    var nextSequence: Long,
    var cancelled: Boolean,
    @Version var version: Long? = null,
    @OneToMany(mappedBy = "roster", cascade = [CascadeType.ALL])
    @OrderBy("sequence ASC")
    val entries: MutableList<SignUpJpaEntity> = mutableListOf(),
)

@Entity
@Table(name = "sign_ups")
class SignUpJpaEntity(
    @Id val id: UUID,
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hike_id", nullable = false)
    val roster: HikeRosterJpaEntity,
    val hikerId: UUID,
    val signedUpAt: Instant,
    val sequence: Long,
    @ElementCollection
    @CollectionTable(name = "sign_up_status_changes", joinColumns = [JoinColumn(name = "sign_up_id")])
    @OrderColumn(name = "position")
    val history: MutableList<SignUpChangeEmbeddable> = mutableListOf(),
)

@Embeddable
class SignUpChangeEmbeddable(
    @Enumerated(EnumType.STRING) val status: SignUpStatus,
    @Enumerated(EnumType.STRING) val cause: StatusChangeCause,
    val occurredAt: Instant,
    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "kind", column = Column(name = "actor_kind")),
        AttributeOverride(name = "accountId", column = Column(name = "actor_account_id")),
        AttributeOverride(name = "jobId", column = Column(name = "actor_job_id")),
    )
    val actor: ActorRefEmbeddable,
    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "kind", column = Column(name = "trigger_kind")),
        AttributeOverride(name = "accountId", column = Column(name = "trigger_account_id")),
        AttributeOverride(name = "jobId", column = Column(name = "trigger_job_id")),
    )
    val triggeredBy: ActorRefEmbeddable?,
)

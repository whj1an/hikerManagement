// SEG3102 Project. Mark Chen, 300354734

package infrastructure.jpa.entities.hikes

import domain.hikes.HikeStatus
import domain.identity.ActorKind
import domain.trails.TrailDifficulty
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

/** Row of the hikes table (V30). Only the adapters in adapters.repositories use it. */
@Entity
@Table(name = "hikes")
class HikeJpaEntity(
    @Id
    var id: UUID,
    var title: String,
    var description: String,
    var trailId: String,
    var organizerId: UUID,
    @Enumerated(EnumType.STRING)
    var difficulty: TrailDifficulty,

    var startAt: Instant,
    var expectedDurationSeconds: Long,
    var registrationDeadline: Instant,
    var capacity: Int,

    @Enumerated(EnumType.STRING)
    var status: HikeStatus,
    var cancellationReason: String?,

    /** D3 bonus (hiking map): meeting point, columns meeting_latitude and meeting_longitude (V70). */
    var meetingLatitude: Double,
    var meetingLongitude: Double,

    /** History of status changes; rows of hike_lifecycle_events, in the order of the position column. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "hike_lifecycle_events", joinColumns = [JoinColumn(name = "hike_id")])
    @OrderColumn(name = "position")
    var lifecycle: MutableList<LifecycleEventEmbeddable> = mutableListOf(),

    /** Null for a new row; Hibernate then inserts it with version 0 and increments it on every update. */
    @Version
    var version: Long? = null,
)

/** One row of hike_lifecycle_events. The actor is stored as the usual three ActorRef columns. */
@Embeddable
class LifecycleEventEmbeddable(
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status")
    var fromStatus: HikeStatus? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status")
    var toStatus: HikeStatus? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "actor_kind")
    var actorKind: ActorKind? = null,
    @Column(name = "actor_account_id")
    var actorAccountId: UUID? = null,
    @Column(name = "actor_job_id")
    var actorJobId: String? = null,
    @Column(name = "occurred_at")
    var occurredAt: Instant? = null,
    @Column(name = "reason")
    var reason: String? = null,
)

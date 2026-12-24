package infrastructure.jpa.entities.notifications

import infrastructure.jpa.entities.common.ActorRefEmbeddable
import jakarta.persistence.*
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "reminder_batches")
class ReminderBatchRow(
    @Id val id: UUID,
    @Column(name = "hike_id", nullable = false)
    var hikeId: UUID,
    @Column(name = "hike_date", nullable = false)
    var hikeDate: LocalDate,
    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "kind", column = Column(name = "actor_kind", nullable = false)),
        AttributeOverride(name = "accountId", column = Column(name = "actor_account_id")),
        AttributeOverride(name = "jobId", column = Column(name = "actor_job_id", columnDefinition = "text"))
    )
    var actor: ActorRefEmbeddable,
    @Column(name = "ran_at", nullable = false)
    var ranAt: Instant,
    @Column(name = "weather_warning_included", nullable = false)
    var weatherWarningIncluded: Boolean,
    @Column(name = "notification_ids_json", nullable = false, columnDefinition = "text")
    var notificationIdsJson: String,
    @Version var version: Long? = null
)

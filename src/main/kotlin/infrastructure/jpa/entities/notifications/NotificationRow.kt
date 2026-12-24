package infrastructure.jpa.entities.notifications

import domain.notifications.*
import domain.identity.*
import java.time.*
import java.util.UUID
import jakarta.persistence.*

@Entity
@Table(name = "notifications")
class NotificationRow(
    @Id val id: UUID,
    @Enumerated(EnumType.STRING) @Column(name = "type", nullable = false)
    var type: NotificationType,
    @Column(name = "recipient_id", nullable = false)
    var recipientId: UUID,
    @Column(name = "hike_id", nullable = false)
    var hikeId: UUID,
    @Column(name = "sign_up_id", nullable = true)
    var signUpId: UUID?,
    @Column(name = "email", nullable = false, columnDefinition = "text")
    var email: String,
    @Column(name = "subject", nullable = false, columnDefinition = "text")
    var subject: String,
    @Column(name = "body", nullable = false, columnDefinition = "text")
    var body: String,
    @Column(name = "deduplication_key", nullable = false, columnDefinition = "text")
    var deduplicationKey: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant,
    @Enumerated(EnumType.STRING) @Column(name = "warning", nullable = true)
    var warning: Precipitation?,
    @Column(name = "forecast_date", nullable = true)
    var forecastDate: LocalDate?,
    @Column(name = "cancellation_reason", nullable = true, columnDefinition = "text")
    var cancellationReason: String?,
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false)
    var status: DeliveryStatus,
    @Column(name = "next_attempt_at", nullable = false)
    var nextAttemptAt: Instant,
    @Column(name = "attempts_json", nullable = false, columnDefinition = "text")
    var attemptsJson: String,
    @Version var version: Long? = null
)

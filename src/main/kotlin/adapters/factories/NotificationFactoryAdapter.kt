package adapters.factories

import domain.hikers.HikerId
import domain.hikes.HikeId
import domain.identity.ActorRef
import domain.notifications.*
import domain.registrations.SignUpId
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Component
class NotificationFactoryAdapter : NotificationFactory {
    override fun create(
        type: NotificationType, recipientId: HikerId, hikeId: HikeId, signUpId: SignUpId?,
        recipient: Recipient, content: MessageContent, key: DeduplicationKey, now: Instant,
        warning: WeatherWarning?, cancellationReason: String?
    ) = Notification(NotificationId(UUID.randomUUID()), type, recipientId, hikeId, signUpId,
        recipient, content, key, now, warning, cancellationReason)
}

@Component
class ReminderBatchFactoryAdapter : ReminderBatchFactory {
    override fun create(
        hikeId: HikeId, hikeDate: LocalDate, actor: ActorRef, now: Instant,
        weatherWarningIncluded: Boolean, notificationIds: Set<NotificationId>
    ) = ReminderBatch(ReminderBatchId(UUID.randomUUID()), hikeId, hikeDate, actor, now,
        weatherWarningIncluded, notificationIds)
}

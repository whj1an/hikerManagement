// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.factories

import domain.hikers.HikerId
import domain.hikes.HikeId
import domain.identity.ActorRef
import domain.notifications.*
import domain.registrations.SignUpId
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class NotificationFactoryStub : NotificationFactory {
    /** Builds a new notification with a random ID. */
    override fun create(type: NotificationType, recipientId: HikerId, hikeId: HikeId, signUpId: SignUpId?,
        recipient: Recipient, content: MessageContent, key: DeduplicationKey, now: Instant,
        warning: WeatherWarning?, cancellationReason: String?): Notification =
        Notification(NotificationId(UUID.randomUUID()), type, recipientId, hikeId, signUpId, recipient,
            content, key, now, warning, cancellationReason)
}

class ReminderBatchFactoryStub : ReminderBatchFactory {
    /** Builds a new reminder batch with a random ID. */
    override fun create(hikeId: HikeId, hikeDate: LocalDate, actor: ActorRef, now: Instant,
        weatherWarningIncluded: Boolean, notificationIds: Set<NotificationId>): ReminderBatch =
        ReminderBatch(ReminderBatchId(UUID.randomUUID()), hikeId, hikeDate, actor, now,
            weatherWarningIncluded, notificationIds)
}

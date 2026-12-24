/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.notifications

import domain.common.AggregateRoot
import domain.common.DomainEvent
import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.hikes.HikeId
import domain.identity.ActorRef
import domain.registrations.SignUpId
import java.time.*

enum class NotificationType { SIGN_UP_CONFIRMED, WAITLISTED, PROMOTED, REMOVED_INELIGIBLE, HIKE_CANCELLED, REMINDER }
enum class DeliveryStatus { PENDING, SENT, RETRYING, SUPPRESSED }
enum class Precipitation { RAIN, SNOW }
data class Recipient(val email: EmailAddress)
data class MessageContent(val subject: String, val body: String) {
    init { require(subject.isNotBlank() && body.isNotBlank()) }
}
@JvmInline
value class DeduplicationKey(val value: String) {
    init { require(value.isNotBlank()) }
    companion object {
        fun reminder(hikeId: HikeId, hikerId: HikerId) = DeduplicationKey("reminder:${hikeId.value}:${hikerId.value}")
    }
}
data class WeatherWarning(val condition: Precipitation, val forecastDate: LocalDate)
data class DeliveryAttempt(val attemptedAt: Instant, val succeeded: Boolean, val errorCode: String?) {
    init { require(if (succeeded) errorCode == null else !errorCode.isNullOrBlank()) }
}
data class NotificationQueued(val notificationId: NotificationId, override val occurredAt: Instant) : DomainEvent
data class NotificationDeliveryChanged(val notificationId: NotificationId, val status: DeliveryStatus,
    override val occurredAt: Instant) : DomainEvent

class Notification(val id: NotificationId, val type: NotificationType, val recipientId: HikerId,
    val hikeId: HikeId, val signUpId: SignUpId?, val recipient: Recipient, val content: MessageContent,
    val deduplicationKey: DeduplicationKey, val createdAt: Instant, val weatherWarning: WeatherWarning? = null,
    val cancellationReason: String? = null, override val version: Long = 0) : AggregateRoot() {
    init {
        require(weatherWarning == null || type == NotificationType.REMINDER)
        require(type != NotificationType.REMINDER || (signUpId != null && deduplicationKey == DeduplicationKey.reminder(hikeId, recipientId)))
        require(type != NotificationType.HIKE_CANCELLED || (!cancellationReason.isNullOrBlank() && content.body.contains(cancellationReason)))
        record(NotificationQueued(id, createdAt))
    }
    var status = DeliveryStatus.PENDING
        private set
    var nextAttemptAt = createdAt
        private set
    private val deliveryAttempts = mutableListOf<DeliveryAttempt>()
    val attempts get() = deliveryAttempts.toList()
    companion object {
        fun restore(
            id: NotificationId, type: NotificationType, recipientId: HikerId, hikeId: HikeId,
            signUpId: SignUpId?, recipient: Recipient, content: MessageContent, key: DeduplicationKey,
            createdAt: Instant, warning: WeatherWarning?, cancellationReason: String?,
            status: DeliveryStatus, nextAttemptAt: Instant, attempts: List<DeliveryAttempt>, version: Long
        ) = Notification(id, type, recipientId, hikeId, signUpId, recipient, content, key, createdAt,
            warning, cancellationReason, version).also {
            it.status = status
            it.nextAttemptAt = nextAttemptAt
            it.deliveryAttempts.addAll(attempts)
            it.clearEvents()
        }
    }

    fun isDue(now: Instant) = status in setOf(DeliveryStatus.PENDING, DeliveryStatus.RETRYING) && now >= nextAttemptAt
    fun recordAttempt(succeeded: Boolean, error: String?, now: Instant, retryDelay: Duration = Duration.ofMinutes(5)) {
        check(isDue(now))
        require(!retryDelay.isNegative)
        val attempt = DeliveryAttempt(now, succeeded, error)
        deliveryAttempts.add(attempt)
        status = if (succeeded) DeliveryStatus.SENT else DeliveryStatus.RETRYING
        nextAttemptAt = if (succeeded) now else now.plus(retryDelay)
        record(NotificationDeliveryChanged(id, status, now))
    }
    fun suppress(now: Instant) {
        if (status == DeliveryStatus.SUPPRESSED) return
        check(status != DeliveryStatus.SENT)
        require(now >= createdAt)
        status = DeliveryStatus.SUPPRESSED
        record(NotificationDeliveryChanged(id, status, now))
    }
}

data class ReminderBatchPrepared(val batchId: ReminderBatchId, val hikeId: HikeId,
    override val occurredAt: Instant) : DomainEvent
class ReminderBatch(val id: ReminderBatchId, val hikeId: HikeId, val hikeDate: LocalDate,
    val runBy: ActorRef, val ranAt: Instant, val weatherWarningIncluded: Boolean,
    notificationIds: Set<NotificationId>, override val version: Long = 0) : AggregateRoot() {
    val notificationIds = notificationIds.toSet()
    init { record(ReminderBatchPrepared(id, hikeId, ranAt)) }
    fun queuedCount() = notificationIds.size
}

class ReminderPolicy(val zone: ZoneId = ZoneId.of("America/Toronto")) {
    fun isDue(startAt: Instant, now: Instant) = startAt.atZone(zone).toLocalDate() ==
        now.atZone(zone).toLocalDate().plusDays(1)
}

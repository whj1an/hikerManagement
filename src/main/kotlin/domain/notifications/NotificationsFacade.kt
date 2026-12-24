/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.notifications

import domain.common.DomainOperations
import domain.hikers.HikerRepository
import domain.hikes.HikeId
import domain.hikes.HikeRepository
import domain.hikes.HikeStatus
import domain.identity.SystemActor
import domain.registrations.HikeRosterRepository
import domain.registrations.SignUpStatus
import java.time.Instant

class NotificationsFacade(private val notifications: NotificationRepository, private val batches: ReminderBatchRepository,
    private val factory: NotificationFactory, private val batchFactory: ReminderBatchFactory,
    private val hikes: HikeRepository, private val rosters: HikeRosterRepository, private val hikers: HikerRepository,
    private val operations: DomainOperations, private val reminderPolicy: ReminderPolicy = ReminderPolicy()) {
    fun queue(type: NotificationType, recipientId: domain.hikers.HikerId, hikeId: HikeId,
        signUpId: domain.registrations.SignUpId?, content: MessageContent, key: DeduplicationKey,
        now: Instant, warning: WeatherWarning? = null, cancellationReason: String? = null): Notification = operations.execute { track ->
        val existing = notifications.findByKey(key)
        if (existing != null) existing else {
            val hiker = requireNotNull(hikers.findById(recipientId))
            val notification = factory.create(type, recipientId, hikeId, signUpId, Recipient(hiker.email), content,
                key, now, warning, cancellationReason)
            notifications.save(notification); track(notification)
            notification
        }
    }
    /** Weather lookup and message formatting belong to the application adapters. */
    fun prepareReminder(hikeId: HikeId, actor: SystemActor, now: Instant, warning: WeatherWarning?,
        content: MessageContent): Int = operations.execute { track ->
        val hike = requireNotNull(hikes.findById(hikeId))
        require(hike.status != HikeStatus.CANCELLED)
        require(reminderPolicy.isDue(hike.schedule.startAt, now)) { "Reminder not due" }
        val date = hike.schedule.localStartDate(reminderPolicy.zone)
        require(warning == null || warning.forecastDate == date)
        if (batches.findByHike(hikeId, date) != null) 0 else {
            val roster = requireNotNull(rosters.findByHikeId(hikeId))
            val created = mutableSetOf<NotificationId>()
            for (entry in roster.signUps.filter { it.status == SignUpStatus.CONFIRMED }) {
                val key = DeduplicationKey.reminder(hikeId, entry.hikerId)
                if (notifications.findByKey(key) != null) continue
                val hiker = requireNotNull(hikers.findById(entry.hikerId))
                val notification = factory.create(NotificationType.REMINDER, hiker.id, hikeId, entry.id,
                    Recipient(hiker.email), content, key, now, warning)
                notifications.save(notification); track(notification)
                created.add(notification.id)
            }
            val batch = batchFactory.create(hikeId, date, actor.toActorRef(), now, warning != null, created)
            batches.save(batch); track(batch)
            created.size
        }
    }
    fun due(now: Instant): List<Notification> = notifications.findDue(now)
    /** Invoke immediately before dispatch; cancelled reminders must not reach the email adapter. */
    fun readyForDispatch(id: NotificationId, now: Instant): Boolean = operations.execute { track ->
        val notification = requireNotNull(notifications.findById(id))
        if (!notification.isDue(now)) false else {
            val stale = notification.type == NotificationType.REMINDER && (
                hikes.findById(notification.hikeId)?.status.let { it == null || it == HikeStatus.CANCELLED } ||
                rosters.findByHikeId(notification.hikeId)?.signUps?.none {
                    it.id == notification.signUpId && it.status == SignUpStatus.CONFIRMED
                } != false)
            if (stale) {
                notification.suppress(now)
                notifications.save(notification); track(notification)
            }
            !stale
        }
    }
    fun recordAttempt(id: NotificationId, succeeded: Boolean, error: String?, now: Instant) = operations.execute { track ->
        val notification = requireNotNull(notifications.findById(id))
        notification.recordAttempt(succeeded, error, now)
        notifications.save(notification); track(notification)
    }
}

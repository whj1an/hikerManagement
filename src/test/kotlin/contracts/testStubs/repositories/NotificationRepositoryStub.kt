// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.repositories

import domain.hikes.HikeId
import domain.notifications.*
import java.time.Instant
import java.time.LocalDate

/** In-memory outbox. The deduplication key is unique, as in the real adapter. */
class NotificationRepositoryStub : NotificationRepository {
    private val notifications = linkedMapOf<NotificationId, Notification>()

    /** Finds a notification by ID. */
    override fun findById(id: NotificationId): Notification? = notifications[id]
    /** Finds a notification by its deduplication key. */
    override fun findByKey(key: DeduplicationKey): Notification? =
        notifications.values.firstOrNull { it.deduplicationKey == key }
    /** Notifications due to be sent at the given time. */
    override fun findDue(now: Instant): List<Notification> = notifications.values.filter { it.isDue(now) }
    /** Stores the notification, rejecting a deduplication key another notification already uses. */
    override fun save(notification: Notification, expectedVersion: Long) {
        require(notifications.values.none { it.id != notification.id && it.deduplicationKey == notification.deduplicationKey }) {
            "Duplicate deduplication key"
        }
        notifications[notification.id] = notification
    }

    /** All notifications, in the order they were first saved. */
    fun all(): List<Notification> = notifications.values.toList()
}

class ReminderBatchRepositoryStub : ReminderBatchRepository {
    private val batches = mutableListOf<ReminderBatch>()

    /** Finds the reminder batch for the hike and date. */
    override fun findByHike(hikeId: HikeId, hikeDate: LocalDate): ReminderBatch? =
        batches.firstOrNull { it.hikeId == hikeId && it.hikeDate == hikeDate }
    /** Stores the batch, rejecting a second batch for the same hike and date. */
    override fun save(batch: ReminderBatch, expectedVersion: Long) {
        require(batches.none { it.id != batch.id && it.hikeId == batch.hikeId && it.hikeDate == batch.hikeDate }) {
            "Reminder batch already exists"
        }
        batches.removeAll { it.id == batch.id }
        batches.add(batch)
    }

    /** All reminder batches. */
    fun all(): List<ReminderBatch> = batches.toList()
}

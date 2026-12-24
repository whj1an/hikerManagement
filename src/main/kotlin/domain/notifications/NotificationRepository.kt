/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.notifications

import domain.hikes.HikeId
import java.time.Instant
import java.time.LocalDate

interface NotificationRepository {
    fun findById(id: NotificationId): Notification?
    fun findByKey(key: DeduplicationKey): Notification?
    fun findDue(now: Instant): List<Notification>
    /** The deduplication key has a unique constraint. */
    fun save(notification: Notification, expectedVersion: Long = notification.version)
}
interface ReminderBatchRepository {
    fun findByHike(hikeId: HikeId, hikeDate: LocalDate): ReminderBatch?
    /** Enforces uniqueness of (hikeId, hikeDate). */
    fun save(batch: ReminderBatch, expectedVersion: Long = batch.version)
}

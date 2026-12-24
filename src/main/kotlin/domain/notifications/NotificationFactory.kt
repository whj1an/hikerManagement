/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.notifications

import domain.hikers.HikerId
import domain.hikes.HikeId
import domain.identity.ActorRef
import domain.registrations.SignUpId
import java.time.Instant
import java.time.LocalDate

interface NotificationFactory {
    fun create(type: NotificationType, recipientId: HikerId, hikeId: HikeId, signUpId: SignUpId?,
        recipient: Recipient, content: MessageContent, key: DeduplicationKey, now: Instant,
        warning: WeatherWarning? = null, cancellationReason: String? = null): Notification
}
interface ReminderBatchFactory {
    fun create(hikeId: HikeId, hikeDate: LocalDate, actor: ActorRef, now: Instant,
        weatherWarningIncluded: Boolean, notificationIds: Set<NotificationId>): ReminderBatch
}

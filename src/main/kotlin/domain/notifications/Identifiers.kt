/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.notifications

import java.util.UUID

@JvmInline
value class NotificationId(val value: UUID)

@JvmInline
value class ReminderBatchId(val value: UUID)

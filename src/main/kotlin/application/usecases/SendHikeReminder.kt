/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.CommandResult
import application.common.SystemContext
import application.dtos.results.SendHikeReminderResult

interface SendHikeReminder {
    /** UC09: Trusted scheduled command. Remind confirmed hikers one local day before start; weather failure is non-blocking. */
    fun sendHikeReminder(hikeId: String, system: SystemContext): CommandResult<SendHikeReminderResult>
}

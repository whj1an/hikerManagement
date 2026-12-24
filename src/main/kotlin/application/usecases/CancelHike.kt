/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.queries.HikeCancelDto
import application.dtos.results.CancelHikeResult

interface CancelHike {
    /** UC11: Only the hike organizer or an administrator may cancel before start. Cancel active sign-ups and queue reason emails. */
    fun cancelHike(dto: HikeCancelDto, actor: ActorContext): CommandResult<CancelHikeResult>
}

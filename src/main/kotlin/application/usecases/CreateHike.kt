/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.queries.HikeCreateDto
import application.dtos.results.CreateHikeResult

interface CreateHike {
    /** UC10: Only an approved organizer with valid qualification may create a hike; record the authenticated creator. */
    fun createHike(dto: HikeCreateDto, actor: ActorContext): CommandResult<CreateHikeResult>
}

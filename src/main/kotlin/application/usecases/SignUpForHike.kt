/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.queries.SignUpCreateDto
import application.dtos.results.SignUpForHikeResult

interface SignUpForHike {
    /** UC05: Atomically reserve a seat or append to the FIFO waitlist for the acting hiker. Queue an email after commit. */
    fun signUpForHike(dto: SignUpCreateDto, actor: ActorContext): CommandResult<SignUpForHikeResult>
}

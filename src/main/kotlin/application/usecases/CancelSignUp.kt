/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.queries.SignUpCancelDto
import application.dtos.results.CancelSignUpResult

interface CancelSignUp {
    /** UC06: Only the sign-up owner may cancel before the deadline. Atomically promote the first eligible waitlisted hiker. */
    fun cancelSignUp(dto: SignUpCancelDto, actor: ActorContext): CommandResult<CancelSignUpResult>
}

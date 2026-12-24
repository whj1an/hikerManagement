/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.queries.CertificationCreateDto
import application.dtos.queries.HikerUpdateDto
import application.dtos.queries.MembershipStatusDto
import application.dtos.results.UpdateHikerResult

interface UpdateHiker {
    /** UC07: A hiker may update their own profile; administrators may maintain profiles. Validate email uniqueness. */
    fun updateHiker(dto: HikerUpdateDto, actor: ActorContext): CommandResult<UpdateHikerResult>

    /** UC07: Administrator-only update of the recorded membership status; no club enrollment is performed. */
    fun updateMembershipStatus(dto: MembershipStatusDto, actor: ActorContext): CommandResult<UpdateHikerResult>

    /** UC07: Administrator-only approval of leader certification and organizer level. Validate certificate dates and number. */
    fun recordLeaderCertification(dto: CertificationCreateDto, actor: ActorContext): CommandResult<UpdateHikerResult>
}

/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.dtos.queries



/** Input only; current time and acting identity are obtained from trusted execution context. */
data class HikerCreateDto(
    val invitationCode: String,
    val password: String,
    val profile: HikerProfileInput,
    val waiver: WaiverAcceptanceInput
)

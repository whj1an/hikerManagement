/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.dtos.queries

import java.time.LocalDate

/** Input only; current time and acting identity are obtained from trusted execution context. */
data class HikeSearchDto(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: TrailDifficulty? = null,
    val matchingSkillOnly: Boolean = false,
    val includeFull: Boolean = false
)

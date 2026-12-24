/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.dtos.queries

import java.time.Duration
import java.time.OffsetDateTime

/** Input only; current time and acting identity are obtained from trusted execution context. */
data class HikeCreateDto(
    val title: String,
    val description: String,
    val trailId: String,
    val startAt: OffsetDateTime,
    val expectedDuration: Duration,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int,
    /** D3 bonus (hiking map): where the group meets; null means the trail's starting point. */
    val meetingPoint: GeoPointDto? = null
)

/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.dtos.results

import java.time.Duration
import java.time.OffsetDateTime
import application.dtos.queries.TrailDifficulty

enum class HikeStatus { OPEN, FULL, CLOSED, CANCELLED, COMPLETED }
enum class SignUpStatus { CONFIRMED, WAITLISTED, CANCELLED }

/** Public browse view deliberately omits hiker profiles, contact details and waitlist identities. */
data class HikeSummary(
    val hikeId: String,
    val title: String,
    val description: String,
    val trailId: String,
    val trailName: String,
    val startingPoint: String,
    val organizerName: String,
    val startAt: OffsetDateTime,
    val expectedDuration: Duration,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int,
    val remainingSpots: Int,
    val difficulty: TrailDifficulty,
    val status: HikeStatus,
    val matchesSkill: Boolean?,
    val mySignUp: SignUpForHikeResult? = null,
    /** D3 bonus (hiking map): the meeting point of the hike (startingPoint gives it as text). */
    val meetingPoint: application.dtos.queries.GeoPointDto? = null
)

data class BrowseHikesResult(val hikes: List<HikeSummary>)
data class RegisterHikerResult(val hikerId: String)
data class CreateHikeResult(val hikeId: String, val status: HikeStatus)
data class SignUpForHikeResult(val signUpId: String, val status: SignUpStatus, val waitlistPosition: Int?)
data class CancelSignUpResult(val signUpId: String, val status: SignUpStatus, val hikeStatus: HikeStatus)
data class UpdateHikerResult(val hikerId: String)
data class CloseHikeResult(val hikeId: String, val status: HikeStatus, val changed: Boolean)
data class SendHikeReminderResult(val hikeId: String, val queuedCount: Int, val weatherWarningIncluded: Boolean)
data class CancelHikeResult(val hikeId: String, val status: HikeStatus, val cancelledSignUpCount: Int)

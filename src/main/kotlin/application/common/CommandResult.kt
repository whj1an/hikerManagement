/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.common

/** Contract-level outcome; implementations validate input and authorization before mutation. */
sealed interface CommandResult<out T> {
    data class Success<T>(val value: T) : CommandResult<T>
    data class Rejected(val code: RejectionCode, val message: String) : CommandResult<Nothing>
}

enum class RejectionCode {
    UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, INVALID_INPUT, INVALID_INVITATION,
    EMAIL_ALREADY_USED, WAIVER_REQUIRED, GUARDIAN_REQUIRED, INACTIVE_MEMBERSHIP,
    SKILL_MISMATCH, DUPLICATE_SIGN_UP, REGISTRATION_CLOSED, HIKE_NOT_JOINABLE,
    SIGN_UP_NOT_ACTIVE, INVALID_CERTIFICATION, ORGANIZER_LEVEL_TOO_LOW,
    TRAIL_NOT_ALLOWED, TRAIL_OUT_OF_SEASON, TRAIL_DATA_UNAVAILABLE,
    HIKE_ALREADY_CANCELLED, HIKE_ALREADY_STARTED, NOT_DUE, CONFLICT,
    // D3 bonus (hiking map)
    MEETING_POINT_TOO_FAR
}

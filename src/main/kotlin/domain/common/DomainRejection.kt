package domain.common

enum class DomainRejectionReason {
    FORBIDDEN, NOT_FOUND, INVALID_INVITATION, EMAIL_ALREADY_USED, INACTIVE_MEMBERSHIP,
    SKILL_MISMATCH, DUPLICATE_SIGN_UP, REGISTRATION_CLOSED, HIKE_NOT_JOINABLE,
    SIGN_UP_NOT_ACTIVE, INVALID_CERTIFICATION, ORGANIZER_LEVEL_TOO_LOW,
    TRAIL_NOT_ALLOWED, TRAIL_OUT_OF_SEASON, TRAIL_DATA_UNAVAILABLE,
    HIKE_ALREADY_CANCELLED, HIKE_ALREADY_STARTED, NOT_DUE,
    // D3 bonus (hiking map): the chosen meeting point is too far from the trail.
    MEETING_POINT_TOO_FAR
}

class DomainRejection(val reason: DomainRejectionReason, message: String) : IllegalArgumentException(message)

internal fun requireDomain(condition: Boolean, reason: DomainRejectionReason, message: String) {
    if (!condition) throw DomainRejection(reason, message)
}

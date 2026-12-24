package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.SignUpCreateDto
import application.dtos.results.SignUpForHikeResult
import application.dtos.results.SignUpStatus
import application.usecases.SignUpForHike
import domain.hikes.HikeId
import domain.identity.Role
import domain.notifications.DeduplicationKey
import domain.notifications.MessageContent
import domain.notifications.NotificationType
import domain.notifications.NotificationsFacade
import domain.registrations.RegistrationsFacade
import java.time.Clock

class SignUpForHikeImpl(
    private val registrations: RegistrationsFacade,
    private val actors: AuthenticatedActorResolver,
    private val notifications: NotificationsFacade,
    private val clock: Clock
) : SignUpForHike {
    override fun signUpForHike(dto: SignUpCreateDto, actor: ActorContext): CommandResult<SignUpForHikeResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        if (Role.HIKER !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "A hiker account is required")
        }
        val id = input { HikeId(parseId(dto.hikeId)) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hike ID")

        return command {
            val now = clock.instant()
            val signUp = registrations.signUp(id, authenticated, now)
            val status = SignUpStatus.valueOf(signUp.status.name)
            val position = if (status == SignUpStatus.WAITLISTED) {
                registrations.waitlistPosition(id, signUp.id)
            } else null
            // Queue the confirmation or waitlist email only after the sign-up succeeded.
            if (position == null) {
                notifications.queue(NotificationType.SIGN_UP_CONFIRMED, signUp.hikerId, id, signUp.id,
                    MessageContent("Sign-up confirmed", "Your place on the hike is confirmed."),
                    DeduplicationKey("sign-up-confirmed:${signUp.id.value}"), now)
            } else {
                notifications.queue(NotificationType.WAITLISTED, signUp.hikerId, id, signUp.id,
                    MessageContent("Added to the waitlist", "The hike is full. You are number $position on the waitlist."),
                    DeduplicationKey("waitlisted:${signUp.id.value}"), now)
            }
            SignUpForHikeResult(signUp.id.value.toString(), status, position)
        }
    }
}

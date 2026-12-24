package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.SignUpCancelDto
import application.dtos.results.CancelSignUpResult
import application.dtos.results.HikeStatus
import application.dtos.results.SignUpStatus
import application.usecases.CancelSignUp
import domain.identity.Role
import domain.notifications.DeduplicationKey
import domain.notifications.MessageContent
import domain.notifications.NotificationType
import domain.notifications.NotificationsFacade
import domain.identity.SystemActor
import domain.registrations.RegistrationsFacade
import domain.registrations.SignUpId
import java.time.Clock

class CancelSignUpImpl(
    private val registrations: RegistrationsFacade,
    private val notifications: NotificationsFacade,
    private val actors: AuthenticatedActorResolver,
    private val promotionActor: SystemActor,
    private val clock: Clock
) : CancelSignUp {
    override fun cancelSignUp(dto: SignUpCancelDto, actor: ActorContext): CommandResult<CancelSignUpResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        if (Role.HIKER !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "A hiker account is required")
        }
        val id = input { SignUpId(parseId(dto.signUpId)) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid sign-up ID")

        return command {
            val now = clock.instant()
            val outcome = registrations.cancelWithOutcome(id, authenticated, promotionActor, now)
            outcome.promoted.forEach { event ->
                notifications.queue(NotificationType.PROMOTED, event.hikerId, event.hikeId, event.signUpId,
                    MessageContent("You have a place", "A place opened up and your waitlisted sign-up is now confirmed."),
                    DeduplicationKey("promoted:${event.signUpId.value}"), now)
            }
            outcome.removed.forEach { event ->
                notifications.queue(NotificationType.REMOVED_INELIGIBLE, event.hikerId, event.hikeId, event.signUpId,
                    MessageContent("Removed from the waitlist",
                        "You were no longer eligible when a place opened up, so your waitlist entry was removed."),
                    DeduplicationKey("removed-ineligible:${event.signUpId.value}"), now)
            }
            CancelSignUpResult(id.value.toString(), SignUpStatus.CANCELLED, HikeStatus.valueOf(outcome.hikeStatus.name))
        }
    }
}

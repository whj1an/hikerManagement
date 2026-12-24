package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.HikeCancelDto
import application.dtos.results.CancelHikeResult
import application.dtos.results.HikeStatus
import application.usecases.CancelHike
import domain.hikes.CancellationReason
import domain.hikes.HikeId
import domain.hikes.HikesFacade
import domain.notifications.DeduplicationKey
import domain.notifications.MessageContent
import domain.notifications.NotificationType
import domain.notifications.NotificationsFacade
import domain.registrations.RegistrationsFacade
import java.time.Clock

class CancelHikeImpl(
    private val hikes: HikesFacade,
    private val registrations: RegistrationsFacade,
    private val notifications: NotificationsFacade,
    private val actors: AuthenticatedActorResolver,
    private val clock: Clock
) : CancelHike {
    override fun cancelHike(dto: HikeCancelDto, actor: ActorContext): CommandResult<CancelHikeResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        val id = input { HikeId(parseId(dto.hikeId)) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hike ID")
        val reason = input { CancellationReason(dto.reason) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "A cancellation reason is required")

        return command {
            val now = clock.instant()
            // Only entries that were active before the cancellation get the email.
            val active = registrations.find(id)?.signUps?.filter { it.isActive() }.orEmpty()
            val count = hikes.cancel(id, reason, authenticated, now)
            active.forEach { entry ->
                notifications.queue(NotificationType.HIKE_CANCELLED, entry.hikerId, id, entry.id,
                    MessageContent("Hike cancelled", "Your hike was cancelled. Reason: ${reason.text}"),
                    DeduplicationKey("hike-cancelled:${id.value}:${entry.hikerId.value}"), now,
                    cancellationReason = reason.text)
            }
            CancelHikeResult(id.value.toString(), HikeStatus.CANCELLED, count)
        }
    }
}

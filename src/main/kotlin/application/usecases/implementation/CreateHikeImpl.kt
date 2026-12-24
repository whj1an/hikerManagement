package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.HikeCreateDto
import application.dtos.results.CreateHikeResult
import application.dtos.results.HikeStatus
import application.usecases.CreateHike
import domain.hikes.Capacity
import domain.hikes.HikesFacade
import domain.hikes.Schedule
import domain.identity.Role
import domain.trails.GeoPoint
import domain.trails.TrailId
import java.time.Clock

class CreateHikeImpl(
    private val hikes: HikesFacade,
    private val actors: AuthenticatedActorResolver,
    private val clock: Clock
) : CreateHike {
    override fun createHike(dto: HikeCreateDto, actor: ActorContext): CommandResult<CreateHikeResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        if (Role.HIKER !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "An organizer account is required")
        }
        if (dto.title.isBlank() || dto.description.isBlank()) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Title and description are required")
        }
        val trail = input { TrailId(dto.trailId) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid trail ID")
        val capacity = input { Capacity(dto.capacity) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Capacity must be positive")
        val schedule = input {
            Schedule(dto.startAt.toInstant(), dto.expectedDuration, dto.registrationDeadline.toInstant())
        } ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hike schedule")
        val meetingPoint = dto.meetingPoint?.let {
            input { GeoPoint(it.latitude, it.longitude) }
                ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid meeting point")
        }
        val now = clock.instant()
        if (schedule.registrationDeadline <= now) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "The registration deadline must be in the future")
        }

        return command {
            val hike = hikes.create(dto.title, dto.description, trail, schedule, capacity, authenticated, now, meetingPoint)
            CreateHikeResult(hike.id.value.toString(), HikeStatus.valueOf(hike.status.name))
        }
    }
}

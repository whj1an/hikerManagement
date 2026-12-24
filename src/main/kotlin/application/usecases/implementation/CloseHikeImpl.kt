package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.common.SystemContext
import application.dtos.results.CloseHikeResult
import application.dtos.results.HikeStatus
import application.usecases.CloseHike
import domain.common.ConcurrentUpdateException
import domain.hikes.HikeId
import domain.hikes.HikesFacade
import domain.identity.SystemActor
import java.time.Clock
import java.util.UUID

class CloseHikeImpl(
    private val hikes: HikesFacade,
    private val clock: Clock
) : CloseHike {
    override fun closeHike(hikeId: String, system: SystemContext): CommandResult<CloseHikeResult> {
        // The scheduler adapter supplies this context.
        if (system.jobId.isBlank()) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "A system job is required")
        }
        val id = try {
            HikeId(UUID.fromString(hikeId))
        } catch (_: IllegalArgumentException) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hike ID")
        }
        val now = clock.instant()
        val hike = hikes.find(id)
            ?: return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Hike not found")
        if (now < hike.schedule.registrationDeadline) {
            return CommandResult.Rejected(RejectionCode.NOT_DUE, "Closure not due")
        }
        val changed = try {
            hikes.close(id, SystemActor(system.jobId, "closeHike"), now)
        } catch (_: ConcurrentUpdateException) {
            return CommandResult.Rejected(RejectionCode.CONFLICT, "Hike version conflict")
        }
        val current = checkNotNull(hikes.find(id))
        val status = HikeStatus.valueOf(hikes.effectiveStatus(current, now).name)
        return CommandResult.Success(CloseHikeResult(id.value.toString(), status, changed))
    }
}

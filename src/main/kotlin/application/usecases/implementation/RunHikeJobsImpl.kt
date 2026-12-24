package application.usecases.implementation

import application.common.*
import application.usecases.*
import domain.hikes.Hike
import domain.hikes.HikeStatus
import domain.hikes.HikesFacade
import domain.identity.Role
import domain.notifications.ReminderPolicy
import java.time.Clock
import java.util.UUID

class RunHikeJobsImpl(
    private val hikes: HikesFacade,
    private val closeHike: CloseHike,
    private val sendReminder: SendHikeReminder,
    private val actors: AuthenticatedActorResolver,
    private val clock: Clock,
) : RunHikeJobs {
    private val reminderPolicy = ReminderPolicy()

    override fun closeDue(actor: ActorContext) = asAdministrator(actor, ::closeDue)
    override fun remindDue(actor: ActorContext) = asAdministrator(actor, ::remindDue)

    fun closeDue(): HikeJobResult {
        val now = clock.instant()
        val due = hikes.all().filter {
            (it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL) &&
                now >= it.schedule.registrationDeadline && now < it.schedule.startAt
        }
        return run(due, "close-hikes", closeHike::closeHike) { if (it.changed) 1 else 0 }
    }

    fun remindDue(): HikeJobResult {
        val now = clock.instant()
        val due = hikes.all().filter {
            it.status != HikeStatus.CANCELLED && reminderPolicy.isDue(it.schedule.startAt, now)
        }
        return run(due, "hike-reminders", sendReminder::sendHikeReminder) { it.queuedCount }
    }

    private fun asAdministrator(actor: ActorContext, run: () -> HikeJobResult): CommandResult<HikeJobResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        if (Role.ADMINISTRATOR !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "An administrator account is required")
        }
        return CommandResult.Success(run())
    }

    private fun <T> run(due: List<Hike>, job: String, command: (String, SystemContext) -> CommandResult<T>,
        count: (T) -> Int): HikeJobResult {
        val context = SystemContext("$job-${UUID.randomUUID()}")
        var changed = 0
        var rejected = 0
        for (hike in due) {
            when (val result = command(hike.id.value.toString(), context)) {
                is CommandResult.Success -> changed += count(result.value)
                is CommandResult.Rejected -> rejected++
            }
        }
        return HikeJobResult(due.size, changed, rejected)
    }
}

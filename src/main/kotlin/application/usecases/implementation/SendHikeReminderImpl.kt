package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.common.SystemContext
import application.dtos.results.SendHikeReminderResult
import application.services.WeatherService
import application.usecases.SendHikeReminder
import domain.common.ConcurrentUpdateException
import domain.hikes.HikeId
import domain.hikes.HikeStatus
import domain.hikes.HikesFacade
import domain.identity.SystemActor
import domain.notifications.MessageContent
import domain.notifications.NotificationsFacade
import domain.notifications.ReminderPolicy
import domain.notifications.WeatherWarning
import domain.trails.TrailsFacade
import java.time.Clock

class SendHikeReminderImpl(
    private val hikes: HikesFacade,
    private val trails: TrailsFacade,
    private val notifications: NotificationsFacade,
    private val weather: WeatherService,
    private val clock: Clock
) : SendHikeReminder {
    private val reminderPolicy = ReminderPolicy()

    override fun sendHikeReminder(hikeId: String, system: SystemContext): CommandResult<SendHikeReminderResult> {
        if (system.jobId.isBlank()) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "A system job is required")
        }
        val id = try {
            HikeId(parseId(hikeId))
        } catch (_: IllegalArgumentException) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hike ID")
        }

        val now = clock.instant()
        val hike = hikes.find(id)
            ?: return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Hike not found")
        val status = hikes.effectiveStatus(hike, now)
        if (status == HikeStatus.CANCELLED || status == HikeStatus.COMPLETED) {
            return CommandResult.Rejected(RejectionCode.HIKE_NOT_JOINABLE, "Hike cannot be reminded")
        }
        if (!reminderPolicy.isDue(hike.schedule.startAt, now)) {
            return CommandResult.Rejected(RejectionCode.NOT_DUE, "Reminder not due")
        }

        val trail = trails.find(hike.trailId)
            ?: return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Trail not found")
        val start = hike.schedule.startAt.atZone(reminderPolicy.zone)
        val date = start.toLocalDate()
        val point = trail.startingPoint
        val warning = weather.precipitationAt(point, date)?.let { WeatherWarning(it, date) }
        val body = buildString {
            appendLine("Date: $date")
            appendLine("Start time: ${start.toLocalTime()}")
            appendLine("Trail: ${trail.name}")
            append("Starting point: ${point.latitude}, ${point.longitude}")
            if (warning != null) {
                appendLine()
                append("Weather warning: ${warning.condition.name.lowercase()} is forecast.")
            }
        }
        val count = try {
            notifications.prepareReminder(
                id, SystemActor(system.jobId, "sendHikeReminder"), now, warning,
                MessageContent("Hike reminder: ${hike.title}", body)
            )
        } catch (_: ConcurrentUpdateException) {
            return CommandResult.Rejected(RejectionCode.CONFLICT, "Reminder version conflict")
        } catch (failure: IllegalArgumentException) {
            // The facade rechecks cancellation in its transaction.
            if (hikes.find(id)?.status != HikeStatus.CANCELLED) throw failure
            return CommandResult.Rejected(RejectionCode.HIKE_NOT_JOINABLE, "Hike cannot be reminded")
        }
        return CommandResult.Success(SendHikeReminderResult(id.value.toString(), count, count > 0 && warning != null))
    }
}

// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.common.SystemContext
import application.dtos.results.SendHikeReminderResult
import domain.hikes.CancellationReason
import domain.identity.SystemActor
import domain.notifications.DeliveryStatus
import domain.notifications.MessageContent
import domain.notifications.Notification
import domain.notifications.NotificationType
import domain.notifications.Precipitation
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SendHikeReminderSteps(private val world: World) {
    private val jobId = "reminder-01"
    private lateinit var startDate: LocalDate
    private var roster: MixedRoster? = null
    private var existingReminders = emptyList<Notification>()

    /** Makes the caller the trusted reminder job. */
    @Given("the caller is a trusted reminder job")
    fun trustedReminderJob() {
        // Every When step passes SystemContext(jobId), which only the trusted scheduler adapter creates.
    }

    /** Sets the local date on which the target hike starts. */
    @Given("the target non-cancelled hike starts on local date {string}")
    fun hikeStartsOn(date: String) {
        startDate = LocalDate.parse(date)
    }

    /** Changes the local date on which the target hike starts. */
    @Given("the target hike starts on local date {string} instead")
    fun hikeStartsInsteadOn(date: String) = hikeStartsOn(date)

    /** Creates the hike with two confirmed, one waitlisted and one cancelled sign-up. */
    @Given("the hike has two confirmed, one waitlisted and one cancelled sign-up")
    fun mixedSignUps() {
        // Built on first use, after the scenario has fixed the start date.
    }

    /** Makes the forecast predict the given precipitation. */
    @Given("the forecast at the trail starting point for the hike date predicts {string}")
    fun forecastPredicts(condition: String) {
        world.weather.predicted = Precipitation.valueOf(condition)
    }

    /** Makes the forecast predict no precipitation. */
    @Given("the forecast predicts neither rain nor snow")
    fun forecastClear() {
        world.weather.predicted = null
    }

    /** Makes the weather service unavailable. */
    @Given("the weather service is unavailable")
    fun weatherUnavailable() {
        world.weather.available = false
    }

    /** Queues reminders for both confirmed hikers before the command runs. */
    @Given("reminders for both confirmed hikers are already queued")
    fun remindersAlreadyQueued() {
        val id = hike().hikeId
        world.notificationsFacade.prepareReminder(id, SystemActor(jobId, "Hike reminders"),
            world.now().minus(Duration.ofMinutes(5)), null, MessageContent("Hike tomorrow", "Your hike starts tomorrow"))
        existingReminders = reminders()
        assertEquals(2, existingReminders.size)
    }

    /** Cancels the target hike. */
    @Given("the target hike is cancelled")
    fun targetHikeCancelled() {
        val mixed = hike()
        world.hikesFacade.cancel(mixed.hikeId, CancellationReason("Trail closed"), mixed.organizer.actor(),
            world.now().minus(Duration.ofMinutes(5)))
    }

    /** Calls sendHikeReminder for the target hike. */
    @When("sendHikeReminder is invoked for the target hike")
    fun sendReminderIsInvoked() {
        val id = hike().hikeId
        world.command { world.sendHikeReminder.sendHikeReminder(id.value.toString(), SystemContext(jobId)) }
    }

    /** Checks that exactly two reminders are queued, one per confirmed hiker. */
    @Then("two logical reminder emails are queued for confirmed hikers only")
    fun twoRemindersForConfirmedHikers() {
        val result = world.success<SendHikeReminderResult>()
        assertEquals(hike().hikeId.value.toString(), result.hikeId)
        assertEquals(2, result.queuedCount)
        assertEquals(hike().confirmed.map { it.hikerId }.toSet(), reminders().map { it.recipientId }.toSet())
        assertEquals(2, reminders().size)
    }

    /** Checks that each reminder has the date, start time, trail name and starting point. */
    @Then("each contains date, start time, trail and starting point")
    fun remindersContainDetails() {
        val trail = world.trail("Pine Trail")
        reminders().forEach { reminder ->
            val body = reminder.content.body
            listOf(startDate.toString(), "09:00", trail.name, trail.startingPoint.latitude.toString(),
                trail.startingPoint.longitude.toString()).forEach { expected ->
                assertTrue(body.contains(expected), "Reminder body does not contain $expected: $body")
            }
        }
    }

    /** Checks that each reminder warns about the given precipitation on the hike date. */
    @Then("each includes a {string} warning for the hike date")
    fun eachIncludesWarning(condition: String) {
        reminders().forEach {
            val warning = assertNotNull(it.weatherWarning)
            assertEquals(Precipitation.valueOf(condition), warning.condition)
            assertEquals(startDate, warning.forecastDate)
        }
    }

    /** Checks that no reminder has a weather warning. */
    @Then("no reminder includes a weather warning")
    fun noWarnings() {
        reminders().forEach { assertNull(it.weatherWarning) }
    }

    /** Checks the weatherWarningIncluded flag in the result. */
    @Then("weatherWarningIncluded is {word}")
    fun weatherWarningIncluded(value: String) {
        assertEquals(value.toBooleanStrict(), world.success<SendHikeReminderResult>().weatherWarningIncluded)
    }

    /** Checks that the result reports no queued reminders. */
    @Then("queuedCount is zero")
    fun queuedCountIsZero() {
        assertEquals(0, world.success<SendHikeReminderResult>().queuedCount)
    }

    /** Checks that the reminders queued earlier did not change. */
    @Then("the two existing logical reminders are unchanged")
    fun existingRemindersUnchanged() {
        assertEquals(existingReminders.map { it.id }, reminders().map { it.id })
        reminders().forEach { assertEquals(DeliveryStatus.PENDING, it.status) }
    }

    /** Checks that both reminders are stored for a later retry. */
    @Then("two reminder messages are stored for retry")
    fun remindersStoredForRetry() {
        assertEquals(2, reminders().size)
        reminders().forEach { assertTrue(it.status in setOf(DeliveryStatus.PENDING, DeliveryStatus.RETRYING)) }
    }

    /** The scenario hike with its mixed roster, created on first use. */
    private fun hike(): MixedRoster = roster ?: world.mixedRoster(world.localNineAm(startDate)).also { roster = it }

    /** Reminders queued for the scenario hike. */
    private fun reminders() = world.notifications(NotificationType.REMINDER).filter { it.hikeId == hike().hikeId }
}

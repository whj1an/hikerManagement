// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.HikeCancelDto
import application.dtos.results.CancelHikeResult
import domain.hikes.CancellationReason
import domain.hikes.HikeStatus
import domain.notifications.DeliveryStatus
import domain.notifications.NotificationType
import domain.registrations.SignUpStatus
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CancelHikeSteps(private val world: World) {
    private lateinit var mixed: MixedRoster
    private lateinit var callerFixture: HikerFixture

    /** Placeholder step; the next Given creates the hike and its roster. */
    @Given("the target hike exists and starts after server time")
    fun targetHikeStartsLater() {
        // Created with its roster in the next Background step.
    }

    /** Creates a hike in five days with two confirmed, one waitlisted and one cancelled sign-up. */
    @Given("the hike has two confirmed, one waitlisted and one previously cancelled sign-up")
    fun mixedSignUps() {
        mixed = world.mixedRoster(world.now().plus(Duration.ofDays(5)))
    }

    /** Makes the hike's organizer the caller. */
    @Given("the caller is the authenticated organizer of the target hike")
    fun callerIsOrganizer() {
        callerFixture = mixed.organizer
        world.caller = Caller.Member(mixed.organizer)
    }

    /** Makes an organizer of another hike the caller. */
    @Given("the caller is an authenticated organizer of a different hike")
    fun callerOrganizesAnotherHike() {
        val other = world.newHiker("Morgan Other")
        world.certify(other, TrailDifficulty.MOST_DIFFICULT, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31),
            world.now().minus(Duration.ofDays(2)))
        world.createHike(world.trailFor(TrailDifficulty.EASY), world.now().plus(Duration.ofDays(6)), organizer = other)
        callerFixture = other
        world.caller = Caller.Member(other)
    }

    /** Closes the hike and moves server time past the deadline. */
    @Given("the hike is closed")
    fun hikeIsClosed() {
        val deadline = world.hike(mixed.hikeId).schedule.registrationDeadline
        world.hikesFacade.close(mixed.hikeId, CLOSING_JOB, deadline)
        world.clock.current = deadline.plus(Duration.ofHours(1))
    }

    /** Moves server time to the hike start. */
    @Given("server time equals the hike start instant")
    fun serverTimeAtStart() {
        world.clock.current = world.hike(mixed.hikeId).schedule.startAt
    }

    /** Cancels the hike before the command runs. */
    @Given("the hike is already cancelled")
    fun hikeAlreadyCancelled() {
        world.hikesFacade.cancel(mixed.hikeId, CancellationReason("Earlier cancellation"), mixed.organizer.actor(),
            world.now().minus(Duration.ofMinutes(5)))
    }

    /** Calls cancelHike with the given reason. */
    @When("cancelHike is invoked with reason {string}")
    fun cancelHikeIsInvoked(reason: String) {
        val dto = HikeCancelDto(mixed.hikeId.value.toString(), reason)
        world.command { world.cancelHike.cancelHike(dto, world.requiredActorContext()) }
    }

    /** Checks that the hike is now cancelled. */
    @Then("the hike becomes cancelled")
    fun hikeBecomesCancelled() {
        val result = world.success<CancelHikeResult>()
        assertEquals(mixed.hikeId.value.toString(), result.hikeId)
        assertEquals("CANCELLED", result.status.name)
        assertEquals(HikeStatus.CANCELLED, world.hike(mixed.hikeId).status)
    }

    /** Checks that the confirmed and waitlisted sign-ups are cancelled. */
    @Then("the two confirmed and one waitlisted sign-ups become cancelled")
    fun activeSignUpsCancelled() {
        (mixed.confirmed + mixed.waitlisted).forEach {
            assertEquals(SignUpStatus.CANCELLED, world.signUpOf(it, mixed.hikeId).status)
        }
        assertTrue(world.roster(mixed.hikeId).signUps.none { it.isActive() })
    }

    /** Checks that the result counts three cancelled sign-ups. */
    @Then("cancelledSignUpCount is three")
    fun cancelledCountIsThree() {
        assertEquals(3, world.success<CancelHikeResult>().cancelledSignUpCount)
    }

    /** Checks that three emails with the reason are queued, one per affected hiker. */
    @Then("three emails containing {string} are queued")
    fun threeEmailsQueued(reason: String) {
        val emails = cancellationEmails()
        assertEquals((mixed.confirmed + mixed.waitlisted).map { it.hikerId }.toSet(), emails.map { it.recipientId }.toSet())
        assertEquals(3, emails.size)
        emails.forEach {
            assertEquals(reason, it.cancellationReason)
            assertTrue(it.content.body.contains(reason))
        }
    }

    /** Checks that the hiker who cancelled earlier gets no email. */
    @Then("no new email is queued for the previously cancelled sign-up")
    fun noEmailForCancelledSignUp() {
        assertTrue(cancellationEmails().none { it.recipientId == mixed.cancelled.hikerId })
    }

    /** Checks that the cancellation event records the caller, server time and reason. */
    @Then("the lifecycle event records the caller, time and reason {string}")
    fun lifecycleEventRecorded(reason: String) {
        val event = world.hike(mixed.hikeId).lifecycleEvents.last()
        assertEquals(HikeStatus.CANCELLED, event.toStatus)
        assertEquals(callerFixture.actorRef(), event.actor)
        assertEquals(world.now(), event.occurredAt)
        assertEquals(reason, event.reason?.text)
    }

    /** Checks that the three emails are waiting to be sent or retried. */
    @Then("three reason notifications are stored for retry")
    fun notificationsStoredForRetry() {
        val emails = cancellationEmails()
        assertEquals(3, emails.size)
        emails.forEach { assertTrue(it.status in setOf(DeliveryStatus.PENDING, DeliveryStatus.RETRYING)) }
    }

    /** Cancellation emails queued for the scenario hike. */
    private fun cancellationEmails() =
        world.notifications(NotificationType.HIKE_CANCELLED).filter { it.hikeId == mixed.hikeId }
}

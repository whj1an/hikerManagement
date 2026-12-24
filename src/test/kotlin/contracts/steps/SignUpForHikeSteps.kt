// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.SignUpCreateDto
import application.dtos.results.SignUpForHikeResult
import domain.hikers.MembershipStatus
import domain.hikers.SkillLevel
import domain.hikes.CancellationReason
import domain.hikes.HikeId
import domain.hikes.HikeStatus
import domain.notifications.DeliveryStatus
import domain.notifications.NotificationType
import domain.registrations.SignUp
import domain.registrations.SignUpStatus
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import application.dtos.results.SignUpStatus as SignUpStatusView

class SignUpForHikeSteps(private val world: World) {
    private lateinit var caller: HikerFixture
    private var difficulty = TrailDifficulty.MODERATE
    private var capacity = 2
    private var hikeId: HikeId? = null

    /** Makes a new active beginner hiker the caller. */
    @Given("the caller is an authenticated active beginner hiker")
    fun activeBeginnerCaller() = useCaller(world.newHiker("Bea Beginner", SkillLevel.BEGINNER))

    /** Makes a new active expert hiker the caller. */
    @Given("the caller is an active expert hiker")
    fun activeExpertCaller() = useCaller(world.newHiker("Eli Expert", SkillLevel.EXPERT))

    /** Uses a moderate hike whose registration deadline has not passed. */
    @Given("the selected moderate hike is before its registration deadline")
    fun moderateHikeBeforeDeadline() {
        difficulty = TrailDifficulty.MODERATE
    }

    /** Creates the hike, checking that the caller has no active sign-up on it. */
    @Given("the caller has no active sign-up for that hike")
    fun noActiveSignUp() {
        // The hike is built on first use, so it starts without a sign-up from the caller.
        hikeId?.let { assertNull(world.roster(it).activeSignUpOf(caller.hikerId)) }
    }

    /** Creates an open hike with two free places. */
    @Given("the hike is open with two remaining places")
    fun openWithTwoPlaces() {
        capacity = 2
        hike()
    }

    /** Creates a two-place hike and fills one place. */
    @Given("the hike is open with one remaining place")
    fun openWithOnePlace() {
        capacity = 2
        world.signUp(world.newHiker("Omar Other"), hike())
    }

    /** Creates a one-place hike with one confirmed and two waitlisted hikers. */
    @Given("the hike is full with two active waitlisted entries")
    fun fullWithTwoWaitlisted() {
        capacity = 1
        val id = hike()
        listOf("Ines Seated", "Jon Waiting", "Kim Waiting").forEach { world.signUp(world.newHiker(it), id) }
    }

    /** Sets the caller's membership to the given status. */
    @Given("the caller membership is {word}")
    fun callerMembership(status: String) {
        world.setMembership(caller, MembershipStatus.valueOf(status.uppercase()), world.now().minus(Duration.ofHours(1)))
    }

    /** Makes the selected hike difficult. */
    @Given("the selected hike difficulty is difficult")
    fun difficultHike() {
        difficulty = TrailDifficulty.DIFFICULT
    }

    /** Uses an easy hike that is open with a free place. */
    @Given("the selected hike is easy and open with a remaining place")
    fun easyOpenHike() {
        difficulty = TrailDifficulty.EASY
        capacity = 2
        hike()
    }

    /** Signs the caller up for the hike before the command runs. */
    @Given("the caller already has a confirmed sign-up for the selected hike")
    fun alreadyConfirmed() {
        world.signUp(caller, hike())
    }

    /** Puts the caller on the waitlist of the hike before the command runs. */
    @Given("the caller already has a waitlisted sign-up for the selected hike")
    fun alreadyWaitlisted() {
        capacity = 1
        val id = hike()
        world.signUp(world.newHiker("Pat Seated"), id)
        world.signUp(caller, id)
    }

    /** Moves server time to the deadline while the hike is still stored as open. */
    @Given("server time equals the deadline and the hike is still stored as open")
    fun serverTimeAtDeadline() {
        world.clock.current = world.hike(hike()).schedule.registrationDeadline
    }

    /** Cancels the selected hike. */
    @Given("the selected hike is cancelled")
    fun selectedHikeCancelled() {
        world.hikesFacade.cancel(hike(), CancellationReason("Flooded trail"), world.organizer().actor(),
            world.now().minus(Duration.ofHours(1)))
    }

    /** Calls signUpForHike for the selected hike. */
    @When("signUpForHike is invoked for the selected hike")
    fun signUpIsInvoked() {
        val id = hike()
        world.command { world.signUpForHike.signUpForHike(SignUpCreateDto(id.value.toString()), world.requiredActorContext()) }
    }

    /** Checks for one confirmed sign-up stamped with server time. */
    @Then("one confirmed sign-up with server timestamp is created")
    fun confirmedWithTimestamp() {
        assertEquals(world.now(), callerSignUp(SignUpStatusView.CONFIRMED).signedUpAt)
    }

    /** Checks for one confirmed sign-up. */
    @Then("one confirmed sign-up is created")
    fun confirmedCreated() {
        callerSignUp(SignUpStatusView.CONFIRMED)
    }

    /** Checks that the result has no waitlist position. */
    @Then("waitlistPosition is absent")
    fun waitlistPositionAbsent() {
        assertNull(world.success<SignUpForHikeResult>().waitlistPosition)
    }

    /** Checks that the hike is still open with one free place. */
    @Then("the hike remains open with one remaining place")
    fun remainsOpenWithOnePlace() {
        assertEquals(HikeStatus.OPEN, world.hike(hike()).status)
        assertEquals(1, world.roster(hike()).remainingPlaces())
    }

    /** Checks that a confirmation email to the caller is queued. */
    @Then("a confirmation email is queued")
    fun confirmationQueued() {
        val entry = callerSignUp(SignUpStatusView.CONFIRMED)
        val emails = world.notifications(NotificationType.SIGN_UP_CONFIRMED, caller)
        assertEquals(1, emails.size)
        assertEquals(entry.id, emails.single().signUpId)
    }

    /** Checks that the hike became full and the audit event records the caller and time. */
    @Then("the hike becomes full with a caller and timestamp audit event")
    fun becomesFullWithAudit() {
        val hike = world.hike(hike())
        assertEquals(HikeStatus.FULL, hike.status)
        val event = hike.lifecycleEvents.last()
        assertEquals(HikeStatus.FULL, event.toStatus)
        assertEquals(caller.actorRef(), event.actor)
        assertEquals(world.now(), event.occurredAt)
    }

    /** Checks for a waitlisted sign-up at position three. */
    @Then("a waitlisted sign-up with position three is created")
    fun waitlistedAtPositionThree() {
        val entry = callerSignUp(SignUpStatusView.WAITLISTED)
        assertEquals(3, world.success<SignUpForHikeResult>().waitlistPosition)
        assertEquals(3, world.roster(hike()).waitlistPosition(entry.id))
    }

    /** Checks that the number of confirmed seats did not change. */
    @Then("no confirmed seat is added")
    fun noConfirmedSeatAdded() {
        assertEquals(1, world.roster(hike()).confirmedCount())
    }

    /** Checks that a queued email tells the caller they are third on the waitlist. */
    @Then("an email containing waitlist position three is queued")
    fun waitlistEmailQueued() {
        val email = world.notifications(NotificationType.WAITLISTED, caller).single()
        assertTrue(email.content.body.contains("3"), "The waitlist email does not mention position 3")
    }

    /** Checks that the confirmation email is stored for a later retry. */
    @Then("the confirmation email is stored for retry")
    fun confirmationStoredForRetry() {
        val email = world.notifications(NotificationType.SIGN_UP_CONFIRMED, caller).single()
        assertTrue(email.status in setOf(DeliveryStatus.PENDING, DeliveryStatus.RETRYING))
    }

    /** Makes the given hiker the caller. */
    private fun useCaller(hiker: HikerFixture) {
        caller = hiker
        world.caller = Caller.Member(hiker)
    }

    /** The scenario hike, created on first use with the chosen difficulty and capacity. */
    private fun hike(): HikeId = hikeId ?: world.createHike(world.trailFor(difficulty),
        world.now().plus(Duration.ofDays(10)), capacity = capacity).also { hikeId = it }

    /** The caller's sign-up from the result, checked to have the expected status in the result and the roster. */
    private fun callerSignUp(expected: SignUpStatusView): SignUp {
        val result = world.success<SignUpForHikeResult>()
        assertEquals(expected, result.status)
        val entry = world.roster(hike()).signUps.single { it.id.value.toString() == result.signUpId }
        assertEquals(caller.hikerId, entry.hikerId)
        assertEquals(SignUpStatus.valueOf(expected.name), entry.status)
        return entry
    }
}

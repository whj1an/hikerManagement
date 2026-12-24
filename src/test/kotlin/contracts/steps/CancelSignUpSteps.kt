// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.SignUpCancelDto
import application.dtos.results.CancelSignUpResult
import domain.hikers.MembershipStatus
import domain.hikers.SkillLevel
import domain.hikes.HikeId
import domain.hikes.HikeStatus
import domain.identity.ActorKind
import domain.notifications.NotificationType
import domain.registrations.SignUpId
import domain.registrations.SignUpStatus
import domain.registrations.StatusChangeCause
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import application.dtos.results.HikeStatus as HikeStatusView
import application.dtos.results.SignUpStatus as SignUpStatusView

class CancelSignUpSteps(private val world: World) {
    private lateinit var caller: HikerFixture
    private var hikeId: HikeId? = null
    private var selected: SignUpId? = null
    private val named = mutableMapOf<String, HikerFixture>()
    private var laterWaitlisted: HikerFixture? = null

    /** Makes a new hiker the caller. */
    @Given("the caller is an authenticated hiker")
    fun authenticatedHiker() {
        caller = world.newHiker("Casey Caller", SkillLevel.BEGINNER)
        world.caller = Caller.Member(caller)
    }

    /** Placeholder step; the caller owns the sign-up by default. */
    @Given("the selected sign-up belongs to the caller")
    fun selectedBelongsToCaller() {
        // Default owner; the scenario Givens build the sign-up itself.
    }

    /** Placeholder step; hikes in this feature start in ten days with a deadline one day before. */
    @Given("the hike is before its registration deadline")
    fun hikeBeforeDeadline() {
        // Hikes in this feature start in ten days with a deadline one day before.
    }

    /** Selects the caller's confirmed sign-up on a hike with one place. */
    @Given("the selected sign-up is confirmed on a full hike")
    fun confirmedOnFullHike() {
        selected = world.signUp(caller, hike(capacity = 1))
    }

    /** Same set-up as a confirmed sign-up on a full hike; nobody is waitlisted. */
    @Given("the selected sign-up is confirmed on a full hike with no waitlist")
    fun confirmedOnFullHikeWithoutWaitlist() = confirmedOnFullHike()

    /** Fills the hike and adds the two named hikers to the waitlist in that order. */
    @Given("eligible hiker {string} joined the waitlist before eligible hiker {string}")
    fun twoHikersOnWaitlist(first: String, second: String) {
        listOf(first, second).forEach { label ->
            val hiker = world.newHiker("Hiker $label")
            named[label] = hiker
            world.signUp(hiker, hike())
        }
    }

    /** Selects the caller's waitlisted sign-up on a full hike. */
    @Given("the selected sign-up is waitlisted on a full hike")
    fun waitlistedOnFullHike() {
        val id = hike(capacity = 1)
        world.signUp(world.newHiker("Sam Seated"), id)
        selected = world.signUp(caller, id)
        laterWaitlisted = world.newHiker("Lee Later").also { world.signUp(it, id) }
    }

    /** Suspends the first waitlisted hiker. */
    @Given("the first waitlisted hiker is suspended")
    fun firstWaitlistedSuspended() {
        val hiker = world.newHiker("Hiker First")
        named["first"] = hiker
        world.signUp(hiker, hike())
        world.setMembership(hiker, MembershipStatus.SUSPENDED, world.setupTime(hike()))
    }

    /** Adds an active, skill-eligible hiker as the second waitlisted entry. */
    @Given("the second waitlisted hiker is active and skill-eligible")
    fun secondWaitlistedEligible() {
        val hiker = world.newHiker("Hiker Second")
        named["second"] = hiker
        world.signUp(hiker, hike())
    }

    /** Selects a sign-up owned by another hiker. */
    @Given("the selected sign-up belongs to a different hiker")
    fun belongsToDifferentHiker() {
        selected = world.signUp(world.newHiker("Robin Owner"), hike(capacity = 2))
    }

    /** Moves server time to the registration deadline. */
    @Given("server time equals the deadline")
    fun serverTimeEqualsDeadline() {
        selectedSignUp()
        world.clock.current = world.hike(hike()).schedule.registrationDeadline
    }

    /** Withdraws the selected sign-up before the command runs. */
    @Given("the selected sign-up is already cancelled")
    fun alreadyCancelled() {
        world.withdraw(caller, selectedSignUp(), world.setupTime(hike()))
    }

    /** Calls cancelSignUp for the selected sign-up. */
    @When("cancelSignUp is invoked for the selected sign-up")
    fun cancelSignUpIsInvoked() {
        val dto = SignUpCancelDto(selectedSignUp().value.toString())
        world.command { world.cancelSignUp.cancelSignUp(dto, world.requiredActorContext()) }
    }

    /** Checks that the selected sign-up is now cancelled. */
    @Then("the selected sign-up is cancelled")
    fun selectedIsCancelled() {
        val result = world.success<CancelSignUpResult>()
        assertEquals(selectedSignUp().value.toString(), result.signUpId)
        assertEquals(SignUpStatusView.CANCELLED, result.status)
        assertEquals(SignUpStatus.CANCELLED, world.roster(hike()).signUps.single { it.id == selected }.status)
    }

    /** Checks that the first named hiker was promoted and the second is still waitlisted. */
    @Then("hiker {string} is confirmed and hiker {string} remains waitlisted")
    fun firstConfirmedSecondWaiting(first: String, second: String) {
        assertEquals(SignUpStatus.CONFIRMED, world.signUpOf(named.getValue(first), hike()).status)
        assertEquals(SignUpStatus.WAITLISTED, world.signUpOf(named.getValue(second), hike()).status)
    }

    /** Checks that the hike is still full. */
    @Then("the hike remains full")
    fun hikeRemainsFull() {
        assertEquals(HikeStatus.FULL, world.hike(hike()).status)
        assertEquals(HikeStatusView.FULL, world.success<CancelSignUpResult>().hikeStatus)
    }

    /** Checks that a promotion email to the named hiker is queued. */
    @Then("a promotion email to hiker {string} is queued")
    fun promotionEmailQueued(label: String) {
        assertEquals(1, world.notifications(NotificationType.PROMOTED, named.getValue(label)).size)
    }

    /** Checks that the promotion audit records the system actor and the caller who triggered it. */
    @Then("the promotion audit records SYSTEM and the triggering caller")
    fun promotionAudit() {
        val change = world.signUpOf(named.getValue("A"), hike()).history.last()
        assertEquals(StatusChangeCause.PROMOTED, change.cause)
        assertEquals(ActorKind.SYSTEM, change.actor.kind)
        assertEquals(caller.actorRef(), change.triggeredBy)
        assertEquals(world.now(), change.at)
    }

    /** Checks that the hike is open again with one free place. */
    @Then("the hike becomes open with one remaining place")
    fun hikeBecomesOpen() {
        assertEquals(HikeStatus.OPEN, world.hike(hike()).status)
        assertEquals(1, world.roster(hike()).remainingPlaces())
        assertEquals(HikeStatusView.OPEN, world.success<CancelSignUpResult>().hikeStatus)
    }

    /** Checks that the status change records the caller and server time. */
    @Then("the transition records the caller and timestamp")
    fun transitionRecordsCaller() {
        val event = world.hike(hike()).lifecycleEvents.last()
        assertEquals(HikeStatus.OPEN, event.toStatus)
        assertEquals(caller.actorRef(), event.actor)
        assertEquals(world.now(), event.occurredAt)
    }

    /** Checks that confirmed seats and the full status did not change. */
    @Then("confirmed seats and hike full status remain unchanged")
    fun seatsAndStatusUnchanged() {
        assertEquals(1, world.roster(hike()).confirmedCount())
        assertEquals(HikeStatus.FULL, world.hike(hike()).status)
    }

    /** Checks that the remaining waitlist positions close the gap in FIFO order. */
    @Then("subsequent waitlist positions reflect the remaining FIFO order")
    fun waitlistPositionsShift() {
        val later = world.signUpOf(requireNotNull(laterWaitlisted), hike())
        assertEquals(1, world.roster(hike()).waitlistPosition(later.id))
    }

    /** Checks that the suspended hiker's entry is cancelled and an ineligibility notice is queued. */
    @Then("the first waitlisted entry is cancelled with an ineligibility notice queued")
    fun firstEntryRemovedAsIneligible() {
        val first = named.getValue("first")
        val entry = world.signUpOf(first, hike())
        assertEquals(SignUpStatus.CANCELLED, entry.status)
        assertEquals(StatusChangeCause.INELIGIBLE_AT_PROMOTION, entry.history.last().cause)
        assertEquals(1, world.notifications(NotificationType.REMOVED_INELIGIBLE, first).size)
    }

    /** Checks that the second waitlisted hiker is confirmed and a promotion notice is queued. */
    @Then("the second waitlisted entry is confirmed with a promotion notice queued")
    fun secondEntryPromoted() {
        val second = named.getValue("second")
        assertEquals(SignUpStatus.CONFIRMED, world.signUpOf(second, hike()).status)
        assertEquals(1, world.notifications(NotificationType.PROMOTED, second).size)
        assertTrue(world.notifications(NotificationType.PROMOTED, named.getValue("first")).isEmpty())
    }

    /** The scenario hike, created on first use with the given capacity. */
    private fun hike(capacity: Int = 2): HikeId = hikeId ?: world.createHike(world.trailFor(TrailDifficulty.EASY),
        world.now().plus(Duration.ofDays(10)), capacity = capacity).also { hikeId = it }

    /** Default selection: a confirmed sign-up of the caller on an open hike. */
    private fun selectedSignUp(): SignUpId = selected ?: world.signUp(caller, hike()).also { selected = it }
}

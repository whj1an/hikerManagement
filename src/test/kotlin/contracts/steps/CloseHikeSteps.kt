// SEG3102 Project. Haojian Wang, 300411829
// github username: whj1an

package contracts.steps

import application.common.SystemContext
import application.dtos.results.CloseHikeResult
import domain.hikes.CancellationReason
import domain.hikes.HikeId
import domain.hikes.HikeStatus
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.registrations.SignUpId
import domain.registrations.SignUpStatus
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloseHikeSteps(private val world: World) {
    private lateinit var jobId: String
    private var hikeId: HikeId? = null
    private var capacity = 3
    private var lifecycleBefore = 0
    private var signUpsBefore = emptyMap<SignUpId, SignUpStatus>()

    /** Remembers the job ID of the trusted system caller. */
    @Given("the caller is a trusted system job with job ID {string}")
    fun trustedSystemJob(id: String) {
        jobId = id
    }

    /** Placeholder step; the next Given creates the hike. */
    @Given("the target hike exists")
    fun targetHikeExists() {
        // Built by the scenario Givens below, so each one chooses capacity and sign-ups.
    }

    /** Signs one hiker up and moves server time to the deadline while the hike is open. */
    @Given("the hike is open and server time equals its deadline")
    fun openAtDeadline() {
        capacity = 3
        world.signUp(world.newHiker("Uri Confirmed"), hike())
        world.clock.current = deadline()
    }

    /** Fills the hike, adds a waitlisted hiker and moves server time past the deadline. */
    @Given("the hike is full and server time is after its deadline")
    fun fullAfterDeadline() {
        capacity = 1
        world.signUp(world.newHiker("Vic Confirmed"), hike())
        world.signUp(world.newHiker("Wes Waitlisted"), hike())
        world.clock.current = deadline().plus(Duration.ofHours(1))
    }

    /** Moves server time to one hour before the deadline. */
    @Given("server time is before the deadline")
    fun beforeDeadline() {
        world.clock.current = deadline().minus(Duration.ofHours(1))
    }

    /** Closes the hike and moves server time past the deadline. */
    @Given("the hike is already closed and the deadline has passed")
    fun alreadyClosed() {
        world.hikesFacade.close(hike(), CLOSING_JOB, deadline())
        world.clock.current = deadline().plus(Duration.ofHours(1))
    }

    /** Cancels the hike and moves server time past the deadline. */
    @Given("the hike is cancelled and the deadline has passed")
    fun cancelledAfterDeadline() {
        world.hikesFacade.cancel(hike(), CancellationReason("Storm warning"), world.organizer().actor(),
            deadline().minus(Duration.ofHours(1)))
        world.clock.current = deadline().plus(Duration.ofHours(1))
    }

    /** Moves server time past the end of the hike, so it counts as completed. */
    @Given("the hike is completed and the deadline has passed")
    fun completedAfterDeadline() {
        world.clock.current = world.hike(hike()).schedule.startAt.plus(Duration.ofHours(4))
    }

    /** Calls closeHike for the target hike, saving its lifecycle events and sign-ups first. */
    @When("closeHike is invoked for the target hike")
    fun closeHikeIsInvoked() {
        val id = hike()
        lifecycleBefore = world.hike(id).lifecycleEvents.size
        signUpsBefore = world.roster(id).signUps.associate { it.id to it.status }
        world.command { world.closeHike.closeHike(id.value.toString(), SystemContext(jobId)) }
    }

    /** Checks that the hike is now closed and the result reports a change. */
    @Then("the hike becomes closed and changed is true")
    fun becomesClosed() {
        val result = world.success<CloseHikeResult>()
        assertEquals(hike().value.toString(), result.hikeId)
        assertEquals("CLOSED", result.status.name)
        assertTrue(result.changed)
        assertEquals(HikeStatus.CLOSED, world.hike(hike()).status)
    }

    /** Checks that every sign-up kept its status. */
    @Then("its confirmed and waitlisted sign-ups are retained")
    fun signUpsRetained() {
        assertTrue(signUpsBefore.isNotEmpty())
        assertEquals(signUpsBefore, world.roster(hike()).signUps.associate { it.id to it.status })
    }

    /** Checks that the closing event records the system job and server time. */
    @Then("the transition audit records SYSTEM, job ID {string} and server time")
    fun transitionAudit(id: String) {
        val event = world.hike(hike()).lifecycleEvents.last()
        assertEquals(HikeStatus.CLOSED, event.toStatus)
        assertEquals(ActorRef(ActorKind.SYSTEM, jobId = id), event.actor)
        assertEquals(world.now(), event.occurredAt)
    }

    /** Checks the returned status and that nothing changed. */
    @Then("{string} status is returned with changed false")
    fun statusReturnedUnchanged(status: String) {
        val result = world.success<CloseHikeResult>()
        assertEquals(status, result.status.name)
        assertFalse(result.changed)
    }

    /** Checks that no lifecycle event was added. */
    @Then("no new lifecycle event is created")
    fun noNewLifecycleEvent() {
        assertEquals(lifecycleBefore, world.hike(hike()).lifecycleEvents.size)
    }

    /** The target hike, created on first use. */
    private fun hike(): HikeId = hikeId ?: world.createHike(world.trailFor(TrailDifficulty.MODERATE),
        world.now().plus(Duration.ofDays(3)), capacity = capacity).also { hikeId = it }

    /** Registration deadline of the target hike. */
    private fun deadline() = world.hike(hike()).schedule.registrationDeadline
}

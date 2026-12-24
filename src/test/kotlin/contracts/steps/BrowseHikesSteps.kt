// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.HikeSearchDto
import application.dtos.results.BrowseHikesResult
import application.dtos.results.HikeSummary
import domain.hikes.CancellationReason
import domain.hikes.Hike
import domain.hikes.HikeId
import domain.hikes.HikeStatus
import domain.hikers.SkillLevel
import domain.registrations.SkillEligibilityPolicy
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import application.dtos.queries.TrailDifficulty as DifficultyInput
import application.dtos.results.HikeStatus as HikeStatusView

class BrowseHikesSteps(private val world: World) {
    private val excluded = mutableListOf<HikeId>()
    private var filteredHike: HikeId? = null
    private var dueHike: HikeId? = null

    /** Stores open, full, closed, cancelled and completed hikes for browsing. */
    @Given("the local hike projection contains open, full, closed, cancelled and completed hikes")
    fun projectionContainsHikes() {
        val day = { d: Long -> world.localNineAm(world.today().plusDays(d)) }
        val pine = world.trailFor(TrailDifficulty.MODERATE)
        val cedar = world.trailFor(TrailDifficulty.EASY)
        val granite = world.trailFor(TrailDifficulty.DIFFICULT)
        // Open hikes; Pine on 2026-10-18 and Cedar on 2026-10-20 make the combined filter meaningful.
        world.createHike(pine, day(7), capacity = 3)
        world.createHike(cedar, day(9), capacity = 3)
        world.createHike(granite, day(11), capacity = 3)
        val full = world.createHike(pine, day(14), capacity = 1)
        world.signUp(world.newHiker("Fay Full"), full)
        val closed = world.createHike(cedar, day(1), deadline = day(-1))
        world.hikesFacade.close(closed, CLOSING_JOB, day(-1))
        val cancelled = world.createHike(pine, day(15))
        world.hikesFacade.cancel(cancelled, CancellationReason("Low water"), world.organizer().actor(),
            world.now().minus(Duration.ofHours(1)))
        val completed = world.createHike(cedar, day(-6), deadline = day(-7))
        world.hikesFacade.close(completed, CLOSING_JOB, day(-7))
        excluded += listOf(closed, cancelled, completed)
    }

    /** Creates an open hike on the given trail, date and difficulty for the filter test. */
    @Given("an open hike on {string} starts on local date {string} and has difficulty {string}")
    fun openHikeOn(trailName: String, date: String, difficulty: String) {
        val trail = world.trail(trailName, TrailDifficulty.valueOf(difficulty))
        filteredHike = world.createHike(trail, world.localNineAm(LocalDate.parse(date)), capacity = 3)
    }

    /** Makes a new beginner hiker the caller. */
    @Given("the caller is an authenticated beginner hiker")
    fun authenticatedBeginner() {
        world.caller = Caller.Member(world.newHiker("Bea Beginner", SkillLevel.BEGINNER))
    }

    /** Checks that open easy, moderate and difficult hikes are stored. */
    @Given("open easy, moderate and difficult hikes exist")
    fun openHikesOfEachDifficultyExist() {
        val difficulties = visible(setOf(HikeStatus.OPEN)).map { it.difficulty }.toSet()
        assertTrue(difficulties.containsAll(listOf(TrailDifficulty.EASY, TrailDifficulty.MODERATE, TrailDifficulty.DIFFICULT)))
    }

    /** Makes the stored NCC snapshot 30 days old, as when the NCC service is down. */
    @Given("the NCC service is unavailable")
    fun nccServiceUnavailable() {
        // The last stored snapshot is now stale; browsing must still use the stored projection (A08).
        world.publishTrails(world.now().minus(Duration.ofDays(30)))
    }

    /** Creates an open hike and moves server time to its deadline. */
    @Given("a hike is stored as open but server time equals its deadline")
    fun hikeStoredOpenAtDeadline() {
        val deadline = world.now().plus(Duration.ofDays(1))
        dueHike = world.createHike(world.trailFor(TrailDifficulty.MODERATE), deadline.plus(Duration.ofDays(1)), deadline)
        world.clock.current = deadline
    }

    /** Calls browseHikes with no filters. */
    @When("browseHikes is invoked with no filters")
    fun browseWithNoFilters() = browse(HikeSearchDto())

    /** Calls browseHikes with full hikes included. */
    @When("browseHikes is invoked with includeFull true")
    fun browseIncludingFull() = browse(HikeSearchDto(includeFull = true))

    /** Calls browseHikes limited to hikes that match the caller's skill. */
    @When("browseHikes is invoked with matchingSkillOnly true")
    fun browseMatchingSkill() = browse(HikeSearchDto(matchingSkillOnly = true))

    /** Calls browseHikes filtered by trail name. */
    @When("browseHikes is invoked with trailName {string}")
    fun browseByTrailName(trailName: String) = browse(HikeSearchDto(trailName = trailName))

    /** Calls browseHikes filtered by trail name, date and difficulty. */
    @When("browseHikes is invoked with trailName {string}, date {string} and difficulty {string}")
    fun browseWithAllFilters(trailName: String, date: String, difficulty: String) =
        browse(HikeSearchDto(trailName, LocalDate.parse(date), DifficultyInput.valueOf(difficulty)))

    /** Checks that exactly the open hikes before their deadlines are returned. */
    @Then("only open hikes before their deadlines are returned")
    fun onlyOpenHikesReturned() {
        assertEquals(ids(visible(setOf(HikeStatus.OPEN))), returnedIds())
    }

    /** Checks the order: start instant, then hike ID. */
    @Then("results are ordered by start instant ascending and hike ID for ties")
    fun resultsAreOrdered() {
        val hikes = returned()
        assertEquals(hikes.sortedWith(compareBy<HikeSummary>({ it.startAt.toInstant() }, { it.hikeId })), hikes)
    }

    /** Checks every field of each result against the stored hike. */
    @Then("each result includes hike information, organizer name and remaining places")
    fun resultsIncludeInformation() {
        assertTrue(returned().isNotEmpty())
        returned().forEach { summary ->
            val hike = world.hike(HikeId(UUID.fromString(summary.hikeId)))
            val trail = world.trailSpecs.values.single { it.id == hike.trailId }
            assertEquals(hike.title, summary.title)
            assertEquals(hike.description, summary.description)
            assertEquals(hike.trailId.value, summary.trailId)
            assertEquals(trail.name, summary.trailName)
            assertEquals(world.hikerRepository.findById(hike.organizerId)?.profile?.name, summary.organizerName)
            assertEquals(hike.schedule.startAt, summary.startAt.toInstant())
            assertEquals(hike.schedule.expectedDuration, summary.expectedDuration)
            assertEquals(hike.schedule.registrationDeadline, summary.registrationDeadline.toInstant())
            assertEquals(hike.capacity.places, summary.capacity)
            assertEquals(world.roster(hike.id).remainingPlaces(), summary.remainingSpots)
            assertEquals(hike.difficulty.name, summary.difficulty.name)
            assertEquals(hike.status.name, summary.status.name)
        }
    }

    /** Checks that no hiker email, phone or ID appears in the result. */
    @Then("no hiker profile, contact detail or waitlist identity is returned")
    fun noPersonalDataReturned() {
        val text = world.success<BrowseHikesResult>().toString()
        world.hikerRepository.all().forEach { hiker ->
            assertFalse(text.contains(hiker.email.value), "Email of ${hiker.profile.name} is exposed")
            assertFalse(text.contains(hiker.profile.phone), "Phone of ${hiker.profile.name} is exposed")
            assertFalse(text.contains(hiker.profile.emergencyContact.phone), "Emergency contact is exposed")
            assertFalse(text.contains(hiker.id.value.toString()), "Hiker identifier is exposed")
        }
    }

    /** Checks that exactly the open and full hikes before their deadlines are returned. */
    @Then("open and full hikes before their deadlines are returned")
    fun openAndFullHikesReturned() {
        assertEquals(ids(visible(setOf(HikeStatus.OPEN, HikeStatus.FULL))), returnedIds())
    }

    /** Checks that each full hike in the result has no free place. */
    @Then("each full hike has zero remaining places")
    fun fullHikesHaveNoPlaces() {
        val full = returned().filter { it.status == HikeStatusView.FULL }
        assertTrue(full.isNotEmpty(), "No full hike returned")
        full.forEach { assertEquals(0, it.remainingSpots) }
    }

    /** Checks that no closed, cancelled or completed hike is returned. */
    @Then("closed, cancelled and completed hikes are excluded")
    fun closedCancelledCompletedExcluded() {
        val returned = returnedIds()
        excluded.forEach { assertFalse(it.value.toString() in returned) }
    }

    /** Checks that only the hike created for the filter test is returned. */
    @Then("only open hikes matching all three filters are returned")
    fun onlyFilteredHikesReturned() {
        assertEquals(setOf(requireNotNull(filteredHike).value.toString()), returnedIds())
    }

    /** Checks that exactly the hikes a beginner may join are returned, each marked as matching. */
    @Then("easy and moderate hikes are returned with matchesSkill true")
    fun matchingHikesReturned() {
        val policy = SkillEligibilityPolicy()
        val expected = visible(setOf(HikeStatus.OPEN)).filter { policy.isEligible(SkillLevel.BEGINNER, it.difficulty) }
        assertEquals(ids(expected), returnedIds())
        returned().forEach { assertEquals(true, it.matchesSkill) }
    }

    /** Checks that no difficult or most difficult hike is returned. */
    @Then("difficult hikes are excluded")
    fun difficultHikesExcluded() {
        assertTrue(returned().none { it.difficulty.name in setOf("DIFFICULT", "MOST_DIFFICULT") })
    }

    /** Checks that no hike is returned. */
    @Then("the returned hike list is empty")
    fun returnedListIsEmpty() {
        assertTrue(returned().isEmpty())
    }

    /** Checks that the open hikes are still returned from stored data. */
    @Then("stored open hike information remains available")
    fun storedInformationAvailable() {
        val expected = ids(visible(setOf(HikeStatus.OPEN)))
        assertTrue(expected.isNotEmpty())
        assertEquals(expected, returnedIds())
    }

    /** Checks that the hike at its deadline is not returned. */
    @Then("that hike is excluded")
    fun thatHikeIsExcluded() {
        assertFalse(requireNotNull(dueHike).value.toString() in returnedIds())
    }

    /** Runs browseHikes with the given search and the caller's context. */
    private fun browse(dto: HikeSearchDto) {
        world.command { world.browseHikes.browseHikes(dto, world.actorContext()) }
    }

    /** Stored hikes with these statuses whose registration deadline has not been reached. */
    private fun visible(statuses: Set<HikeStatus>): List<Hike> = world.hikeRepository.findAll().filter {
        it.status in statuses && world.now() < it.schedule.registrationDeadline
    }

    /** IDs of the given hikes as strings. */
    private fun ids(hikes: List<Hike>) = hikes.map { it.id.value.toString() }.toSet()
    /** Hikes in the successful result. */
    private fun returned(): List<HikeSummary> = world.success<BrowseHikesResult>().hikes
    /** IDs of the returned hikes. */
    private fun returnedIds() = returned().map { it.hikeId }.toSet()
}

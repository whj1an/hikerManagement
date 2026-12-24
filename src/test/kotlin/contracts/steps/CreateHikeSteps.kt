// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.GeoPointDto
import application.dtos.queries.HikeCreateDto
import application.dtos.results.CreateHikeResult
import domain.hikes.Hike
import domain.hikes.HikeId
import domain.hikes.HikeStatus
import domain.trails.GeoPoint
import domain.trails.OpenSeason
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import application.dtos.results.HikeStatus as HikeStatusView

class CreateHikeSteps(private val world: World) {
    private lateinit var organizer: HikerFixture
    private lateinit var trail: TrailSpec
    private var level = TrailDifficulty.MODERATE
    private var issue = LocalDate.of(2026, 1, 1)
    private var expiry = LocalDate.of(2026, 12, 31)
    private lateinit var start: Instant
    private lateinit var deadline: Instant
    private var duration: Duration = Duration.ofHours(4)
    private var capacity = 12
    private var snapshotAge: Duration = Duration.ofHours(1)
    private var meetingPoint: GeoPointDto? = null

    /** Makes an approved organizer the caller. */
    @Given("the caller is an authenticated approved organizer")
    fun approvedOrganizer() {
        organizer = world.newHiker("Riley Leader")
        world.caller = Caller.Member(organizer)
    }

    /** Picks a moderate, year-round trail open to hiking for the proposal. */
    @Given("a fresh NCC snapshot contains a hiking-permitted regional moderate year-round trail")
    fun freshSnapshotWithTrail() {
        trail = world.trail("Pine Trail", TrailDifficulty.MODERATE, OpenSeason.YEAR_ROUND)
    }

    /** Gives the caller a moderate organizer certification valid over the given dates. */
    @Given("the caller has moderate organizer level and certification valid from {string} through {string}")
    fun moderateCertification(from: String, through: String) {
        level = TrailDifficulty.MODERATE
        issue = LocalDate.parse(from)
        expiry = LocalDate.parse(through)
        recordCertification()
    }

    /** Prepares a complete hike proposal with the given start and deadline. */
    @Given("the proposed hike has complete information, positive duration and capacity, start {string} and deadline {string}")
    fun proposedHike(startText: String, deadlineText: String) {
        start = OffsetDateTime.parse(startText).toInstant()
        deadline = OffsetDateTime.parse(deadlineText).toInstant()
    }

    /** Changes the caller's certificate expiry date. */
    @Given("the certificate expires on {string}")
    fun certificateExpiresOn(date: String) {
        expiry = LocalDate.parse(date)
        recordCertification()
    }

    /** Lowers the caller's organizer level to easy. */
    @Given("the caller has easy organizer level")
    fun easyOrganizerLevel() {
        level = TrailDifficulty.EASY
        recordCertification()
    }

    /** Makes a hiker without organizer approval the caller. */
    @Given("the caller is an authenticated hiker without organizer approval")
    fun hikerWithoutApproval() {
        world.caller = Caller.Member(world.newHiker("Nico Novice"))
    }

    /** Marks the selected trail as closed to hiking. */
    @Given("the selected NCC trail prohibits hiking")
    fun trailProhibitsHiking() {
        trail.hikingPermitted = false
    }

    /** Sets how old the stored NCC snapshot is when createHike runs. */
    @Given("the NCC service is unavailable and the stored snapshot is {int} days old")
    fun storedSnapshotAge(days: Int) {
        snapshotAge = Duration.ofDays(days.toLong())
    }

    /** Sets the deadline exactly 14 x 24 hours before the start. */
    @Given("the proposed deadline is exactly fourteen times twenty-four hours before start")
    fun deadlineAtFourteenDays() {
        deadline = start.minus(Duration.ofHours(14 * 24))
    }

    /** Sets the deadline one second earlier than 14 days before the start. */
    @Given("the proposed deadline is fourteen days and one second before start")
    fun deadlineTooEarly() {
        deadline = start.minus(Duration.ofHours(14 * 24).plusSeconds(1))
    }

    /** Sets the deadline equal to the start. */
    @Given("the proposed deadline equals the proposed start")
    fun deadlineEqualsStart() {
        deadline = start
    }

    /** Sets the deadline equal to the current server time. */
    @Given("the proposed deadline equals server time")
    fun deadlineEqualsServerTime() {
        deadline = world.now()
    }

    /** Sets the proposed capacity to zero. */
    @Given("the proposed capacity is zero")
    fun capacityZero() {
        capacity = 0
    }

    /** Sets the proposed duration to zero. */
    @Given("the proposed duration is zero")
    fun durationZero() {
        duration = Duration.ZERO
    }

    /** Makes the selected trail open in summer only. */
    @Given("the selected trail is summer-only")
    fun summerOnlyTrail() {
        trail.season = OpenSeason.SUMMER
    }

    /** Makes the selected trail open in winter only. */
    @Given("the selected trail is winter-only")
    fun winterOnlyTrail() {
        trail.season = OpenSeason.WINTER
    }

    /** Proposes a hike at 09:00 on the given local date, with a valid deadline and certification. */
    @Given("the proposed start local date is {string} with a valid future deadline and valid organizer certification")
    fun proposedStartLocalDate(date: String) {
        start = world.localNineAm(LocalDate.parse(date))
        deadline = start.minus(Duration.ofDays(1))
        expiry = LocalDate.of(2027, 12, 31)
        recordCertification()
    }

    /** D3 bonus (hiking map): a meeting point the given distance east of the trail's starting point. */
    @Given("the organizer chooses a meeting point {int} metres east of the trail starting point")
    fun meetingPointEast(metres: Int) {
        val start = trail.startingPoint
        val degrees = metres / (111_320.0 * Math.cos(Math.toRadians(start.latitude)))
        meetingPoint = GeoPointDto(start.latitude, start.longitude + degrees)
    }

    /** D3 bonus (hiking map): a meeting point with the given coordinates. */
    @Given("the organizer chooses a meeting point at latitude {double} and longitude {double}")
    fun meetingPointAt(latitude: Double, longitude: Double) {
        meetingPoint = GeoPointDto(latitude, longitude)
    }

    /** Calls createHike with the proposed hike. */
    @When("createHike is invoked with the proposed hike")
    fun createHikeIsInvoked() {
        world.publishTrails(world.now().minus(snapshotAge))
        val dto = HikeCreateDto("Autumn colours", "A guided club hike", trail.id.value, world.offset(start), duration,
            world.offset(deadline), capacity, meetingPoint)
        world.command { world.createHike.createHike(dto, world.requiredActorContext()) }
    }

    /** Checks that the result has a hike ID and OPEN status. */
    @Then("a unique hike identifier and open status are returned")
    fun identifierAndOpenStatus() {
        createdHike()
    }

    /** Checks that the hike is stored as open. */
    @Then("an open hike is created")
    fun anOpenHikeIsCreated() {
        assertEquals(HikeStatus.OPEN, createdHike().status)
    }

    /** Checks that the hike copies its difficulty from the NCC trail. */
    @Then("the stored difficulty is the NCC trail difficulty")
    fun storedDifficulty() {
        assertEquals(trail.difficulty, createdHike().difficulty)
    }

    /** Checks that the caller is stored as organizer. */
    @Then("the stored organizer is the authenticated caller")
    fun storedOrganizer() {
        assertEquals(organizer.hikerId, createdHike().organizerId)
    }

    /** Checks that the open lifecycle event records the caller and server time. */
    @Then("the open lifecycle event records the caller and server timestamp")
    fun openLifecycleEvent() {
        val event = createdHike().lifecycleEvents.single()
        assertEquals(HikeStatus.OPEN, event.toStatus)
        assertEquals(organizer.actorRef(), event.actor)
        assertEquals(world.now(), event.occurredAt)
    }

    /** D3 bonus (hiking map): the hike stores the point the organizer chose. */
    @Then("the stored meeting point is the chosen point")
    fun storedMeetingPointIsChosen() {
        val chosen = assertNotNull(meetingPoint)
        assertEquals(GeoPoint(chosen.latitude, chosen.longitude), createdHike().meetingPoint)
    }

    /** D3 bonus (hiking map): without a choice, the group meets at the trail's starting point. */
    @Then("the stored meeting point is the trail starting point")
    fun storedMeetingPointIsTrailStart() {
        assertEquals(trail.startingPoint, createdHike().meetingPoint)
    }

    /** Records the caller's certification with the level and dates chosen so far. */
    private fun recordCertification() {
        world.certify(organizer, level, issue, expiry, world.now())
    }

    /** The hike stored by the successful command, checked against the returned ID. */
    private fun createdHike(): Hike {
        val result = world.success<CreateHikeResult>()
        assertEquals(HikeStatusView.OPEN, result.status)
        val hike = assertNotNull(world.hikeRepository.findById(HikeId(UUID.fromString(result.hikeId))),
            "The returned hike identifier is not stored")
        assertEquals(1, world.hikeRepository.findAll().size)
        assertEquals(start, hike.schedule.startAt)
        assertEquals(deadline, hike.schedule.registrationDeadline)
        assertEquals(capacity, hike.capacity.places)
        return hike
    }
}

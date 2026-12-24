// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import domain.hikers.*
import domain.hikes.*
import domain.identity.*
import domain.notifications.Notification
import domain.notifications.NotificationType
import domain.registrations.HikeRoster
import domain.registrations.SignUpId
import domain.trails.*
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

/*
 * Test data builders. They set up state through the domain facades and the stubs only,
 * never through the use case under test, so a scenario fails only because of the command it checks.
 */

/** Hikers, accounts and the default organizer are created on this date, before any hike. */
val FIXTURE_TIME: Instant = Instant.parse("2026-01-15T17:00:00Z")
val FIXTURE_ACTOR = ActorRef(ActorKind.SYSTEM, jobId = "fixture-setup")
val PROMOTION_JOB = SystemActor("fixture-promotion", "Waitlist promotion")
val CLOSING_JOB = SystemActor("fixture-close", "Registration closing")

data class HikerFixture(val hikerId: HikerId, val accountId: AccountId, val name: String, val email: EmailAddress) {
    /** Identity the hiker acts with in domain calls, with the HIKER role. */
    fun actor() = AuthenticatedActor(accountId, hikerId, setOf(Role.HIKER))
    /** Account reference used to audit the hiker's changes. */
    fun actorRef() = ActorRef(ActorKind.USER, accountId = accountId)
}

data class AdminFixture(val accountId: AccountId) {
    /** Identity the administrator acts with in domain calls. */
    fun actor() = AuthenticatedActor(accountId, null, setOf(Role.ADMINISTRATOR))
    /** Account reference used to audit the administrator's changes. */
    fun actorRef() = ActorRef(ActorKind.USER, accountId = accountId)
}

class TrailSpec(val id: TrailId, val name: String, var difficulty: TrailDifficulty, var season: OpenSeason,
    var hikingPermitted: Boolean, val startingPoint: GeoPoint)

/** A hike whose roster holds two confirmed, one waitlisted and one cancelled sign-up. */
data class MixedRoster(val hikeId: HikeId, val organizer: HikerFixture, val confirmed: List<HikerFixture>,
    val waitlisted: HikerFixture, val cancelled: HikerFixture)

// ---- Time ----

/** Current server time. */
fun World.now(): Instant = clock.now()
/** Server local date. */
fun World.today(): LocalDate = now().atZone(zone).toLocalDate()
/** 09:00 server local time on the given date. */
fun World.localNineAm(date: LocalDate): Instant = date.atTime(9, 0).atZone(zone).toInstant()
/** The instant as an offset date-time in the server zone. */
fun World.offset(instant: Instant): OffsetDateTime = OffsetDateTime.ofInstant(instant, zone)
/** Server local date of the instant. */
fun World.localDateOf(instant: Instant): LocalDate = instant.atZone(zone).toLocalDate()

// ---- People ----

/** The administrator account, created on first use. */
fun World.admin(): AdminFixture = adminFixture ?: run {
    // A18: administrator accounts are created outside the use cases and have no hiker profile.
    val id = AccountId(UUID.randomUUID())
    accountRepository.save(UserAccount(id, EmailAddress.normalized("admin@example.test"), null,
        setOf(Role.ADMINISTRATOR), passwordHasher.hash("Admin#Pass2026", FIXTURE_TIME)))
    AdminFixture(id).also { adminFixture = it }
}

/** A complete profile with the given name and skill level. */
fun World.profile(name: String, skill: SkillLevel = SkillLevel.BEGINNER) = HikerProfile(name, "613-555-0100",
    LocalDate.of(1990, 1, 1), skill, PostalAddress("1 Rideau St, Ottawa"), EmergencyContact("Sam Contact", "613-555-0199"))

/** Registers a hiker through a fresh invitation and returns their IDs and email. */
fun World.newHiker(name: String, skill: SkillLevel = SkillLevel.EXPERT, email: String? = null): HikerFixture {
    val n = ++sequence
    val code = "FIXTURE-$n"
    invitationRepository.save(invitationFactory.create(code))
    val address = EmailAddress.normalized(email ?: "${name.lowercase().replace(' ', '.')}.$n@example.test")
    val hiker = hikersFacade.register(code, address, profile(name, skill), WaiverAcceptance(FIXTURE_TIME),
        passwordHasher.hash("Secret#$n", FIXTURE_TIME), localDateOf(FIXTURE_TIME), FIXTURE_ACTOR, FIXTURE_TIME)
    val account = requireNotNull(accountRepository.findByHikerId(hiker.id))
    return HikerFixture(hiker.id, account.id, name, address)
}

/** The stored hiker for the fixture. */
fun World.hiker(fixture: HikerFixture): Hiker = requireNotNull(hikerRepository.findById(fixture.hikerId))

/** Changes the hiker's membership as the administrator. */
fun World.setMembership(fixture: HikerFixture, status: MembershipStatus, at: Instant) =
    hikersFacade.changeMembership(fixture.hikerId, status, admin().actor(), at)

/** Records a leader certification for the hiker as the administrator. */
fun World.certify(fixture: HikerFixture, level: TrailDifficulty, issue: LocalDate, expiry: LocalDate, at: Instant,
    number: String = "CERT-${fixture.name.uppercase().replace(' ', '-')}") {
    val admin = admin()
    val certificate = LeaderCertification(number, issue, expiry, level, admin.actorRef(), at)
    hikersFacade.recordCertification(fixture.hikerId, certificate, localDateOf(at), admin.actor(), at)
}

/** Default hike leader: an expert certified for every difficulty from 2025 to 2028. */
fun World.organizer(): HikerFixture = organizerFixture ?: newHiker("Olivia Organizer").also {
    certify(it, TrailDifficulty.MOST_DIFFICULT, LocalDate.of(2025, 1, 1), LocalDate.of(2028, 12, 31), FIXTURE_TIME)
    organizerFixture = it
}

// ---- Trails ----

/** The trail spec with this name, created on first use. */
fun World.trail(name: String, difficulty: TrailDifficulty = TrailDifficulty.MODERATE,
    season: OpenSeason = OpenSeason.YEAR_ROUND): TrailSpec = trailSpecs.getOrPut(name) {
    val index = trailSpecs.size + 1
    TrailSpec(TrailId("NCC-%03d".format(index)), name, difficulty, season, true,
        GeoPoint("45.4%02d".format(index).toDouble(), -75.7))
}

/** The standard trail for each difficulty. */
fun World.trailFor(difficulty: TrailDifficulty): TrailSpec = when (difficulty) {
    TrailDifficulty.EASY -> trail("Cedar Loop", difficulty)
    TrailDifficulty.MODERATE -> trail("Pine Trail", difficulty)
    TrailDifficulty.DIFFICULT -> trail("Granite Ridge", difficulty)
    TrailDifficulty.MOST_DIFFICULT -> trail("Eagle Summit", difficulty)
}

/** Records a successful NCC import completed at [completedAt] and refreshes every known trail from it. */
fun World.publishTrails(completedAt: Instant) {
    val snapshot = importFactory.create(completedAt.minus(Duration.ofMinutes(5)))
    snapshot.succeed(trailSpecs.values.map { it.id }.toSet(), completedAt)
    snapshot.clearEvents()
    importRepository.save(snapshot)
    trailSpecs.values.forEach { spec ->
        val end = GeoPoint(spec.startingPoint.latitude + 0.01, spec.startingPoint.longitude)
        trailRepository.save(trailFactory.create(spec.id, spec.name, "Hiking trail", "Natural", spec.difficulty,
            spec.season, true, spec.hikingPermitted, true, true, snapshot.id,
            TrailLocation("Gatineau Park", "Sector ${spec.name.first()}"), RouteGeometry(listOf(spec.startingPoint, end)),
            spec.startingPoint))
    }
}

// ---- Hikes and sign-ups ----

/** Creates a hike through the domain facade, publishing trails just before it. */
fun World.createHike(trail: TrailSpec, start: Instant, deadline: Instant = start.minus(Duration.ofDays(1)),
    capacity: Int = 2, organizer: HikerFixture = organizer(),
    createdAt: Instant = minOf(now().minus(Duration.ofDays(1)), deadline.minus(Duration.ofDays(2)))): HikeId {
    publishTrails(createdAt.minus(Duration.ofHours(1)))
    // Title and description deliberately omit the trail name, so message checks cannot pass through the title.
    val number = hikeRepository.findAll().size + 1
    return hikesFacade.create("Club outing $number", "Guided club hike number $number", trail.id,
        Schedule(start, Duration.ofHours(3), deadline), Capacity(capacity), organizer.actor(), createdAt).id
}

/** The stored hike. */
fun World.hike(id: HikeId): Hike = requireNotNull(hikeRepository.findById(id))
/** The stored roster of the hike. */
fun World.roster(id: HikeId): HikeRoster = requireNotNull(rosterRepository.findByHikeId(id))

/** A time after creation and before the deadline at which set-up sign-ups happen. */
fun World.setupTime(id: HikeId): Instant {
    val created = hike(id).lifecycleEvents.first().occurredAt
    return created.plus(Duration.ofMinutes(10 + roster(id).signUps.size.toLong()))
}

/** Signs the hiker up through the domain facade. */
fun World.signUp(fixture: HikerFixture, id: HikeId, at: Instant = setupTime(id)): SignUpId =
    registrationsFacade.signUp(id, fixture.actor(), at).id

/** Withdraws the hiker's sign-up through the domain facade. */
fun World.withdraw(fixture: HikerFixture, signUpId: SignUpId, at: Instant) {
    registrationsFacade.cancel(signUpId, fixture.actor(), PROMOTION_JOB, at)
}

/** The hiker's latest sign-up on the hike. */
fun World.signUpOf(fixture: HikerFixture, id: HikeId) = roster(id).signUps.last { it.hikerId == fixture.hikerId }

/** Creates a hike with two confirmed, one waitlisted and one cancelled sign-up. */
fun World.mixedRoster(start: Instant, deadline: Instant = start.minus(Duration.ofDays(1))): MixedRoster {
    val organizer = organizer()
    val id = createHike(trail("Pine Trail"), start, deadline, capacity = 2, organizer = organizer)
    val confirmed = listOf(newHiker("Ava Confirmed"), newHiker("Ben Confirmed"))
    val waitlisted = newHiker("Cleo Waitlisted")
    val cancelled = newHiker("Dev Cancelled")
    confirmed.forEach { signUp(it, id) }
    signUp(waitlisted, id)
    val dropped = signUp(cancelled, id)
    withdraw(cancelled, dropped, setupTime(id))
    return MixedRoster(id, organizer, confirmed, waitlisted, cancelled)
}

// ---- Notifications ----

/** Queued notifications of a type, optionally for one recipient. */
fun World.notifications(type: NotificationType, recipient: HikerFixture? = null): List<Notification> =
    notificationRepository.all().filter { it.type == type && (recipient == null || it.recipientId == recipient.hikerId) }

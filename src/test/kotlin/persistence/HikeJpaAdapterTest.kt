// SEG3102 Project. Mark Chen, 300354734

package persistence

import adapters.factories.HikeFactoryAdapter
import adapters.factories.HikerFactoryAdapter
import adapters.repositories.HikeJpaAdapter
import adapters.repositories.HikerJpaAdapter
import adapters.transactions.SpringTransactionRunner
import domain.common.ConcurrentUpdateException
import domain.hikers.HikerId
import domain.hikes.*
import domain.identity.AccountId
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.trails.*
import infrastructure.jpa.dao.HikeJpaRepository
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.*

/**
 * Runs the Flyway migrations on PostgreSQL, validates the hike mapping against them
 * (ddl-auto=validate), and checks the hike adapters. Each save commits for real.
 * Skipped when Docker is not running, so `./gradlew test` still runs the contracts anywhere.
 */
@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(HikeJpaAdapter::class, HikeFactoryAdapter::class, HikerJpaAdapter::class, HikerFactoryAdapter::class,
    SpringTransactionRunner::class)
class HikeJpaAdapterTest {
    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }

    @Autowired lateinit var hikes: HikeJpaAdapter
    @Autowired lateinit var factory: HikeFactoryAdapter
    @Autowired lateinit var hikers: HikerJpaAdapter
    @Autowired lateinit var transactions: SpringTransactionRunner
    @Autowired lateinit var rows: HikeJpaRepository

    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
    private val organizerId = HikerId(UUID.fromString("00000000-0000-0000-0000-00000000b001"))
    private val organizerActor = ActorRef(ActorKind.USER, accountId = AccountId(UUID.randomUUID()))
    private val admin = ActorRef(ActorKind.USER, accountId = AccountId(UUID.fromString("00000000-0000-0000-0000-00000000a001")))
    private val system = ActorRef(ActorKind.SYSTEM, jobId = "close-hike")

    /** A fresh import, a usable year-round trail and the seeded certified organizer, as Create Hike needs. */
    private fun newHike(startIn: Duration = Duration.ofDays(10), deadlineBefore: Duration = Duration.ofDays(2)): Hike {
        val snapshot = TrailDataImport(TrailImportId(UUID.randomUUID()), now.minusSeconds(60))
        val trail = Trail(TrailId("ncc-test-${UUID.randomUUID()}"), "Test Trail", "Trail", "Gravel",
            TrailDifficulty.MODERATE, OpenSeason.YEAR_ROUND, parkingAvailable = true, hikingPermitted = true,
            inNationalCapitalRegion = true, listedInLatestImport = true, lastImportId = snapshot.id,
            location = TrailLocation("Gatineau Park", "Chelsea"),
            geometry = RouteGeometry(listOf(GeoPoint(45.5, -75.8), GeoPoint(45.51, -75.81))),
            startingPoint = GeoPoint(45.5, -75.8))
        snapshot.succeed(setOf(trail.id), now.minusSeconds(30))
        val organizer = assertNotNull(hikers.findById(organizerId), "Seed organizer (V90) is missing")
        val start = now.plus(startIn)
        return factory.create("Sunrise hike", "A moderate morning loop.",
            Schedule(start, Duration.ofHours(3), start.minus(deadlineBefore)), Capacity(12),
            trail, snapshot, SeasonPolicy(SeasonPolicyId(UUID.randomUUID())), organizer, organizerActor, now)
    }

    @Test
    fun `a saved hike reads back with the same state and no pending events`() {
        val hike = newHike()
        transactions.inTransaction { hikes.save(hike) }

        val stored = assertNotNull(hikes.findById(hike.id))
        assertEquals(hike.title, stored.title)
        assertEquals(hike.description, stored.description)
        assertEquals(hike.trailId, stored.trailId)
        assertEquals(organizerId, stored.organizerId)
        assertEquals(TrailDifficulty.MODERATE, stored.difficulty)
        assertEquals(hike.schedule, stored.schedule)
        assertEquals(hike.capacity, stored.capacity)
        assertEquals(HikeStatus.OPEN, stored.status)
        assertNull(stored.cancellationReason)
        assertEquals(hike.lifecycleEvents, stored.lifecycleEvents)
        assertEquals(0L, stored.version)
        assertTrue(stored.pendingEvents.isEmpty())
    }

    @Test
    fun `a cancellation stores the reason, appends to the history and increments the version`() {
        val hike = newHike()
        transactions.inTransaction { hikes.save(hike) }

        val loaded = assertNotNull(hikes.findById(hike.id))
        loaded.cancel(CancellationReason("Thunderstorm warning"), admin, now)
        transactions.inTransaction { hikes.save(loaded) }

        val stored = assertNotNull(hikes.findById(hike.id))
        assertEquals(HikeStatus.CANCELLED, stored.status)
        assertEquals("Thunderstorm warning", stored.cancellationReason?.text)
        assertEquals(listOf(null to HikeStatus.OPEN, HikeStatus.OPEN to HikeStatus.CANCELLED),
            stored.lifecycleEvents.map { it.fromStatus to it.toStatus })
        assertEquals(admin, stored.lifecycleEvents.last().actor)
        assertEquals(1L, stored.version)
    }

    @Test
    fun `several transitions keep the history in order with system actors`() {
        val hike = newHike()
        transactions.inTransaction { hikes.save(hike) }

        val full = assertNotNull(hikes.findById(hike.id))
        full.markFull(organizerActor, now)
        transactions.inTransaction { hikes.save(full) }
        val reopened = assertNotNull(hikes.findById(hike.id))
        reopened.reopen(system, now)
        transactions.inTransaction { hikes.save(reopened) }

        val stored = assertNotNull(hikes.findById(hike.id))
        assertEquals(listOf(HikeStatus.OPEN, HikeStatus.FULL, HikeStatus.OPEN), stored.lifecycleEvents.map { it.toStatus })
        assertEquals(system, stored.lifecycleEvents.last().actor)
        assertEquals(2L, stored.version)
    }

    @Test
    fun `saving a stale copy is rejected`() {
        val hike = newHike()
        transactions.inTransaction { hikes.save(hike) }
        val first = assertNotNull(hikes.findById(hike.id))
        val second = assertNotNull(hikes.findById(hike.id))

        first.cancel(CancellationReason("First"), admin, now)
        transactions.inTransaction { hikes.save(first) }
        second.markFull(organizerActor, now)

        assertFailsWith<ConcurrentUpdateException> { transactions.inTransaction { hikes.save(second) } }
        assertEquals(HikeStatus.CANCELLED, hikes.findById(hike.id)?.status)
    }

    @Test
    fun `a new hike saved with a non-zero version is rejected`() {
        assertFailsWith<ConcurrentUpdateException> { transactions.inTransaction { hikes.save(newHike(), 3) } }
    }

    @Test
    fun `findAll returns hikes ordered by start time`() {
        val later = newHike(startIn = Duration.ofDays(12))
        val sooner = newHike(startIn = Duration.ofDays(4))
        transactions.inTransaction { hikes.save(later); hikes.save(sooner) }

        val ids = hikes.findAll().map { it.id }
        assertTrue(ids.indexOf(sooner.id) in 0 until ids.indexOf(later.id))
    }

    @Test
    fun `a failure rolls back every save in the transaction`() {
        val hike = newHike()
        assertFails {
            transactions.inTransaction {
                hikes.save(hike)
                error("boom")
            }
        }
        assertFalse(rows.existsById(hike.id.value))
    }
}

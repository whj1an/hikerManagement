package persistence

import adapters.factories.*
import adapters.repositories.*
import adapters.services.NccTrailImportJob
import adapters.services.NccTrailSource
import adapters.transactions.SpringTransactionRunner
import com.sun.net.httpserver.HttpServer
import domain.common.ConcurrentUpdateException
import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.hikes.HikeId
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.notifications.*
import domain.registrations.SignUpId
import domain.trails.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.net.InetSocketAddress
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.*

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(NotificationJpaAdapter::class, ReminderBatchJpaAdapter::class, TrailJpaAdapter::class,
    TrailDataImportJpaAdapter::class, SeasonPolicyJpaAdapter::class, SpringTransactionRunner::class)
class MemberFivePersistenceTest {
    companion object {
        @JvmStatic
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }

    @Autowired lateinit var notifications: NotificationJpaAdapter
    @Autowired lateinit var batches: ReminderBatchJpaAdapter
    @Autowired lateinit var imports: TrailDataImportJpaAdapter
    @Autowired lateinit var trails: TrailJpaAdapter
    @Autowired lateinit var seasons: SeasonPolicyJpaAdapter
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var transactions: SpringTransactionRunner
    private val now = Instant.parse("2026-12-06T17:00:00Z")
    private val date = LocalDate.parse("2026-12-07")

    @Test
    fun `outbox persists due state and attempts and enforces unique reminders and batches`() {
        val hike = HikeId(UUID.randomUUID())
        val hiker = HikerId(UUID.randomUUID())
        val key = DeduplicationKey.reminder(hike, hiker)
        fun notification() = NotificationFactoryAdapter().create(
            NotificationType.REMINDER, hiker, hike, SignUpId(UUID.randomUUID()),
            Recipient(EmailAddress.normalized("person@example.test")), MessageContent("Reminder", "Snow expected"),
            key, now, WeatherWarning(Precipitation.SNOW, date)
        )
        val first = notification()
        val batchFactory = ReminderBatchFactoryAdapter()
        val actor = ActorRef(ActorKind.SYSTEM, jobId = "reminders")
        val batch = batchFactory.create(hike, date, actor, now, true, setOf(first.id))
        transactions.inTransaction {
            notifications.save(first)
            batches.save(batch)
        }
        assertFailsWith<ConcurrentUpdateException> { notifications.save(notification()) }
        assertFailsWith<ConcurrentUpdateException> {
            batches.save(batchFactory.create(hike, date, actor, now, true, emptySet()))
        }
        val storedBatch = assertNotNull(batches.findByHike(hike, date))
        assertEquals(setOf(first.id), storedBatch.notificationIds)
        assertEquals(actor, storedBatch.runBy)
        assertTrue(storedBatch.pendingEvents.isEmpty())

        val pending = assertNotNull(notifications.findByKey(key))
        assertEquals(first.weatherWarning, pending.weatherWarning)
        assertTrue(pending.pendingEvents.isEmpty())
        assertTrue(notifications.findDue(now).any { it.id == first.id })
        pending.recordAttempt(false, "SMTP_UNAVAILABLE", now)
        notifications.save(pending)
        val retrying = assertNotNull(notifications.findById(first.id))
        assertEquals(1L, retrying.version)
        assertEquals(DeliveryStatus.RETRYING, retrying.status)
        assertEquals(listOf(DeliveryAttempt(now, false, "SMTP_UNAVAILABLE")), retrying.attempts)
        assertTrue(retrying.pendingEvents.isEmpty())
        assertFalse(notifications.findDue(now).any { it.id == first.id })
        assertTrue(notifications.findDue(now.plusSeconds(300)).any { it.id == first.id })
        assertFailsWith<ConcurrentUpdateException> { notifications.save(pending) }
    }

    @Test
    fun `NCC refresh keeps the last complete snapshot through an outage and retains unlisted trails`() {
        val response = AtomicReference(validPayload(801))
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/query") { exchange ->
            exchange.use {
                val bytes = response.get().toByteArray()
                it.sendResponseHeaders(200, bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
        server.start()
        try {
            val job = NccTrailImportJob(NccTrailSource("http://127.0.0.1:${server.address.port}/query"),
                trails, imports, TrailFactoryAdapter(), TrailDataImportFactoryAdapter(), transactions, jdbc)
            val trailId = TrailId("ncc-801")
            job.refresh()
            val first = assertNotNull(imports.latestSuccessful())
            assertEquals(setOf(trailId), first.trailIds)
            assertTrue(first.pendingEvents.isEmpty())
            val trail = assertNotNull(trails.findById(trailId))
            assertEquals(GeoPoint(45.4, -75.7), trail.startingPoint)
            assertTrue(trail.isUsableForHiking())
            assertTrue(seasons.current().isOpen(OpenSeason.WINTER, date))

            response.set("""{"error":{"message":"provider unavailable"}}""")
            job.refresh()
            assertEquals(first.id, imports.latestSuccessful()?.id)
            assertEquals(true, trails.findById(trailId)?.listedInLatestImport)

            response.set(validPayload(802))
            job.refresh()
            assertEquals(setOf(TrailId("ncc-802")), imports.latestSuccessful()?.trailIds)
            assertEquals(false, trails.findById(trailId)?.listedInLatestImport)
            assertEquals(1L, trails.findById(trailId)?.version)
        } finally {
            server.stop(0)
        }
    }

    private fun validPayload(id: Int) = """{"features":[{"attributes":{"OBJECTID":$id,"TRAIL_NAME":"NCC test trail",
        "PORTFOLIO":"Gatineau Park / Parc de la Gatineau","TRAIL_TYPE":7,"DIFFICULTY":"Easy / Facile",
        "SEASON":"Winter / Hiver","PARKING":"Y","SURFACE":"Soil / Sol","SECTOR":"North"},
        "geometry":{"paths":[[[-75.7,45.4],[-75.8,45.5]]]}}]}"""
}

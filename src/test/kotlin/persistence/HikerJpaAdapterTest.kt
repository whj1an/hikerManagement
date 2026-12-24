// SEG3102 Project. Haojian Wang, 300411829

package persistence

import adapters.factories.HikerFactoryAdapter
import adapters.repositories.HikerJpaAdapter
import adapters.repositories.InvitationJpaAdapter
import adapters.transactions.SpringTransactionRunner
import domain.common.ConcurrentUpdateException
import domain.hikers.*
import domain.identity.AccountId
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.trails.TrailDifficulty
import infrastructure.jpa.dao.HikerJpaRepository
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.*

/**
 * Runs the Flyway migrations on PostgreSQL, validates the JPA mapping against them
 * (ddl-auto=validate), and checks the hiker adapters. Each save commits for real.
 * Skipped when Docker is not running, so `./gradlew test` still runs the contracts anywhere.
 */
@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(HikerJpaAdapter::class, InvitationJpaAdapter::class, HikerFactoryAdapter::class, SpringTransactionRunner::class)
class HikerJpaAdapterTest {
    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }

    @Autowired lateinit var hikers: HikerJpaAdapter
    @Autowired lateinit var invitations: InvitationJpaAdapter
    @Autowired lateinit var factory: HikerFactoryAdapter
    @Autowired lateinit var transactions: SpringTransactionRunner
    @Autowired lateinit var rows: HikerJpaRepository

    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
    private val today = LocalDate.of(2026, 12, 2)
    private val system = ActorRef(ActorKind.SYSTEM, jobId = "hiker-registration")
    private val admin = ActorRef(ActorKind.USER, accountId = AccountId(UUID.fromString("00000000-0000-0000-0000-00000000a001")))

    private fun newHiker(email: String = "new-${UUID.randomUUID()}@cairn.test") = factory.create(
        EmailAddress.normalized(email),
        HikerProfile("Test Hiker", "613-555-9999", LocalDate.of(1990, 1, 1), SkillLevel.ADVANCED,
            PostalAddress("1 Test St, Ottawa"), EmergencyContact("Contact", "613-555-0000")),
        WaiverAcceptance(now), today, system, now)

    @Test
    fun `seed data is loaded by Flyway`() {
        val organizer = assertNotNull(hikers.findByEmail(EmailAddress.normalized("organizer@cairn.test")))
        assertTrue(organizer.canLead(TrailDifficulty.MOST_DIFFICULT, today))
        assertEquals(InvitationStatus.UNUSED, invitations.findByCode("CAIRN-2026-A1")?.status)
        assertEquals(InvitationStatus.USED, invitations.findByCode("CAIRN-SEED-002")?.status)
    }

    @Test
    fun `a saved hiker reads back with the same state and no pending events`() {
        val hiker = newHiker()
        transactions.inTransaction { hikers.save(hiker) }

        val stored = assertNotNull(hikers.findById(hiker.id))
        assertEquals(hiker.email, stored.email)
        assertEquals(hiker.profile, stored.profile)
        assertEquals(hiker.waiver, stored.waiver)
        assertEquals(hiker.membership, stored.membership)
        assertNull(stored.certification)
        assertEquals(0L, stored.version)
        assertTrue(stored.pendingEvents.isEmpty())
    }

    @Test
    fun `an update keeps the certification and increments the version`() {
        val hiker = newHiker()
        transactions.inTransaction { hikers.save(hiker) }

        val loaded = assertNotNull(hikers.findById(hiker.id))
        val cert = LeaderCertification("LC-T-1", today, today.plusYears(1), TrailDifficulty.DIFFICULT, admin, now)
        loaded.recordCertification(cert, today, admin, now)
        transactions.inTransaction { hikers.save(loaded) }

        val stored = assertNotNull(hikers.findById(hiker.id))
        assertEquals(cert, stored.certification)
        assertEquals(admin, stored.lastUpdatedBy)
        assertEquals(1L, stored.version)
    }

    @Test
    fun `saving a stale copy is rejected`() {
        val hiker = newHiker()
        transactions.inTransaction { hikers.save(hiker) }
        val first = assertNotNull(hikers.findById(hiker.id))
        val second = assertNotNull(hikers.findById(hiker.id))

        first.changeMembership(MembershipStatus.SUSPENDED, admin, now)
        transactions.inTransaction { hikers.save(first) }
        second.changeMembership(MembershipStatus.EXPIRED, admin, now)

        assertFailsWith<ConcurrentUpdateException> { transactions.inTransaction { hikers.save(second) } }
        assertEquals(MembershipStatus.SUSPENDED, hikers.findById(hiker.id)?.membership?.status)
    }

    @Test
    fun `an email used by another hiker is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            transactions.inTransaction { hikers.save(newHiker("hiker@cairn.test")) }
        }
    }

    @Test
    fun `a failure rolls back every save in the transaction`() {
        val hiker = newHiker()
        assertFails {
            transactions.inTransaction {
                hikers.save(hiker)
                error("boom")
            }
        }
        assertFalse(rows.existsById(hiker.id.value))
    }

    @Test
    fun `a consumed invitation is stored as used`() {
        val hiker = newHiker()
        val invitation = assertNotNull(invitations.findByCode("CAIRN-2026-E5"))
        invitation.consume(hiker.id, now)
        transactions.inTransaction { invitations.save(invitation) }

        val stored = assertNotNull(invitations.findByCode("CAIRN-2026-E5"))
        assertEquals(hiker.id, stored.consumedBy)
        assertEquals(InvitationStatus.USED, stored.status)
    }
}

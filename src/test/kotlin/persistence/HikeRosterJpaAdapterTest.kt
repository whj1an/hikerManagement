package persistence

import adapters.factories.HikeRosterFactoryAdapter
import adapters.repositories.HikeRosterJpaAdapter
import domain.common.ConcurrentUpdateException
import domain.hikers.HikerId
import domain.hikers.MembershipStatus
import domain.hikers.SkillLevel
import domain.hikes.Capacity
import domain.hikes.HikeId
import domain.identity.AccountId
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.identity.SystemActor
import domain.registrations.AdmissionFacts
import domain.registrations.SignUpStatus
import domain.trails.TrailDifficulty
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
import java.time.Instant
import java.util.UUID
import kotlin.test.*

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(HikeRosterJpaAdapter::class)
class HikeRosterJpaAdapterTest {
    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }

    @Autowired lateinit var rosters: HikeRosterJpaAdapter

    @Test
    fun `roster preserves waitlist order and promotion audit and rejects stale child changes`() {
        val factory = HikeRosterFactoryAdapter()
        val roster = factory.create(HikeId(UUID.randomUUID()), Capacity(1))
        val actor = ActorRef(ActorKind.USER, AccountId(UUID.randomUUID()))
        val promotion = SystemActor("test-promotion", "promoteWaitlist")
        val now = Instant.parse("2026-12-01T15:00:00Z")
        val facts = AdmissionFacts(MembershipStatus.ACTIVE, SkillLevel.BEGINNER, TrailDifficulty.EASY)

        rosters.save(roster)
        val stored = assertNotNull(rosters.findByHikeId(roster.hikeId))
        val confirmed = stored.signUp(factory.nextId(), HikerId(UUID.randomUUID()), facts, actor, now)
        val waiting = stored.signUp(factory.nextId(), HikerId(UUID.randomUUID()), facts, actor, now)
        rosters.save(stored)

        val current = assertNotNull(rosters.findBySignUpId(waiting))
        val stale = assertNotNull(rosters.findByHikeId(roster.hikeId))
        assertEquals(1, current.waitlistPosition(waiting))
        assertEquals(3L, current.nextSequence)
        assertTrue(current.pendingEvents.isEmpty())
        current.cancel(confirmed, actor, promotion, now.plusSeconds(60)) { true }
        rosters.save(current)

        val updated = assertNotNull(rosters.findBySignUpId(confirmed))
        assertEquals(SignUpStatus.CANCELLED, updated.signUps[0].status)
        assertEquals(SignUpStatus.CONFIRMED, updated.signUps[1].status)
        assertEquals(promotion.toActorRef(), updated.signUps[1].history.last().actor)
        assertEquals(actor, updated.signUps[1].history.last().triggeredBy)
        assertEquals(current.version + 1, updated.version)
        stale.cancel(waiting, actor, promotion, now.plusSeconds(60)) { true }
        assertFailsWith<ConcurrentUpdateException> { rosters.save(stale) }
    }
}

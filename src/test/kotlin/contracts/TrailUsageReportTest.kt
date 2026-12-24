package contracts

import application.common.ActorContext
import application.common.CommandResult
import application.common.RejectionCode
import application.common.Role
import application.usecases.implementation.GenerateTrailUsageReportImpl
import contracts.steps.*
import domain.reports.ReportsFacade
import org.junit.jupiter.api.Test
import kotlin.test.*

class TrailUsageReportTest {
    @Test
    fun `only an administrator gets counts for the requested trail and inclusive local dates`() {
        val world = World()
        val admin = world.admin()
        val hiker = world.newHiker("Report Hiker")
        val actor = ActorContext(admin.accountId.value.toString(), emptySet())
        val command = GenerateTrailUsageReportImpl(
            { context -> when (context.userId) {
                admin.accountId.value.toString() -> admin.actor()
                hiker.accountId.value.toString() -> hiker.actor()
                else -> null
            } },
            world.trailsFacade, ReportsFacade(world.hikeRepository, world.rosterRepository)
        )
        val trail = world.trail("Test Pathway")
        val date = world.today().plusDays(4)
        val firstHike = world.createHike(trail, world.localNineAm(date))
        world.createHike(trail, world.localNineAm(date.plusDays(1)))
        world.createHike(world.trail("Other Trail"), world.localNineAm(date))
        world.registrationsFacade.signUp(firstHike, hiker.actor(), world.now())
        val report = assertIs<CommandResult.Success<*>>(command.generate(trail.id.value, date, date, actor)).value
        val result = assertIs<application.usecases.TrailUsageReportResult>(report)
        assertEquals(1, result.hikeCount)
        assertEquals(1, result.participantCount)
        assertEquals(0, result.cancelledHikeCount)
        val forged = ActorContext(hiker.accountId.value.toString(), setOf(Role.ADMINISTRATOR))
        assertEquals(RejectionCode.FORBIDDEN,
            assertIs<CommandResult.Rejected>(command.generate(trail.id.value, date, date, forged)).code)
        assertEquals(RejectionCode.INVALID_INPUT,
            assertIs<CommandResult.Rejected>(command.generate(trail.id.value, date, date.minusDays(1), actor)).code)
    }
}

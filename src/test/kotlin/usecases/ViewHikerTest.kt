// SEG3102 Project. Haojian Wang, 300411829

package usecases

import application.common.ActorContext
import application.common.CommandResult
import application.common.RejectionCode
import application.common.Role
import application.dtos.queries.MembershipStatus
import application.dtos.queries.TrailDifficulty
import application.dtos.results.CertificationDetails
import application.dtos.results.HikerDetails
import application.usecases.implementation.ViewHikerImpl
import contracts.steps.FIXTURE_TIME
import contracts.steps.World
import contracts.steps.admin
import contracts.steps.certify
import contracts.steps.newHiker
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import domain.trails.TrailDifficulty as DomainDifficulty

// Tests ViewHiker with the D2 test stubs (no database).
class ViewHikerTest {
    val world = World()
    val viewHiker = ViewHikerImpl(world.hikersFacade, world.actorResolver)

    fun signedInAsHiker(hikerId: UUID): ActorContext {
        return ActorContext(hikerId.toString(), setOf(Role.HIKER))
    }

    fun signedInAsAdmin(): ActorContext {
        return ActorContext(world.admin().accountId.value.toString(), setOf(Role.ADMINISTRATOR))
    }

    @Test
    fun `a hiker can see their own profile`() {
        val hannah = world.newHiker("Hannah Hiker")

        val result = viewHiker.viewHiker(hannah.hikerId.value.toString(), signedInAsHiker(hannah.hikerId.value))

        val details = assertIs<CommandResult.Success<HikerDetails>>(result).value
        assertEquals(hannah.email.value, details.email)
        assertEquals("Hannah Hiker", details.name)
        assertEquals(MembershipStatus.ACTIVE, details.membershipStatus)
        assertNull(details.certification)
    }

    @Test
    fun `a hiker cannot see another hiker's profile`() {
        val hannah = world.newHiker("Hannah Hiker")
        val other = world.newHiker("Other Hiker")

        val result = viewHiker.viewHiker(hannah.hikerId.value.toString(), signedInAsHiker(other.hikerId.value))

        assertEquals(RejectionCode.FORBIDDEN, assertIs<CommandResult.Rejected>(result).code)
    }

    @Test
    fun `an administrator can see any profile, with the certification`() {
        val olivia = world.newHiker("Olivia Organizer")
        world.certify(olivia, DomainDifficulty.DIFFICULT, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31),
            FIXTURE_TIME, number = "LC-OLIVIA")

        val result = viewHiker.viewHiker(olivia.hikerId.value.toString(), signedInAsAdmin())

        val details = assertIs<CommandResult.Success<HikerDetails>>(result).value
        val expected = CertificationDetails("LC-OLIVIA", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31),
            TrailDifficulty.DIFFICULT)
        assertEquals(expected, details.certification)
    }

    @Test
    fun `someone who is not signed in is refused`() {
        val hannah = world.newHiker("Hannah Hiker")
        val unknownUser = ActorContext(UUID.randomUUID().toString(), emptySet())

        val result = viewHiker.viewHiker(hannah.hikerId.value.toString(), unknownUser)

        assertEquals(RejectionCode.UNAUTHENTICATED, assertIs<CommandResult.Rejected>(result).code)
    }

    @Test
    fun `an unknown hiker is not found`() {
        val result = viewHiker.viewHiker(UUID.randomUUID().toString(), signedInAsAdmin())

        assertEquals(RejectionCode.NOT_FOUND, assertIs<CommandResult.Rejected>(result).code)
    }

    @Test
    fun `an administrator can find a hiker by email, in upper or lower case`() {
        val hannah = world.newHiker("Hannah Hiker")

        val result = viewHiker.findHikerByEmail(hannah.email.value.uppercase(), signedInAsAdmin())

        val details = assertIs<CommandResult.Success<HikerDetails>>(result).value
        assertEquals(hannah.hikerId.value.toString(), details.hikerId)
    }

    @Test
    fun `a hiker cannot search by email`() {
        val hannah = world.newHiker("Hannah Hiker")
        val other = world.newHiker("Other Hiker")

        val result = viewHiker.findHikerByEmail(other.email.value, signedInAsHiker(hannah.hikerId.value))

        assertEquals(RejectionCode.FORBIDDEN, assertIs<CommandResult.Rejected>(result).code)
    }
}

// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.EmergencyContactInput
import application.dtos.queries.HikerCreateDto
import application.dtos.queries.HikerProfileInput
import application.dtos.queries.WaiverAcceptanceInput
import application.dtos.results.RegisterHikerResult
import domain.hikers.EmailAddress
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.InvitationStatus
import domain.hikers.MembershipStatus
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import application.dtos.queries.SkillLevel as SkillInput

class RegisterHikerSteps(private val world: World) {
    private var email = "new.member@example.test"
    private var birthDate: LocalDate? = null
    private var waiver = WaiverAcceptanceInput(accepted = true)
    private val password = "Str0ng#Passw0rd"
    private var hikersBefore = emptySet<HikerId>()

    /** Stores an unused invitation with the given code. */
    @Given("valid unused invitation {string} was issued outside CAR-HMS")
    fun validUnusedInvitation(code: String) {
        world.invitationRepository.save(world.invitationFactory.create(code))
    }

    /** Stores the invitation and lets another hiker use it. */
    @Given("invitation {string} was already used by another hiker")
    fun invitationAlreadyUsed(code: String) {
        val other = world.newHiker("Uma Used")
        val invitation = world.invitationFactory.create(code)
        invitation.consume(other.hikerId, FIXTURE_TIME)
        invitation.clearEvents()
        world.invitationRepository.save(invitation)
    }

    /** Prepares a complete profile with a unique email and the given birth date. */
    @Given("a complete profile with unique email and birth date {string}")
    fun profileWithUniqueEmail(date: String) {
        birthDate = LocalDate.parse(date)
    }

    /** Prepares a complete profile with the given email and birth date. */
    @Given("a complete profile with email {string} and birth date {string}")
    fun profileWithEmail(address: String, date: String) {
        email = address
        birthDate = LocalDate.parse(date)
    }

    /** Adds a valid password and an accepted waiver. */
    @Given("a valid password and accepted waiver")
    fun acceptedWaiver() {
        waiver = WaiverAcceptanceInput(accepted = true)
    }

    /** Adds a valid password and an accepted waiver with no guardian name. */
    @Given("a valid password and accepted waiver without a guardian")
    fun acceptedWaiverWithoutGuardian() {
        waiver = WaiverAcceptanceInput(accepted = true, guardianName = null)
    }

    /** Adds a valid password and a waiver accepted by the named guardian. */
    @Given("a valid password and waiver accepted by guardian {string}")
    fun waiverAcceptedByGuardian(guardian: String) {
        waiver = WaiverAcceptanceInput(accepted = true, guardianName = guardian)
    }

    /** Adds a valid password and a waiver that was not accepted. */
    @Given("a valid password and waiver accepted false")
    fun waiverNotAccepted() {
        waiver = WaiverAcceptanceInput(accepted = false)
    }

    /** Registers another hiker with the given email. */
    @Given("{string} is already registered")
    fun emailAlreadyRegistered(address: String) {
        world.newHiker("Existing Hiker", email = address)
    }

    /** Calls registerHiker with the prepared input and the given invitation. */
    @When("registerHiker is invoked with invitation {string}")
    fun registerHikerIsInvoked(code: String) {
        hikersBefore = world.hikerRepository.all().map { it.id }.toSet()
        val profile = HikerProfileInput("Jordan Member", email, "613-555-0123", "10 Bank St, Ottawa",
            requireNotNull(birthDate) { "No birth date given" }, EmergencyContactInput("Casey Contact", "613-555-0199"),
            SkillInput.BEGINNER)
        world.command { world.registerHiker.registerHiker(HikerCreateDto(code, password, profile, waiver)) }
    }

    /** Checks that exactly one new active hiker with a unique ID exists. */
    @Then("one hiker with active membership and a unique identifier is created")
    fun oneActiveHikerIsCreated() {
        val hiker = registeredHiker()
        assertEquals(MembershipStatus.ACTIVE, hiker.membership.status)
        assertEquals(EmailAddress.normalized(email), hiker.email)
        assertEquals(1, world.hikerRepository.all().count { it.id == hiker.id })
    }

    /** Checks that the waiver acceptance time is server time. */
    @Then("the waiver acceptance is recorded with server time")
    fun waiverRecordedWithServerTime() {
        assertEquals(world.now(), registeredHiker().waiver.acceptedAt)
    }

    /** Checks that the invitation is marked as used by the new hiker. */
    @Then("invitation {string} is consumed by the new hiker")
    fun invitationConsumedByNewHiker(code: String) {
        val invitation = assertNotNull(world.invitationRepository.findByCode(code))
        assertEquals(InvitationStatus.USED, invitation.status)
        assertEquals(registeredHiker().id, invitation.consumedBy)
    }

    /** Checks that the stored password is a hash, not the plain text. */
    @Then("the stored credential is hashed rather than plaintext")
    fun credentialIsHashed() {
        val account = assertNotNull(world.accountRepository.findByHikerId(registeredHiker().id), "No account created")
        assertFalse(account.credential.hash.contains(password), "The plaintext password was stored")
        assertTrue(account.verify(password, world.passwordVerifier), "The stored hash does not match the password")
    }

    /** Checks that registration created no session. */
    @Then("no authenticated session is automatically created")
    fun noSessionCreated() {
        assertTrue(world.sessionRepository.all().isEmpty())
    }

    /** Checks that an active hiker with the given guardian name is stored. */
    @Then("an active hiker and guardian name {string} are recorded")
    fun activeHikerWithGuardian(guardian: String) {
        val hiker = registeredHiker()
        assertEquals(MembershipStatus.ACTIVE, hiker.membership.status)
        assertEquals(guardian, hiker.waiver.guardianName)
    }

    /** Checks that an active hiker was created. */
    @Then("an active hiker is created")
    fun anActiveHikerIsCreated() {
        assertEquals(MembershipStatus.ACTIVE, registeredHiker().membership.status)
    }

    /** Checks that the invitation was not consumed. */
    @Then("invitation {string} remains unused")
    fun invitationRemainsUnused(code: String) {
        assertEquals(InvitationStatus.UNUSED, world.invitationRepository.findByCode(code)?.status)
    }

    /** The hiker created by the successful command. */
    private fun registeredHiker(): Hiker {
        val result = world.success<RegisterHikerResult>()
        val created = world.hikerRepository.all().filter { it.id !in hikersBefore }
        assertEquals(1, created.size, "Exactly one hiker must be created")
        assertEquals(HikerId(UUID.fromString(result.hikerId)), created.single().id)
        return created.single()
    }
}

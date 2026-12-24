// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.dtos.queries.CertificationCreateDto
import application.dtos.queries.EmergencyContactInput
import application.dtos.queries.HikerProfileInput
import application.dtos.queries.HikerUpdateDto
import application.dtos.queries.LeaderCertificationInput
import application.dtos.queries.MembershipStatusDto
import application.dtos.results.UpdateHikerResult
import domain.hikers.EmailAddress
import domain.hikers.LeaderCertification
import domain.hikers.Membership
import domain.hikers.MembershipStatus
import domain.hikers.SkillLevel
import domain.hikers.WaiverAcceptance
import domain.hikes.HikeId
import domain.registrations.SignUpId
import domain.registrations.SignUpStatus
import domain.trails.TrailDifficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import application.dtos.queries.MembershipStatus as MembershipInput
import application.dtos.queries.SkillLevel as SkillInput
import application.dtos.queries.TrailDifficulty as DifficultyInput

/** Steps for the three UC07 commands: updateHiker, updateMembershipStatus and recordLeaderCertification. */
class HikerMaintenanceSteps(private val world: World) {
    private lateinit var target: HikerFixture
    private var requestedHikerId: String? = null
    private var newEmail: String? = null
    private lateinit var submitted: HikerProfileInput
    private var membershipBefore: Membership? = null
    private var certificationBefore: LeaderCertification? = null
    private var waiverBefore: WaiverAcceptance? = null
    private var signUp: Pair<HikeId, SignUpId>? = null
    private var certificate: LeaderCertificationInput? = null

    /** Creates the intermediate hiker that the command targets. */
    @Given("the target hiker exists")
    fun targetHikerExists() {
        target = world.newHiker("Taylor Target", SkillLevel.INTERMEDIATE)
    }

    /** Creates the target hiker with a certification and saves membership, certification and waiver for later comparison. */
    @Given("the target hiker exists with stored profile, leader certification and waiver history")
    fun targetHikerWithHistory() {
        targetHikerExists()
        world.certify(target, TrailDifficulty.MODERATE, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1),
            world.now().minus(Duration.ofDays(1)))
        val hiker = world.hiker(target)
        membershipBefore = hiker.membership
        certificationBefore = hiker.certification
        waiverBefore = hiker.waiver
    }

    /** Makes the target hiker the caller. */
    @Given("the caller is the authenticated target hiker")
    fun callerIsTarget() {
        world.caller = Caller.Member(target)
    }

    /** Makes the target hiker the caller; a hiker never has the administrator role. */
    @Given("the caller is the authenticated target hiker without administrator role")
    fun callerIsTargetWithoutAdminRole() = callerIsTarget()

    /** Makes another hiker the caller. */
    @Given("the caller is an authenticated different hiker")
    fun callerIsDifferentHiker() {
        world.caller = Caller.Member(world.newHiker("Dana Different"))
    }

    /** Registers another hiker with the given email and keeps it as the new email. */
    @Given("the new email {string} normalizes to the email of another account")
    fun newEmailBelongsToAnotherAccount(email: String) {
        world.newHiker("Owen Other", email = email)
        newEmail = email
    }

    /** Gives the target hiker a confirmed sign-up on a hike in ten days. */
    @Given("the target hiker has a confirmed sign-up")
    fun targetHasConfirmedSignUp() {
        val hike = world.createHike(world.trailFor(TrailDifficulty.MODERATE), world.now().plus(Duration.ofDays(10)))
        signUp = hike to world.signUp(target, hike)
    }

    /** Sets the target hiker's membership to expired. */
    @Given("the target membership is expired")
    fun targetMembershipExpired() {
        world.setMembership(target, MembershipStatus.EXPIRED, world.now().minus(Duration.ofDays(1)))
    }

    /** Makes the command target a random hiker ID that is not stored. */
    @Given("the requested target hiker does not exist")
    fun targetDoesNotExist() {
        requestedHikerId = UUID.randomUUID().toString()
    }

    /** Calls updateHiker with a full valid profile. */
    @When("updateHiker is invoked with complete valid editable profile information")
    fun updateWithValidProfile() = update(profileInput())

    /** Calls updateHiker with the new email. */
    @When("updateHiker is invoked with the new email")
    fun updateWithNewEmail() = update(profileInput(email = requireNotNull(newEmail)))

    /** Calls updateHiker with an empty emergency contact phone. */
    @When("updateHiker is invoked with a blank emergency contact phone")
    fun updateWithBlankEmergencyPhone() = update(profileInput(emergencyPhone = ""))

    /** Calls updateMembershipStatus for the target with the given status. */
    @When("updateMembershipStatus is invoked with {string} status")
    fun updateMembership(status: String) {
        val dto = MembershipStatusDto(targetId(), MembershipInput.valueOf(status))
        world.command { world.updateHiker.updateMembershipStatus(dto, world.requiredActorContext()) }
    }

    /** Calls recordLeaderCertification for the target with the given certificate details. */
    @When("recordLeaderCertification is invoked with certificate {string}, issue {string}, expiry {string} and organizer level {string}")
    fun recordCertification(number: String, issue: String, expiry: String, level: String) {
        val input = LeaderCertificationInput(number, LocalDate.parse(issue), LocalDate.parse(expiry),
            DifficultyInput.valueOf(level))
        certificate = input
        world.command {
            world.updateHiker.recordLeaderCertification(CertificationCreateDto(targetId(), input), world.requiredActorContext())
        }
    }

    /** Checks that the stored profile now matches the submitted input. */
    @Then("the editable profile is updated")
    fun profileIsUpdated() {
        assertEquals(target.hikerId.value.toString(), world.success<UpdateHikerResult>().hikerId)
        val hiker = world.hiker(target)
        assertEquals(EmailAddress.normalized(submitted.email), hiker.email)
        assertEquals(submitted.name, hiker.profile.name)
        assertEquals(submitted.phone, hiker.profile.phone)
        assertEquals(submitted.homeAddress, hiker.profile.homeAddress.text)
        assertEquals(submitted.dateOfBirth, hiker.profile.dateOfBirth)
        assertEquals(submitted.emergencyContact.name, hiker.profile.emergencyContact.name)
        assertEquals(submitted.emergencyContact.phone, hiker.profile.emergencyContact.phone)
        assertEquals(submitted.skillLevel.name, hiker.profile.skillLevel.name)
    }

    /** Checks that the update left membership, certification and waiver history alone. */
    @Then("membership, leader certification and waiver history are unchanged")
    fun otherDataUnchanged() {
        val hiker = world.hiker(target)
        assertEquals(membershipBefore, hiker.membership)
        assertEquals(certificationBefore, hiker.certification)
        assertEquals(waiverBefore, hiker.waiver)
    }

    /** Checks that the update audit names the caller. */
    @Then("the authenticated caller is recorded for the update")
    fun callerRecordedForUpdate() {
        val hiker = world.hiker(target)
        assertEquals(target.actorRef(), hiker.lastUpdatedBy)
        assertEquals(world.now(), hiker.lastUpdatedAt)
    }

    /** Checks the new membership status and that the change records the caller. */
    @Then("the recorded membership becomes {string} and records the caller")
    fun membershipBecomes(status: String) {
        assertEquals(target.hikerId.value.toString(), world.success<UpdateHikerResult>().hikerId)
        val membership = world.hiker(target).membership
        assertEquals(MembershipStatus.valueOf(status), membership.status)
        assertEquals(world.admin().actorRef(), membership.changedBy)
        assertEquals(world.now(), membership.changedAt)
    }

    /** Checks that the target's confirmed sign-up is still confirmed. */
    @Then("existing confirmed sign-ups remain recorded under A13")
    fun confirmedSignUpsRemain() {
        val (hike, id) = requireNotNull(signUp)
        assertEquals(SignUpStatus.CONFIRMED, world.roster(hike).signUps.single { it.id == id }.status)
    }

    /** Checks that the stored certification has the submitted number, dates and level. */
    @Then("certificate number, dates and organizer level are recorded")
    fun certificateRecorded() {
        assertEquals(target.hikerId.value.toString(), world.success<UpdateHikerResult>().hikerId)
        val expected = requireNotNull(certificate)
        val recorded = assertNotNull(world.hiker(target).certification)
        assertEquals(expected.certificateNumber, recorded.certificateNumber)
        assertEquals(expected.issueDate, recorded.issueDate)
        assertEquals(expected.expiryDate, recorded.expiryDate)
        assertEquals(expected.organizerLevel.name, recorded.organizerLevel.name)
        assertEquals(world.admin().actorRef(), recorded.approvedBy)
        assertEquals(world.now(), recorded.approvedAt)
    }

    /** Checks that the target is now an approved organizer. */
    @Then("the target is approved as an organizer")
    fun targetIsOrganizer() {
        val level = TrailDifficulty.valueOf(requireNotNull(certificate).organizerLevel.name)
        assertTrue(world.hiker(target).canLead(level, world.today()))
    }

    /** ID sent to the command: the missing ID if one was set, otherwise the target hiker's ID. */
    private fun targetId() = requestedHikerId ?: target.hikerId.value.toString()

    /** Runs updateHiker for the target with the given profile input. */
    private fun update(profile: HikerProfileInput) {
        submitted = profile
        world.command { world.updateHiker.updateHiker(HikerUpdateDto(targetId(), profile), world.requiredActorContext()) }
    }

    /** Builds valid profile input; the email and emergency phone can be replaced per scenario. */
    private fun profileInput(email: String = target.email.value, emergencyPhone: String = "613-555-0177") =
        HikerProfileInput("Taylor Updated", email, "613-555-0142", "200 Elgin St, Ottawa", LocalDate.of(1992, 5, 5),
            EmergencyContactInput("Jamie Contact", emergencyPhone), SkillInput.ADVANCED)
}

// SEG3102 Project. Haojian Wang, 300411829

package web

import adapters.web.HikerController
import adapters.web.WebExceptionHandler
import application.common.ActorContext
import application.common.CommandResult
import application.common.RejectionCode
import application.common.Role
import application.dtos.queries.*
import application.dtos.results.HikerDetails
import application.dtos.results.RegisterHikerResult
import application.dtos.results.UpdateHikerResult
import application.usecases.RegisterHiker
import application.usecases.UpdateHiker
import application.usecases.ViewHiker
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Tests the HTTP part only: the right use case is called and the right status comes back.
// The use cases are replaced by FakeHikerCommands (below). No database, no Spring context.
class HikerControllerTest {
    val fake = FakeHikerCommands()
    val mvc: MockMvc = MockMvcBuilders
        .standaloneSetup(HikerController(fake, fake, fake))
        .setControllerAdvice(WebExceptionHandler())
        .build()

    val hikerId = "00000000-0000-0000-0000-00000000b002"
    val hiker = ActorContext(hikerId, setOf(Role.HIKER))
    val admin = ActorContext("00000000-0000-0000-0000-00000000a001", setOf(Role.ADMINISTRATOR))

    val profileJson = """
        {"name":"Hannah Hiker","email":"hannah@cairn.test","phone":"613-555-0101","homeAddress":"1 Rideau St, Ottawa",
         "dateOfBirth":"1990-01-01","emergencyContact":{"name":"Sam","phone":"613-555-0199"},"skillLevel":"INTERMEDIATE"}
    """.trimIndent()

    val registerJson = """
        {"invitationCode":"CAIRN-2026-A1","password":"Secret#2026","profile":$profileJson,"waiver":{"accepted":true}}
    """.trimIndent()

    @Test
    fun `register returns 201 with the new hiker ID`() {
        fake.registerResult = CommandResult.Success(RegisterHikerResult(hikerId))

        mvc.perform(post("/api/hikers").contentType(MediaType.APPLICATION_JSON).content(registerJson))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.hikerId").value(hikerId))

        // The JSON was read correctly.
        val dto = fake.registered!!
        assertEquals("CAIRN-2026-A1", dto.invitationCode)
        assertEquals(LocalDate.of(1990, 1, 1), dto.profile.dateOfBirth)
        assertEquals(SkillLevel.INTERMEDIATE, dto.profile.skillLevel)
        assertEquals(true, dto.waiver.accepted)
        assertNull(dto.waiver.guardianName)
    }

    @Test
    fun `a used invitation returns 422 with the reason`() {
        fake.registerResult = CommandResult.Rejected(RejectionCode.INVALID_INVITATION, "Invitation already used")

        mvc.perform(post("/api/hikers").contentType(MediaType.APPLICATION_JSON).content(registerJson))
            .andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.code").value("INVALID_INVITATION"))
            .andExpect(jsonPath("$.message").value("Invitation already used"))
    }

    @Test
    fun `bad JSON returns 400`() {
        val badJson = """{"invitationCode":"CAIRN-2026-A1","profile":{"skillLevel":"PRO"}}"""

        mvc.perform(post("/api/hikers").contentType(MediaType.APPLICATION_JSON).content(badJson))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_INPUT"))

        // The use case was not called.
        assertNull(fake.registered)
    }

    @Test
    fun `updating a profile without signing in returns 401`() {
        mvc.perform(put("/api/hikers/$hikerId/profile").contentType(MediaType.APPLICATION_JSON).content(profileJson))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))

        assertNull(fake.updated)
    }

    @Test
    fun `a profile update uses the ID from the URL and the signed-in user`() {
        fake.updateResult = CommandResult.Success(UpdateHikerResult(hikerId))

        mvc.perform(put("/api/hikers/$hikerId/profile").requestAttr("actorContext", hiker)
                .contentType(MediaType.APPLICATION_JSON).content(profileJson))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.hikerId").value(hikerId))

        assertEquals(hikerId, fake.updated!!.hikerId)
        assertEquals("hannah@cairn.test", fake.updated!!.profile.email)
        assertEquals(hiker, fake.lastActor)
    }

    @Test
    fun `a hiker changing a membership gets 403`() {
        fake.updateResult = CommandResult.Rejected(RejectionCode.FORBIDDEN, "An administrator is required")

        mvc.perform(put("/api/hikers/$hikerId/membership").requestAttr("actorContext", hiker)
                .contentType(MediaType.APPLICATION_JSON).content("""{"membershipStatus":"SUSPENDED"}"""))
            .andExpect(status().isForbidden)

        assertEquals(MembershipStatusDto(hikerId, MembershipStatus.SUSPENDED), fake.membership)
    }

    @Test
    fun `an administrator records a certification`() {
        fake.updateResult = CommandResult.Success(UpdateHikerResult(hikerId))
        val json = """{"certificateNumber":"LC-2026-0042","issueDate":"2026-12-01","expiryDate":"2028-11-30","organizerLevel":"DIFFICULT"}"""

        mvc.perform(put("/api/hikers/$hikerId/certification").requestAttr("actorContext", admin)
                .contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk)

        val expected = LeaderCertificationInput("LC-2026-0042", LocalDate.of(2026, 12, 1),
            LocalDate.of(2028, 11, 30), TrailDifficulty.DIFFICULT)
        assertEquals(hikerId, fake.certification!!.hikerId)
        assertEquals(expected, fake.certification!!.certification)
        assertEquals(admin, fake.lastActor)
    }

    @Test
    fun `viewing a profile returns the hiker as JSON`() {
        fake.viewResult = CommandResult.Success(HikerDetails(hikerId, "hiker@cairn.test", "Hannah Hiker",
            "613-555-0101", "1 Rideau St, Ottawa", LocalDate.of(1990, 1, 1),
            EmergencyContactInput("Sam", "613-555-0199"), SkillLevel.INTERMEDIATE, MembershipStatus.ACTIVE, null))

        mvc.perform(get("/api/hikers/$hikerId").requestAttr("actorContext", hiker))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.email").value("hiker@cairn.test"))
            .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.password").doesNotExist())

        assertEquals(hikerId, fake.viewed)
    }

    @Test
    fun `an unknown email returns 404`() {
        fake.viewResult = CommandResult.Rejected(RejectionCode.NOT_FOUND, "Hiker not found")

        mvc.perform(get("/api/hikers").param("email", "nobody@cairn.test").requestAttr("actorContext", admin))
            .andExpect(status().isNotFound)

        assertEquals("nobody@cairn.test", fake.searched)
    }
}

// A fake for the three hiker use cases.
// It saves what the controller sent, and returns the result the test chose.
class FakeHikerCommands : RegisterHiker, UpdateHiker, ViewHiker {
    // What each use case returns.
    var registerResult: CommandResult<RegisterHikerResult> = notSet()
    var updateResult: CommandResult<UpdateHikerResult> = notSet()
    var viewResult: CommandResult<HikerDetails> = notSet()

    // What the controller sent.
    var registered: HikerCreateDto? = null
    var updated: HikerUpdateDto? = null
    var membership: MembershipStatusDto? = null
    var certification: CertificationCreateDto? = null
    var viewed: String? = null
    var searched: String? = null
    var lastActor: ActorContext? = null

    private fun notSet(): CommandResult.Rejected {
        return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "The test did not set a result")
    }

    override fun registerHiker(dto: HikerCreateDto): CommandResult<RegisterHikerResult> {
        registered = dto
        return registerResult
    }

    override fun updateHiker(dto: HikerUpdateDto, actor: ActorContext): CommandResult<UpdateHikerResult> {
        updated = dto
        lastActor = actor
        return updateResult
    }

    override fun updateMembershipStatus(dto: MembershipStatusDto, actor: ActorContext): CommandResult<UpdateHikerResult> {
        membership = dto
        lastActor = actor
        return updateResult
    }

    override fun recordLeaderCertification(dto: CertificationCreateDto, actor: ActorContext): CommandResult<UpdateHikerResult> {
        certification = dto
        lastActor = actor
        return updateResult
    }

    override fun viewHiker(hikerId: String, actor: ActorContext): CommandResult<HikerDetails> {
        viewed = hikerId
        lastActor = actor
        return viewResult
    }

    override fun findHikerByEmail(email: String, actor: ActorContext): CommandResult<HikerDetails> {
        searched = email
        lastActor = actor
        return viewResult
    }
}

package security

import adapters.configuration.HikersConfiguration
import adapters.configuration.IdentityConfiguration
import adapters.configuration.SharedConfiguration
import adapters.factories.HikerFactoryAdapter
import adapters.factories.SessionFactoryAdapter
import adapters.factories.UserAccountFactoryAdapter
import adapters.services.BCryptPasswordAdapter
import adapters.security.SecurityConfiguration
import adapters.security.SpringAuthenticatedActorResolver
import adapters.web.SessionController
import adapters.web.HikerController
import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import com.fasterxml.jackson.databind.ObjectMapper
import contracts.testStubs.repositories.HikerRepositoryStub
import contracts.testStubs.repositories.InvitationRepositoryStub
import contracts.testStubs.repositories.SessionRepositoryStub
import contracts.testStubs.repositories.UserAccountRepositoryStub
import contracts.testStubs.services.EventEmitterStub
import contracts.testStubs.services.TransactionRunnerStub
import domain.hikers.EmailAddress
import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.HikerProfile
import domain.hikers.Invitation
import domain.hikers.LeaderCertification
import domain.hikers.PostalAddress
import domain.hikers.SkillLevel
import domain.hikers.WaiverAcceptance
import domain.identity.AccountId
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.identity.Role
import domain.identity.UserAccount
import domain.trails.TrailDifficulty
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest(classes = [SecuritySessionTest.Application::class])
@AutoConfigureMockMvc
class SecuritySessionTest {
    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var accounts: UserAccountRepositoryStub
    @Autowired lateinit var sessions: SessionRepositoryStub
    @Autowired lateinit var hikers: HikerRepositoryStub
    @Autowired lateinit var invitations: InvitationRepositoryStub
    @Autowired lateinit var credentials: BCryptPasswordAdapter
    @Autowired lateinit var json: ObjectMapper

    @Test
    fun `guest registration requires an unused invitation and creates a hiker account`() {
        val code = "GUEST-REGISTRATION"
        val registration = """
            {"invitationCode":"$code","password":"guest-test-password",
             "profile":{"email":"guest@example.test","name":"Guest Hiker","phone":"613-555-0101",
              "dateOfBirth":"1990-01-01","homeAddress":"1 Test Street","skillLevel":"BEGINNER",
              "emergencyContact":{"name":"Test Contact","phone":"613-555-0102"}},
             "waiver":{"accepted":true}}
        """.trimIndent()

        mvc.post("/api/hikers") {
            contentType = MediaType.APPLICATION_JSON
            content = registration
        }.andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("INVALID_INVITATION") }
        }

        invitations.save(Invitation(code))
        mvc.post("/api/hikers") {
            contentType = MediaType.APPLICATION_JSON
            content = registration
        }.andExpect {
            status { isCreated() }
            jsonPath("$.hikerId") { isNotEmpty() }
        }
        mvc.post("/api/hikers") {
            contentType = MediaType.APPLICATION_JSON
            content = registration
        }.andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("INVALID_INVITATION") }
        }
        mvc.post("/api/session") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"guest@example.test","password":"guest-test-password"}"""
        }.andExpect { status { isOk() } }
        val account = assertNotNull(accounts.findByEmail(EmailAddress.normalized("guest@example.test")))
        assertEquals(setOf(Role.HIKER), account.roles)
    }

    @Test
    fun `email sign in authorizes protected requests until sign out`() {
        val hikerId = HikerId(UUID.randomUUID())
        val account = UserAccount(
            AccountId(UUID.randomUUID()), EmailAddress.normalized("hiker@example.test"), hikerId,
            setOf(Role.HIKER), credentials.hash("test-password", Instant.now())
        )
        accounts.save(account)

        mvc.get("/api/hikers/test").andExpect { status { isUnauthorized() } }
        mvc.get("/api/hikers/test") {
            header(HttpHeaders.AUTHORIZATION, "Bearer made-up")
        }.andExpect { status { isUnauthorized() } }
        mvc.get("/api/hikes").andExpect { status { isOk() } }
        mvc.get("/api/trails/ncc-12/route").andExpect { status { isOk() } }
        mvc.get("/api/trails").andExpect { status { isUnauthorized() } }
        mvc.get("/api/reports/trail-usage").andExpect { status { isUnauthorized() } }
        mvc.delete("/api/session").andExpect { status { isUnauthorized() } }
        val sessionCount = sessions.all().size
        mvc.post("/api/session") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"hiker@example.test","password":"incorrect"}"""
        }.andExpect { status { isUnauthorized() } }
        assertEquals(sessionCount, sessions.all().size)

        val response = mvc.post("/api/session") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":" HIKER@EXAMPLE.TEST ","password":"test-password"}"""
        }.andExpect { status { isOk() } }.andReturn().response
        val token = json.readTree(response.contentAsString).required("sessionToken").asText()

        mvc.get("/api/hikers/test") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        }.andExpect {
            status { isOk() }
            content { string(hikerId.value.toString()) }
        }
        mvc.get("/api/session") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        }.andExpect {
            status { isOk() }
            jsonPath("$.userId") { value(hikerId.value.toString()) }
            jsonPath("$.roles[0]") { value("HIKER") }
        }
        mvc.get("/api/reports/trail-usage") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        }.andExpect { status { isForbidden() } }
        mvc.post("/api/hikes") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        }.andExpect { status { isForbidden() } }
        mvc.delete("/api/session") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        }.andExpect { status { isNoContent() } }
        mvc.get("/api/hikers/test") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        }.andExpect { status { isUnauthorized() } }

        val administrator = UserAccount(
            AccountId(UUID.randomUUID()), EmailAddress.normalized("admin@example.test"), null,
            setOf(Role.ADMINISTRATOR), credentials.hash("test-password", Instant.now())
        )
        accounts.save(administrator)
        val adminResponse = mvc.post("/api/session") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"admin@example.test","password":"test-password"}"""
        }.andExpect { status { isOk() } }.andReturn().response
        val adminToken = json.readTree(adminResponse.contentAsString).required("sessionToken").asText()
        mvc.get("/api/reports/trail-usage") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $adminToken")
        }.andExpect {
            status { isOk() }
            content { string(administrator.id.value.toString()) }
        }
        mvc.post("/api/hikes") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $adminToken")
        }.andExpect { status { isForbidden() } }
        mvc.get("/api/unlisted") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $adminToken")
        }.andExpect { status { isForbidden() } }

        val now = Instant.now()
        val today = now.atZone(ZoneId.of("America/Toronto")).toLocalDate()
        val adminRef = ActorRef(ActorKind.USER, accountId = administrator.id)
        val organizer = Hiker.register(
            HikerId(UUID.randomUUID()), EmailAddress.normalized("organizer@example.test"),
            HikerProfile("Test organizer", "555-0100", today.minusYears(30), SkillLevel.EXPERT,
                PostalAddress("1 Test Street"), EmergencyContact("Test contact", "555-0101")),
            WaiverAcceptance(now), today, adminRef, now
        )
        organizer.recordCertification(
            LeaderCertification("TEST-1", today, today.plusYears(1), TrailDifficulty.DIFFICULT, adminRef, now),
            today, adminRef, now
        )
        hikers.save(organizer)
        accounts.save(UserAccount(AccountId(UUID.randomUUID()), organizer.email, organizer.id,
            setOf(Role.HIKER), credentials.hash("test-password", now)))
        val organizerResponse = mvc.post("/api/session") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"organizer@example.test","password":"test-password"}"""
        }.andExpect { status { isOk() } }.andReturn().response
        val organizerToken = json.readTree(organizerResponse.contentAsString).required("sessionToken").asText()
        mvc.post("/api/hikes") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $organizerToken")
        }.andExpect { status { isOk() } }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = [DataSourceAutoConfiguration::class])
    @Import(
        SessionController::class, BCryptPasswordAdapter::class, HikerController::class, HikerFactoryAdapter::class,
        SessionFactoryAdapter::class, UserAccountFactoryAdapter::class,
        HikersConfiguration::class, IdentityConfiguration::class, SharedConfiguration::class,
        SecurityConfiguration::class, SpringAuthenticatedActorResolver::class, ProtectedController::class
    )
    class Application {
        @Bean fun accounts() = UserAccountRepositoryStub()
        @Bean fun sessions() = SessionRepositoryStub()
        @Bean fun hikers() = HikerRepositoryStub()
        @Bean fun invitations() = InvitationRepositoryStub()
        @Bean fun transactions() = TransactionRunnerStub()
        @Bean fun events() = EventEmitterStub()
    }

    @RestController
    class ProtectedController(private val actors: AuthenticatedActorResolver) {
        @GetMapping("/api/hikes")
        fun browse() = "Open hikes"

        @GetMapping("/api/trails/ncc-12/route")
        fun trailRoute() = "Public trail route"

        @GetMapping("/api/hikers/test")
        fun actor(@RequestAttribute("actorContext") actor: ActorContext): String =
            assertNotNull(actors.resolve(actor)?.hikerId).value.toString()

        @GetMapping("/api/reports/trail-usage")
        fun report(@RequestAttribute("actorContext") actor: ActorContext): String =
            assertNotNull(actors.resolve(actor)).accountId.value.toString()

        @PostMapping("/api/hikes")
        fun create() = "Hike created"
    }
}

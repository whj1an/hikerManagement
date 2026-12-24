// SEG3102 Project. Mark Chen, 300354734

package web

import adapters.web.HikeController
import adapters.web.TrailController
import application.common.ActorContext
import application.common.CommandResult
import application.common.RejectionCode
import application.common.Role
import application.dtos.queries.GeoPointDto
import application.dtos.queries.HikeCancelDto
import application.dtos.queries.HikeCreateDto
import application.dtos.queries.HikeSearchDto
import application.dtos.queries.TrailDifficulty
import application.dtos.results.*
import application.usecases.BrowseHikes
import application.usecases.CancelHike
import application.usecases.CreateHike
import application.usecases.ListTrails
import application.usecases.ViewTrailRoute
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Checks the hike web adapter without a database: HTTP is translated to the application commands
 * (recorded by fakes) and their results back to HTTP. Runs with the contracts in `./gradlew test`.
 */
class HikeControllerTest {
    private val member = ActorContext("00000000-0000-0000-0000-00000000b001", setOf(Role.HIKER, Role.ORGANIZER))

    private var searched: HikeSearchDto? = null
    private var browsedAs: ActorContext? = null
    private var browseResult: CommandResult<BrowseHikesResult> = CommandResult.Success(BrowseHikesResult(emptyList()))
    private var created: HikeCreateDto? = null
    private var createResult: CommandResult<CreateHikeResult> = CommandResult.Success(CreateHikeResult("new-id", HikeStatus.OPEN))
    private var cancelled: Pair<HikeCancelDto, ActorContext>? = null
    private var cancelResult: CommandResult<CancelHikeResult> = CommandResult.Success(CancelHikeResult("h1", HikeStatus.CANCELLED, 3))
    private var trailsResult: CommandResult<ListTrailsResult> = CommandResult.Success(ListTrailsResult(emptyList()))

    private val browse = object : BrowseHikes {
        override fun browseHikes(dto: HikeSearchDto, actor: ActorContext?) = browseResult.also { searched = dto; browsedAs = actor }
    }
    private val create = object : CreateHike {
        override fun createHike(dto: HikeCreateDto, actor: ActorContext) = createResult.also { created = dto }
    }
    private val cancel = object : CancelHike {
        override fun cancelHike(dto: HikeCancelDto, actor: ActorContext) = cancelResult.also { cancelled = dto to actor }
    }
    private val trails = object : ListTrails {
        override fun listTrails(actor: ActorContext) = trailsResult
    }
    private var routeAsked: String? = null
    private var routeResult: CommandResult<TrailRouteResult> = CommandResult.Success(TrailRouteResult("ncc-12", "Wolf Trail",
        GeoPointDto(45.5, -75.8), listOf(GeoPointDto(45.5, -75.8), GeoPointDto(45.51, -75.81))))
    private val routes = object : ViewTrailRoute {
        override fun viewTrailRoute(trailId: String) = routeResult.also { routeAsked = trailId }
    }

    private val mvc: MockMvc = MockMvcBuilders
        .standaloneSetup(HikeController(browse, create, cancel), TrailController(trails, routes))
        .build()

    private val createBody = """
        {"title":"Sunrise hike","description":"A morning loop","trailId":"ncc-12",
         "startAt":"2026-12-20T14:00:00Z","expectedDurationMinutes":180,
         "registrationDeadline":"2026-12-18T14:00:00Z","capacity":12}
    """.trimIndent()

    @Test
    fun `visitors can browse and the filters reach the command`() {
        browseResult = CommandResult.Success(BrowseHikesResult(listOf(HikeSummary("h1", "Sunrise hike", "Loop", "ncc-12",
            "Wolf Trail", "45.5, -75.8", "Olivia Organizer", OffsetDateTime.parse("2026-12-20T09:00:00-05:00"),
            Duration.ofMinutes(150), OffsetDateTime.parse("2026-12-18T09:00:00-05:00"), 12, 5,
            TrailDifficulty.MODERATE, HikeStatus.OPEN, null))))

        mvc.perform(get("/api/hikes").param("trailName", " Wolf ").param("date", "2026-12-20")
            .param("difficulty", "MODERATE").param("includeFull", "true"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].hikeId").value("h1"))
            .andExpect(jsonPath("$[0].expectedDurationMinutes").value(150))
            .andExpect(jsonPath("$[0].remainingSpots").value(5))
            .andExpect(jsonPath("$[0].status").value("OPEN"))

        assertEquals(HikeSearchDto("Wolf", LocalDate.of(2026, 12, 20), TrailDifficulty.MODERATE, false, false), searched)
        assertNull(browsedAs)
    }

    @Test
    fun `a browse rejection becomes an error response`() {
        browseResult = CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "A hiker account is required")
        mvc.perform(get("/api/hikes").param("matchingSkillOnly", "true"))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
            .andExpect(jsonPath("$.message").value("A hiker account is required"))
    }

    @Test
    fun `creating a hike requires a signed-in user`() {
        mvc.perform(post("/api/hikes").contentType(MediaType.APPLICATION_JSON).content(createBody))
            .andExpect(status().isUnauthorized)
        assertNull(created)
    }

    @Test
    fun `a signed-in organizer creates a hike`() {
        mvc.perform(post("/api/hikes").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content(createBody))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.hikeId").value("new-id"))
            .andExpect(jsonPath("$.status").value("OPEN"))

        assertEquals(HikeCreateDto("Sunrise hike", "A morning loop", "ncc-12",
            OffsetDateTime.parse("2026-12-20T14:00:00Z"), Duration.ofMinutes(180),
            OffsetDateTime.parse("2026-12-18T14:00:00Z"), 12), created)
    }

    @Test
    fun `a business rule rejection of Create Hike is unprocessable`() {
        createResult = CommandResult.Rejected(RejectionCode.TRAIL_OUT_OF_SEASON, "Trail out of season")
        mvc.perform(post("/api/hikes").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content(createBody))
            .andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.code").value("TRAIL_OUT_OF_SEASON"))
    }

    @Test
    fun `a malformed create request is a bad request`() {
        mvc.perform(post("/api/hikes").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content("""{"title":"Missing everything else"}"""))
            .andExpect(status().isBadRequest)
        mvc.perform(post("/api/hikes").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content(createBody.replace("180", "0")))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
        assertNull(created)
    }

    @Test
    fun `cancelling a hike passes the reason and the actor`() {
        mvc.perform(post("/api/hikes/h1/cancellation").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content("""{"reason":"  Storm warning "}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.cancelledSignUpCount").value(3))
        assertEquals(HikeCancelDto("h1", "Storm warning") to member, cancelled)
    }

    @Test
    fun `cancel rejections map to HTTP statuses`() {
        cancelResult = CommandResult.Rejected(RejectionCode.FORBIDDEN, "Only the organizer or an administrator may cancel the hike")
        mvc.perform(post("/api/hikes/h1/cancellation").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content("""{"reason":"x"}"""))
            .andExpect(status().isForbidden)
        mvc.perform(post("/api/hikes/h1/cancellation")
            .contentType(MediaType.APPLICATION_JSON).content("""{"reason":"x"}"""))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `trails are listed for signed-in users only`() {
        trailsResult = CommandResult.Success(ListTrailsResult(listOf(
            TrailSummary("ncc-12", "Wolf Trail", TrailDifficulty.MODERATE, TrailSeason.YEAR_ROUND, "Gatineau Park", "Chelsea"))))
        mvc.perform(get("/api/trails")).andExpect(status().isUnauthorized)
        mvc.perform(get("/api/trails").requestAttr("actorContext", member))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].trailId").value("ncc-12"))
            .andExpect(jsonPath("$[0].openSeason").value("YEAR_ROUND"))
    }

    // D3 bonus (hiking map)

    @Test
    fun `the meeting point chosen on the map reaches Create Hike`() {
        val body = createBody.replace("\"capacity\":12", "\"capacity\":12,\"meetingPoint\":{\"latitude\":45.51,\"longitude\":-75.82}")
        mvc.perform(post("/api/hikes").requestAttr("actorContext", member)
            .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated)
        assertEquals(GeoPointDto(45.51, -75.82), created?.meetingPoint)
    }

    @Test
    fun `a trail route is public`() {
        mvc.perform(get("/api/trails/ncc-12/route"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Wolf Trail"))
            .andExpect(jsonPath("$.route.length()").value(2))
            .andExpect(jsonPath("$.route[1].latitude").value(45.51))
        assertEquals("ncc-12", routeAsked)
        routeResult = CommandResult.Rejected(RejectionCode.NOT_FOUND, "Trail not found")
        mvc.perform(get("/api/trails/ncc-0/route")).andExpect(status().isNotFound)
    }
}

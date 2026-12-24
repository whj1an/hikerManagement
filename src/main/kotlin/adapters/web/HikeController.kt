// SEG3102 Project. Mark Chen, 300354734

package adapters.web

import application.common.ActorContext
import application.common.RejectionCode
import application.dtos.queries.GeoPointDto
import application.dtos.queries.HikeCancelDto
import application.dtos.queries.HikeCreateDto
import application.dtos.queries.HikeSearchDto
import application.dtos.queries.TrailDifficulty
import application.dtos.results.HikeSummary
import application.dtos.results.SignUpForHikeResult
import com.fasterxml.jackson.annotation.JsonInclude
import application.usecases.BrowseHikes
import application.usecases.CancelHike
import application.usecases.CreateHike
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime

/**
 * Web adapter of UC01 Browse Hikes, UC10 Create Hike and UC11 Cancel Hike. It only translates
 * HTTP to the application commands and back: it never calls a repository or the domain.
 *
 * The acting user comes from the `actorContext` request attribute, which the authentication
 * filter sets after verifying the session; it is never read from the request body or headers.
 */
@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val browseHikes: BrowseHikes,
    private val createHike: CreateHike,
    private val cancelHike: CancelHike,
) {
    /** Public: open hikes can be browsed without signing in. */
    @GetMapping
    fun browse(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: TrailDifficulty?,
        @RequestParam(defaultValue = "false") matchingSkillOnly: Boolean,
        @RequestParam(defaultValue = "false") includeFull: Boolean,
        @RequestAttribute(name = ACTOR, required = false) actor: ActorContext?,
    ): ResponseEntity<Any> {
        val search = HikeSearchDto(trailName?.trim()?.ifEmpty { null }, date, difficulty, matchingSkillOnly, includeFull && actor != null)
        val response = browseHikes.browseHikes(search, actor).toResponse { result -> result.hikes.map(HikeView::of) }
        return ResponseEntity.status(response.statusCode).headers(response.headers)
            .cacheControl(CacheControl.noStore()).body(response.body)
    }

    @PostMapping
    fun create(
        @RequestBody request: CreateHikeRequest,
        @RequestAttribute(name = ACTOR, required = false) actor: ActorContext?,
    ): ResponseEntity<Any> {
        if (actor == null) return unauthenticated()
        request.invalidReason()?.let { return rejection(RejectionCode.INVALID_INPUT, it) }
        val dto = HikeCreateDto(request.title.trim(), request.description.trim(), request.trailId,
            request.startAt, Duration.ofMinutes(request.expectedDurationMinutes),
            request.registrationDeadline, request.capacity, request.meetingPoint)
        return createHike.createHike(dto, actor).toResponse(HttpStatus.CREATED) { it }
    }

    @PostMapping("/{hikeId}/cancellation")
    fun cancel(
        @PathVariable hikeId: String,
        @RequestBody request: CancelHikeRequest,
        @RequestAttribute(name = ACTOR, required = false) actor: ActorContext?,
    ): ResponseEntity<Any> {
        if (actor == null) return unauthenticated()
        if (request.reason.length > MAX_REASON) {
            return rejection(RejectionCode.INVALID_INPUT, "The reason is limited to $MAX_REASON characters")
        }
        return cancelHike.cancelHike(HikeCancelDto(hikeId, request.reason.trim()), actor).toResponse { it }
    }

    companion object {
        /** Name of the request attribute holding the verified ActorContext (set by the authentication filter). */
        const val ACTOR = "actorContext"
        const val MAX_TITLE = 200
        const val MAX_DESCRIPTION = 4000
        const val MAX_REASON = 1000
    }
}

/** Body of POST /api/hikes. Times are ISO-8601 with an offset, e.g. 2026-12-20T14:00:00Z. */
data class CreateHikeRequest(
    val title: String,
    val description: String,
    val trailId: String,
    val startAt: OffsetDateTime,
    val expectedDurationMinutes: Long,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int,
    /** D3 bonus (hiking map): optional; the trail's starting point when absent. */
    val meetingPoint: GeoPointDto? = null,
) {
    /** Limits of the database columns; the domain checks every business rule. */
    fun invalidReason(): String? = when {
        title.length > HikeController.MAX_TITLE -> "The title is limited to ${HikeController.MAX_TITLE} characters"
        description.length > HikeController.MAX_DESCRIPTION ->
            "The description is limited to ${HikeController.MAX_DESCRIPTION} characters"
        expectedDurationMinutes <= 0 -> "The expected duration must be positive"
        else -> null
    }
}

/** Body of POST /api/hikes/{hikeId}/cancellation. */
data class CancelHikeRequest(val reason: String)

/** One hike in GET /api/hikes. Same fields as HikeSummary, with the duration in minutes for the browser. */
data class HikeView(
    val hikeId: String,
    val title: String,
    val description: String,
    val trailId: String,
    val trailName: String,
    val startingPoint: String,
    val organizerName: String,
    val startAt: OffsetDateTime,
    val expectedDurationMinutes: Long,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int,
    val remainingSpots: Int,
    val difficulty: TrailDifficulty,
    val status: String,
    val matchesSkill: Boolean?,
    @get:JsonInclude(JsonInclude.Include.NON_NULL) val mySignUp: SignUpForHikeResult? = null,
    /** D3 bonus (hiking map): the meeting point, drawn on the map of the hike card. */
    val meetingPoint: GeoPointDto? = null,
) {
    companion object {
        fun of(hike: HikeSummary) = HikeView(hike.hikeId, hike.title, hike.description, hike.trailId,
            hike.trailName, hike.startingPoint, hike.organizerName, hike.startAt,
            hike.expectedDuration.toMinutes(), hike.registrationDeadline, hike.capacity, hike.remainingSpots,
            hike.difficulty, hike.status.name, hike.matchesSkill, hike.mySignUp, hike.meetingPoint)
    }
}

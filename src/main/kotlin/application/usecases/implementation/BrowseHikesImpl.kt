package application.usecases.implementation

import application.common.ActorContext
import application.common.CommandResult
import application.common.RejectionCode
import application.common.Role
import application.dtos.queries.GeoPointDto
import application.dtos.queries.HikeSearchDto
import application.dtos.queries.TrailDifficulty
import application.dtos.results.BrowseHikesResult
import application.dtos.results.HikeStatus
import application.dtos.results.HikeSummary
import application.dtos.results.SignUpForHikeResult
import application.dtos.results.SignUpStatus
import application.usecases.BrowseHikes
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.HikersFacade
import domain.hikes.HikesFacade
import domain.registrations.RegistrationsFacade
import domain.trails.TrailsFacade
import java.time.Clock
import java.time.ZoneId
import java.util.UUID

class BrowseHikesImpl(
    private val hikes: HikesFacade,
    private val trails: TrailsFacade,
    private val hikers: HikersFacade,
    private val registrations: RegistrationsFacade,
    private val clock: Clock
) : BrowseHikes {
    private val zone = ZoneId.of("America/Toronto")

    override fun browseHikes(dto: HikeSearchDto, actor: ActorContext?): CommandResult<BrowseHikesResult> {
        val hiker = findHiker(actor)
        if (dto.matchingSkillOnly && hiker == null) {
            return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "A hiker account is required")
        }

        val now = clock.instant()
        val results = hikes.all().mapNotNull { hike ->
            if (!hikes.isJoinableAt(hike, now)) return@mapNotNull null
            val status = HikeStatus.valueOf(hike.status.name)
            if (!dto.includeFull && status != HikeStatus.OPEN) return@mapNotNull null
            if (dto.date != null && hike.schedule.localStartDate(zone) != dto.date) return@mapNotNull null

            val difficulty = TrailDifficulty.valueOf(hike.difficulty.name)
            if (dto.difficulty != null && difficulty != dto.difficulty) return@mapNotNull null

            val trail = checkNotNull(trails.find(hike.trailId))
            if (dto.trailName != null && !trail.name.contains(dto.trailName)) return@mapNotNull null

            val matchesSkill = hiker?.let { registrations.isSkillEligible(it.profile.skillLevel, hike.difficulty) }
            if (dto.matchingSkillOnly && matchesSkill != true) return@mapNotNull null

            val organizer = checkNotNull(hikers.find(hike.organizerId))
            val point = hike.meetingPoint
            HikeSummary(
                hikeId = hike.id.value.toString(),
                title = hike.title,
                description = hike.description,
                trailId = trail.id.value,
                trailName = trail.name,
                startingPoint = "${point.latitude}, ${point.longitude}",
                organizerName = organizer.profile.name,
                startAt = hike.schedule.startAt.atZone(zone).toOffsetDateTime(),
                expectedDuration = hike.schedule.expectedDuration,
                registrationDeadline = hike.schedule.registrationDeadline.atZone(zone).toOffsetDateTime(),
                capacity = hike.capacity.places,
                remainingSpots = registrations.remainingPlaces(hike.id),
                difficulty = difficulty,
                status = status,
                matchesSkill = matchesSkill,
                mySignUp = hiker?.let { registrations.activeSignUp(hike.id, it.id) }?.let { entry ->
                    SignUpForHikeResult(entry.id.value.toString(), SignUpStatus.valueOf(entry.status.name),
                        if (entry.status == domain.registrations.SignUpStatus.WAITLISTED)
                            registrations.waitlistPosition(hike.id, entry.id) else null)
                },
                meetingPoint = GeoPointDto(point.latitude, point.longitude),
            )
        }.sortedWith(compareBy({ it.startAt.toInstant() }, { it.hikeId }))

        return CommandResult.Success(BrowseHikesResult(results))
    }

    private fun findHiker(actor: ActorContext?): Hiker? {
        if (actor == null || (Role.HIKER !in actor.roles && Role.ORGANIZER !in actor.roles)) return null
        val id = try {
            HikerId(UUID.fromString(actor.userId))
        } catch (_: IllegalArgumentException) {
            return null
        }
        return hikers.find(id)
    }
}

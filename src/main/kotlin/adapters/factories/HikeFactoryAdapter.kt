// SEG3102 Project. Mark Chen, 300354734

package adapters.factories

import domain.hikers.Hiker
import domain.hikes.*
import domain.identity.ActorRef
import domain.trails.GeoPoint
import domain.trails.SeasonPolicy
import domain.trails.Trail
import domain.trails.TrailDataImport
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

/** Gives each new hike a random UUID; the row is written when HikeRepository.save runs. */
@Component
class HikeFactoryAdapter : HikeFactory {
    override fun create(title: String, description: String, schedule: Schedule, capacity: Capacity,
        trail: Trail, snapshot: TrailDataImport, seasons: SeasonPolicy, organizer: Hiker,
        actor: ActorRef, now: Instant, meetingPoint: GeoPoint?): Hike =
        Hike.create(HikeId(UUID.randomUUID()), title, description, schedule, capacity,
            trail, snapshot, seasons, organizer, actor, now, meetingPoint = meetingPoint)
}

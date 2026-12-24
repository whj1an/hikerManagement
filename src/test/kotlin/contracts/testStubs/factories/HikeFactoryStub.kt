// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.factories

import domain.hikers.Hiker
import domain.hikes.*
import domain.identity.ActorRef
import domain.trails.GeoPoint
import domain.trails.SeasonPolicy
import domain.trails.Trail
import domain.trails.TrailDataImport
import java.time.Instant
import java.util.UUID

class HikeFactoryStub : HikeFactory {
    /** Builds a new hike with a random ID. */
    override fun create(title: String, description: String, schedule: Schedule, capacity: Capacity,
        trail: Trail, snapshot: TrailDataImport, seasons: SeasonPolicy, organizer: Hiker,
        actor: ActorRef, now: Instant, meetingPoint: GeoPoint?): Hike =
        Hike.create(HikeId(UUID.randomUUID()), title, description, schedule, capacity,
            trail, snapshot, seasons, organizer, actor, now, meetingPoint = meetingPoint)
}

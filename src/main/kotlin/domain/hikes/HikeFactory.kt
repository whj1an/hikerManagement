/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikes

import domain.hikers.Hiker
import domain.identity.ActorRef
import domain.trails.*
import java.time.Instant

interface HikeFactory {
    fun create(title: String, description: String, schedule: Schedule, capacity: Capacity,
        trail: Trail, snapshot: TrailDataImport, seasons: SeasonPolicy, organizer: Hiker,
        actor: ActorRef, now: Instant,
        /** D3 bonus (hiking map): null means the trail's starting point. */
        meetingPoint: GeoPoint? = null): Hike
}

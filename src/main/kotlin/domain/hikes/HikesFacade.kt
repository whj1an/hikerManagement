/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikes

import domain.common.DomainRejection
import domain.common.DomainRejectionReason.*
import domain.common.requireDomain
import domain.common.DomainOperations
import domain.hikers.HikerRepository
import domain.identity.*
import domain.registrations.HikeRosterFactory
import domain.registrations.HikeRosterRepository
import domain.trails.GeoPoint
import domain.trails.TrailId
import domain.trails.TrailsFacade
import java.time.Instant

class HikesFacade(private val hikes: HikeRepository, private val hikers: HikerRepository,
    private val trails: TrailsFacade, private val factory: HikeFactory,
    private val rosters: HikeRosterRepository, private val rosterFactory: HikeRosterFactory,
    private val operations: DomainOperations) {
    fun find(id: HikeId): Hike? = hikes.findById(id)
    fun all(): List<Hike> = hikes.findAll()
    fun isJoinableAt(hike: Hike, now: Instant): Boolean = hike.isJoinableAt(now)
    fun effectiveStatus(hike: Hike, now: Instant): HikeStatus = hike.effectiveStatus(now)
    fun create(title: String, description: String, trailId: TrailId, schedule: Schedule,
        capacity: Capacity, actor: AuthenticatedActor, now: Instant,
        meetingPoint: GeoPoint? = null): Hike = operations.execute { track ->
        val organizer = hikers.findById(actor.requireHiker()) ?: throw DomainRejection(NOT_FOUND, "Organizer not found")
        val trail = trails.find(trailId) ?: throw DomainRejection(NOT_FOUND, "Trail not found")
        val snapshot = trails.freshSnapshot(now)
        val seasons = trails.currentSeasons()
        HikeSchedulingPolicy().checkCreation(schedule, trail, snapshot, seasons, organizer, now)
        val hike = factory.create(title, description, schedule, capacity, trail, snapshot, seasons, organizer, actor.toActorRef(), now,
            meetingPoint)
        val roster = rosterFactory.create(hike.id, capacity)
        hikes.save(hike); rosters.save(roster)
        track(hike); track(roster)
        hike
    }
    fun close(id: HikeId, system: SystemActor, now: Instant): Boolean = operations.execute { track ->
        val hike = requireNotNull(hikes.findById(id))
        val changed = hike.close(system.toActorRef(), now)
        if (changed) { hikes.save(hike); track(hike) }
        changed
    }
    fun cancel(id: HikeId, reason: CancellationReason, actor: AuthenticatedActor, now: Instant): Int = operations.execute { track ->
        val hike = hikes.findById(id) ?: throw DomainRejection(NOT_FOUND, "Hike not found")
        requireDomain(actor.hikerId == hike.organizerId || Role.ADMINISTRATOR in actor.roles,
            FORBIDDEN, "Only the organizer or an administrator may cancel the hike")
        val roster = requireNotNull(rosters.findByHikeId(id))
        hike.cancel(reason, actor.toActorRef(), now)
        val cancelled = roster.cancelAll(actor.toActorRef(), now)
        hikes.save(hike); rosters.save(roster)
        track(hike); track(roster)
        cancelled.size
    }
}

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
import domain.common.AggregateRoot
import domain.common.DomainEvent
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.trails.*
import java.time.*

enum class HikeStatus { OPEN, FULL, CLOSED, CANCELLED, COMPLETED }
data class Capacity(val places: Int) { init { require(places > 0) } }
data class CancellationReason(val text: String) { init { require(text.isNotBlank()) } }
data class Schedule(val startAt: Instant, val expectedDuration: Duration, val registrationDeadline: Instant) {
    init {
        require(!expectedDuration.isNegative && !expectedDuration.isZero)
        require(registrationDeadline < startAt)
        require(registrationDeadline >= startAt.minus(Duration.ofDays(14)))
    }
    fun localStartDate(zone: ZoneId) = startAt.atZone(zone).toLocalDate()
}
data class LifecycleEvent(val fromStatus: HikeStatus?, val toStatus: HikeStatus,
    val actor: ActorRef, val occurredAt: Instant, val reason: CancellationReason? = null)
data class HikeStateChanged(val hikeId: HikeId, val change: LifecycleEvent,
    override val occurredAt: Instant = change.occurredAt) : DomainEvent

class HikeSchedulingPolicy {
    fun checkCreation(schedule: Schedule, trail: Trail, snapshot: TrailDataImport,
        seasons: SeasonPolicy, organizer: Hiker, now: Instant) {
        require(schedule.registrationDeadline > now) { "Registration deadline must be in the future" }
        requireDomain(snapshot.isFreshAt(now) && trail.lastImportId == snapshot.id && trail.id in snapshot.trailIds,
            TRAIL_DATA_UNAVAILABLE, "Fresh trail data required")
        requireDomain(trail.isUsableForHiking(), TRAIL_NOT_ALLOWED, "Trail does not permit regional hiking")
        val date = schedule.localStartDate(seasons.timeZone)
        requireDomain(seasons.isOpen(trail.openSeason, date), TRAIL_OUT_OF_SEASON, "Trail out of season")
        val certification = organizer.certification
            ?: throw DomainRejection(FORBIDDEN, "Organizer approval is required")
        requireDomain(certification.isValidOn(date), INVALID_CERTIFICATION, "Certificate is not valid on the hike date")
        requireDomain(organizer.canLead(trail.difficulty, date), ORGANIZER_LEVEL_TOO_LOW,
            "Organizer level does not cover the trail difficulty")
    }

    /** D3 bonus (hiking map): the group meets on the trail or close to it. */
    fun checkMeetingPoint(meetingPoint: GeoPoint, trail: Trail) {
        requireDomain(trail.geometry.distanceMetersTo(meetingPoint) <= MAX_MEETING_POINT_DISTANCE_METERS,
            MEETING_POINT_TOO_FAR, "The meeting point must be within 2 km of the trail")
    }

    companion object { const val MAX_MEETING_POINT_DISTANCE_METERS = 2_000.0 }
}

class Hike private constructor(val id: HikeId, val title: String, val description: String,
    val trailId: TrailId, val organizerId: HikerId, val difficulty: TrailDifficulty,
    val schedule: Schedule, val capacity: Capacity,
    /** D3 bonus (hiking map): where the group meets; the trail's starting point unless the organizer chose one. */
    val meetingPoint: GeoPoint,
    override val version: Long = 0) : AggregateRoot() {
    var status = HikeStatus.OPEN
        private set
    var cancellationReason: CancellationReason? = null
        private set
    private val lifecycle = mutableListOf<LifecycleEvent>()
    val lifecycleEvents get() = lifecycle.toList()
    companion object {
        fun create(id: HikeId, title: String, description: String, schedule: Schedule, capacity: Capacity,
            trail: Trail, snapshot: TrailDataImport, seasons: SeasonPolicy, organizer: Hiker,
            actor: ActorRef, now: Instant, policy: HikeSchedulingPolicy = HikeSchedulingPolicy(),
            meetingPoint: GeoPoint? = null): Hike {
            require(title.isNotBlank() && description.isNotBlank())
            policy.checkCreation(schedule, trail, snapshot, seasons, organizer, now)
            val meeting = meetingPoint ?: trail.startingPoint
            policy.checkMeetingPoint(meeting, trail)
            return Hike(id, title, description, trail.id, organizer.id, trail.difficulty, schedule, capacity, meeting).also {
                val change = LifecycleEvent(null, HikeStatus.OPEN, actor, now)
                it.lifecycle.add(change)
                it.record(HikeStateChanged(id, change))
            }
        }

        // SEG3102 Project. Mark Chen, 300354734
        /**
         * Rebuilds a stored hike for the persistence adapter (D3). It applies no creation policy and
         * records no events: the hike was already validated when it was created.
         */
        fun restore(id: HikeId, title: String, description: String, trailId: TrailId, organizerId: HikerId,
            difficulty: TrailDifficulty, schedule: Schedule, capacity: Capacity, status: HikeStatus,
            cancellationReason: CancellationReason?, lifecycle: List<LifecycleEvent>, version: Long,
            meetingPoint: GeoPoint): Hike =
            Hike(id, title, description, trailId, organizerId, difficulty, schedule, capacity, meetingPoint, version).also {
                it.status = status
                it.cancellationReason = cancellationReason
                it.lifecycle.addAll(lifecycle)
            }
    }
    fun effectiveStatus(now: Instant) = if (status != HikeStatus.CANCELLED && now >= schedule.startAt)
        HikeStatus.COMPLETED else status
    fun isJoinableAt(now: Instant) = status in setOf(HikeStatus.OPEN, HikeStatus.FULL) && now < schedule.registrationDeadline
    fun markFull(actor: ActorRef, now: Instant) {
        check(status == HikeStatus.OPEN && isJoinableAt(now))
        transition(HikeStatus.FULL, actor, now)
    }
    fun reopen(actor: ActorRef, now: Instant) {
        check(status == HikeStatus.FULL && isJoinableAt(now))
        transition(HikeStatus.OPEN, actor, now)
    }
    fun close(systemActor: ActorRef, now: Instant): Boolean {
        require(systemActor.kind == ActorKind.SYSTEM)
        require(now >= schedule.registrationDeadline) { "Closure not due" }
        if (effectiveStatus(now) !in setOf(HikeStatus.OPEN, HikeStatus.FULL)) return false
        transition(HikeStatus.CLOSED, systemActor, now)
        return true
    }
    fun cancel(reason: CancellationReason, actor: ActorRef, now: Instant) {
        requireDomain(status != HikeStatus.CANCELLED, HIKE_ALREADY_CANCELLED, "Hike already cancelled")
        requireDomain(now < schedule.startAt, HIKE_ALREADY_STARTED, "Hike already started")
        cancellationReason = reason
        transition(HikeStatus.CANCELLED, actor, now, reason)
    }
    private fun transition(next: HikeStatus, actor: ActorRef, now: Instant, reason: CancellationReason? = null) {
        val change = LifecycleEvent(status, next, actor, now, reason)
        status = next
        lifecycle.add(change)
        record(HikeStateChanged(id, change))
    }
}

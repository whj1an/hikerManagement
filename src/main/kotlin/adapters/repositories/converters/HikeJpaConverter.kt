// SEG3102 Project. Mark Chen, 300354734

package adapters.repositories.converters

import domain.hikers.HikerId
import domain.hikes.*
import domain.trails.GeoPoint
import domain.trails.TrailId
import infrastructure.jpa.entities.common.ActorRefEmbeddable
import infrastructure.jpa.entities.hikes.HikeJpaEntity
import infrastructure.jpa.entities.hikes.LifecycleEventEmbeddable
import java.time.Duration

/** Hike <-> hikes row (and its hike_lifecycle_events rows). The domain object never stays attached to JPA. */
object HikeJpaConverter {
    fun toDomain(row: HikeJpaEntity): Hike = Hike.restore(
        id = HikeId(row.id),
        title = row.title,
        description = row.description,
        trailId = TrailId(row.trailId),
        organizerId = HikerId(row.organizerId),
        difficulty = row.difficulty,
        schedule = Schedule(row.startAt, Duration.ofSeconds(row.expectedDurationSeconds), row.registrationDeadline),
        capacity = Capacity(row.capacity),
        status = row.status,
        cancellationReason = row.cancellationReason?.let(::CancellationReason),
        lifecycle = row.lifecycle.map(::toDomain),
        version = requireNotNull(row.version),
        meetingPoint = GeoPoint(row.meetingLatitude, row.meetingLongitude),
    )

    /** A new row for a hike that was never stored; Hibernate assigns version 0 on insert. */
    fun toNewEntity(hike: Hike) = HikeJpaEntity(
        id = hike.id.value,
        title = hike.title,
        description = hike.description,
        trailId = hike.trailId.value,
        organizerId = hike.organizerId.value,
        difficulty = hike.difficulty,
        startAt = hike.schedule.startAt,
        expectedDurationSeconds = hike.schedule.expectedDuration.seconds,
        registrationDeadline = hike.schedule.registrationDeadline,
        capacity = hike.capacity.places,
        status = hike.status,
        cancellationReason = hike.cancellationReason?.text,
        meetingLatitude = hike.meetingPoint.latitude,
        meetingLongitude = hike.meetingPoint.longitude,
        lifecycle = hike.lifecycleEvents.map(::toEmbeddable).toMutableList(),
    )

    /**
     * Copies the mutable state onto the managed row; Hibernate then bumps the version.
     * Title, trail, organizer and schedule never change after creation, and the lifecycle is
     * append-only, so only the new lifecycle entries are added.
     */
    fun copyInto(hike: Hike, row: HikeJpaEntity) {
        row.status = hike.status
        row.cancellationReason = hike.cancellationReason?.text
        val events = hike.lifecycleEvents
        check(events.size >= row.lifecycle.size) { "The lifecycle history of a hike is append-only" }
        events.drop(row.lifecycle.size).forEach { row.lifecycle.add(toEmbeddable(it)) }
    }

    private fun toDomain(row: LifecycleEventEmbeddable) = LifecycleEvent(
        fromStatus = row.fromStatus,
        toStatus = requireNotNull(row.toStatus) { "Stored lifecycle event has no status" },
        actor = ActorRefJpaConverter.toDomain(ActorRefEmbeddable(row.actorKind, row.actorAccountId, row.actorJobId)),
        occurredAt = requireNotNull(row.occurredAt),
        reason = row.reason?.let(::CancellationReason),
    )

    private fun toEmbeddable(event: LifecycleEvent): LifecycleEventEmbeddable {
        val actor = ActorRefJpaConverter.toEmbeddable(event.actor)
        return LifecycleEventEmbeddable(event.fromStatus, event.toStatus, actor.kind, actor.accountId, actor.jobId,
            event.occurredAt, event.reason?.text)
    }
}

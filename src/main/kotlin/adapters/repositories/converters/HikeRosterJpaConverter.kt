package adapters.repositories.converters

import domain.hikers.HikerId
import domain.hikes.Capacity
import domain.hikes.HikeId
import domain.registrations.*
import infrastructure.jpa.entities.registrations.*

object HikeRosterJpaConverter {
    fun toDomain(row: HikeRosterJpaEntity) = HikeRoster.restore(
        HikeId(row.hikeId), Capacity(row.capacity), requireNotNull(row.version), row.nextSequence,
        row.cancelled, row.entries.map { entry ->
            SignUp.restore(SignUpId(entry.id), HikerId(entry.hikerId), entry.signedUpAt, entry.sequence,
                entry.history.map { change ->
                    SignUpStatusChange(change.status, change.cause, ActorRefJpaConverter.toDomain(change.actor),
                        change.triggeredBy?.let(ActorRefJpaConverter::toDomain), change.occurredAt)
                })
        },
    )

    fun newRow(roster: HikeRoster) =
        HikeRosterJpaEntity(roster.hikeId.value, roster.capacity.places, roster.nextSequence, roster.cancelled)
            .also { copyInto(roster, it) }

    fun copyInto(roster: HikeRoster, row: HikeRosterJpaEntity) {
        row.nextSequence = roster.nextSequence
        row.cancelled = roster.cancelled
        val existing = row.entries.associateBy { it.id }
        roster.signUps.forEach { entry ->
            val stored = existing[entry.id.value] ?: SignUpJpaEntity(
                entry.id.value, row, entry.hikerId.value, entry.signedUpAt, entry.sequence,
            ).also(row.entries::add)
            stored.history.addAll(entry.history.drop(stored.history.size).map { change ->
                SignUpChangeEmbeddable(change.status, change.cause, change.at,
                    ActorRefJpaConverter.toEmbeddable(change.actor),
                    change.triggeredBy?.let(ActorRefJpaConverter::toEmbeddable))
            })
        }
    }
}

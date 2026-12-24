package adapters.repositories.converters

import com.fasterxml.jackson.databind.ObjectMapper
import domain.hikes.HikeId
import domain.notifications.NotificationId
import domain.notifications.ReminderBatch
import domain.notifications.ReminderBatchId
import infrastructure.jpa.entities.notifications.ReminderBatchRow
import java.util.UUID

internal object ReminderBatchJpaConverter {
    private val json = ObjectMapper()

    fun ReminderBatchRow.toDomain() = ReminderBatch(
        ReminderBatchId(id), HikeId(hikeId), hikeDate, ActorRefJpaConverter.toDomain(actor),
        ranAt, weatherWarningIncluded,
        json.readTree(notificationIdsJson).map { NotificationId(UUID.fromString(it.asText())) }.toSet(),
        checkNotNull(version)
    ).also { it.clearEvents() }

    fun fromDomain(batch: ReminderBatch) = ReminderBatchRow(
        batch.id.value, batch.hikeId.value, batch.hikeDate, ActorRefJpaConverter.toEmbeddable(batch.runBy),
        batch.ranAt, batch.weatherWarningIncluded,
        json.writeValueAsString(batch.notificationIds.map { it.value.toString() }.sorted())
    )

    fun copyInto(source: ReminderBatchRow, target: ReminderBatchRow) {
        target.hikeId = source.hikeId
        target.hikeDate = source.hikeDate
        target.actor = source.actor
        target.ranAt = source.ranAt
        target.weatherWarningIncluded = source.weatherWarningIncluded
        target.notificationIdsJson = source.notificationIdsJson
    }
}

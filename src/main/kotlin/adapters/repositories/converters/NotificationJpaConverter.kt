package adapters.repositories.converters

import com.fasterxml.jackson.databind.ObjectMapper
import domain.notifications.*
import domain.identity.*
import java.time.*
import java.util.UUID
import domain.hikers.*
import domain.registrations.SignUpId
import domain.hikes.HikeId
import infrastructure.jpa.entities.notifications.NotificationRow

internal object NotificationJpaConverter {
    private val json = ObjectMapper()

    fun NotificationRow.toDomain() = Notification.restore(
        NotificationId(id), type, HikerId(recipientId), HikeId(hikeId), signUpId?.let(::SignUpId),
        Recipient(EmailAddress.normalized(email)), MessageContent(subject, body), DeduplicationKey(deduplicationKey),
        createdAt, warning?.let { WeatherWarning(it, checkNotNull(forecastDate)) }, cancellationReason,
        status, nextAttemptAt, json.readTree(attemptsJson).map {
            DeliveryAttempt(Instant.parse(it.path("at").asText()), it.path("succeeded").asBoolean(),
                it.path("error").takeUnless { error -> error.isNull }?.asText())
        }, checkNotNull(version)
    )

    fun fromDomain(n: Notification) = NotificationRow(
        n.id.value, n.type, n.recipientId.value, n.hikeId.value, n.signUpId?.value, n.recipient.email.value,
        n.content.subject, n.content.body, n.deduplicationKey.value, n.createdAt, n.weatherWarning?.condition,
        n.weatherWarning?.forecastDate, n.cancellationReason, n.status, n.nextAttemptAt,
        json.writeValueAsString(n.attempts.map { mapOf("at" to it.attemptedAt.toString(), "succeeded" to it.succeeded, "error" to it.errorCode) })
    )

    fun copyInto(source: NotificationRow, target: NotificationRow) {
        target.type = source.type
        target.recipientId = source.recipientId
        target.hikeId = source.hikeId
        target.signUpId = source.signUpId
        target.email = source.email
        target.subject = source.subject
        target.body = source.body
        target.deduplicationKey = source.deduplicationKey
        target.createdAt = source.createdAt
        target.warning = source.warning
        target.forecastDate = source.forecastDate
        target.cancellationReason = source.cancellationReason
        target.status = source.status
        target.nextAttemptAt = source.nextAttemptAt
        target.attemptsJson = source.attemptsJson
    }
}

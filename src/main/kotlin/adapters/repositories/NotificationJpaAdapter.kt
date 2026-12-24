package adapters.repositories

import adapters.repositories.converters.NotificationJpaConverter
import adapters.repositories.converters.NotificationJpaConverter.toDomain
import domain.notifications.*
import infrastructure.jpa.dao.NotificationJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.springframework.dao.DataIntegrityViolationException
import domain.common.ConcurrentUpdateException
import java.time.*

@Component
@Transactional(readOnly = true)
class NotificationJpaAdapter(private val rows: NotificationJpaRepository) : NotificationRepository {
    override fun findById(id: NotificationId) = rows.findById(id.value).orElse(null)?.toDomain()
    override fun findByKey(key: DeduplicationKey) = rows.findByDeduplicationKey(key.value)?.toDomain()
    override fun findDue(now: Instant) = rows.findByStatusInAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
        setOf(DeliveryStatus.PENDING, DeliveryStatus.RETRYING), now
    ).map { it.toDomain() }

    @Transactional
    override fun save(notification: Notification, expectedVersion: Long) {
        val next = NotificationJpaConverter.fromDomain(notification)
        val current = rows.findById(next.id).orElse(null)
        if ((current?.version ?: 0L) != expectedVersion) throw domain.common.ConcurrentUpdateException()
        if (current == null) {
            try {
                rows.saveAndFlush(next)
            } catch (failure: DataIntegrityViolationException) {
                val cause = failure.mostSpecificCause as? java.sql.SQLException
                if (cause?.sqlState == "23505") throw ConcurrentUpdateException()
                throw failure
            }
        } else {
            NotificationJpaConverter.copyInto(next, current)
        }
    }
}

package infrastructure.jpa.dao

import domain.notifications.*
import domain.identity.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.notifications.NotificationRow
import org.springframework.data.jpa.repository.JpaRepository

interface NotificationJpaRepository : JpaRepository<NotificationRow, UUID> {
    fun findByDeduplicationKey(key: String): NotificationRow?
    fun findByStatusInAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(status: Set<DeliveryStatus>, now: Instant): List<NotificationRow>
}

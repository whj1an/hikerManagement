package infrastructure.jpa.dao

import domain.notifications.*
import domain.identity.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.notifications.ReminderBatchRow
import org.springframework.data.jpa.repository.JpaRepository

interface ReminderBatchJpaRepository : JpaRepository<ReminderBatchRow, UUID> {
    fun findByHikeIdAndHikeDate(hikeId: UUID, hikeDate: LocalDate): ReminderBatchRow?
}

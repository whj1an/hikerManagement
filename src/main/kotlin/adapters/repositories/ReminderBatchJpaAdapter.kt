package adapters.repositories

import adapters.repositories.converters.ReminderBatchJpaConverter
import adapters.repositories.converters.ReminderBatchJpaConverter.toDomain
import domain.hikes.HikeId
import domain.notifications.*
import infrastructure.jpa.dao.ReminderBatchJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.springframework.dao.DataIntegrityViolationException
import domain.common.ConcurrentUpdateException
import java.time.*

@Component
@Transactional(readOnly = true)
class ReminderBatchJpaAdapter(private val rows: ReminderBatchJpaRepository) : ReminderBatchRepository {
    override fun findByHike(hikeId: HikeId, hikeDate: LocalDate) =
        rows.findByHikeIdAndHikeDate(hikeId.value, hikeDate)?.toDomain()

    @Transactional
    override fun save(batch: ReminderBatch, expectedVersion: Long) {
        val next = ReminderBatchJpaConverter.fromDomain(batch)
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
            ReminderBatchJpaConverter.copyInto(next, current)
        }
    }
}

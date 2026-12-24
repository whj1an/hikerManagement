package adapters.repositories

import adapters.repositories.converters.TrailDataImportJpaConverter
import adapters.repositories.converters.TrailDataImportJpaConverter.toDomain
import domain.trails.*
import infrastructure.jpa.dao.TrailDataImportJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.*

@Component
@Transactional(readOnly = true)
class TrailDataImportJpaAdapter(private val rows: TrailDataImportJpaRepository) : TrailDataImportRepository {
    override fun findById(id: TrailImportId) = rows.findById(id.value).orElse(null)?.toDomain()
    override fun latestSuccessful() = rows.findFirstByOutcomeOrderByCompletedAtDescIdDesc(ImportOutcome.SUCCEEDED)?.toDomain()

    @Transactional
    override fun save(snapshot: TrailDataImport, expectedVersion: Long) {
        val next = TrailDataImportJpaConverter.fromDomain(snapshot)
        val current = rows.findById(next.id).orElse(null)
        if ((current?.version ?: 0L) != expectedVersion) throw domain.common.ConcurrentUpdateException()
        if (current == null) {
            rows.save(next)
        } else {
            TrailDataImportJpaConverter.copyInto(next, current)
        }
    }
}

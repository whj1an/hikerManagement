package infrastructure.jpa.dao

import domain.trails.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.trails.TrailDataImportRow
import org.springframework.data.jpa.repository.JpaRepository

interface TrailDataImportJpaRepository : JpaRepository<TrailDataImportRow, UUID> {
    fun findFirstByOutcomeOrderByCompletedAtDescIdDesc(outcome: ImportOutcome): TrailDataImportRow?
}

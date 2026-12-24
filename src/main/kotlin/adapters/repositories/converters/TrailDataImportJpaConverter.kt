package adapters.repositories.converters

import com.fasterxml.jackson.databind.ObjectMapper
import domain.trails.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.trails.TrailDataImportRow

internal object TrailDataImportJpaConverter {
    private val json = ObjectMapper()

    fun TrailDataImportRow.toDomain() = TrailDataImport.restore(TrailImportId(id), startedAt, completedAt, outcome,
        json.readTree(trailIdsJson).map { TrailId(it.asText()) }.toSet(), checkNotNull(version))

    fun fromDomain(n: TrailDataImport) = TrailDataImportRow(
        n.id.value, n.startedAt, n.completedAt, n.outcome, json.writeValueAsString(n.trailIds.map { it.value }.sorted())
    )

    fun copyInto(source: TrailDataImportRow, target: TrailDataImportRow) {
        target.startedAt = source.startedAt
        target.completedAt = source.completedAt
        target.outcome = source.outcome
        target.trailIdsJson = source.trailIdsJson
    }
}

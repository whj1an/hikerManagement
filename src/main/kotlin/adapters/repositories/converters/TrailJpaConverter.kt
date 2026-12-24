package adapters.repositories.converters

import com.fasterxml.jackson.databind.ObjectMapper
import domain.trails.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.trails.TrailRow

internal object TrailJpaConverter {
    private val json = ObjectMapper()

    fun TrailRow.toDomain() = Trail(TrailId(id), name, type, surface, difficulty, openSeason, parkingAvailable,
        hikingPermitted, inNationalCapitalRegion, listedInLatestImport, TrailImportId(lastImportId),
        TrailLocation(sector, area), RouteGeometry(json.readTree(geometryJson).map {
            GeoPoint(it.path(0).doubleValue(), it.path(1).doubleValue())
        }), GeoPoint(latitude, longitude), checkNotNull(version))

    fun fromDomain(n: Trail) = TrailRow(
        n.id.value, n.name, n.type, n.surface, n.difficulty, n.openSeason, n.parkingAvailable,
        n.hikingPermitted, n.inNationalCapitalRegion, n.listedInLatestImport, n.lastImportId.value, n.location.sector,
        n.location.area, json.writeValueAsString(n.geometry.points.map { listOf(it.latitude, it.longitude) }),
        n.startingPoint.latitude, n.startingPoint.longitude
    )

    fun copyInto(source: TrailRow, target: TrailRow) {
        target.name = source.name
        target.type = source.type
        target.surface = source.surface
        target.difficulty = source.difficulty
        target.openSeason = source.openSeason
        target.parkingAvailable = source.parkingAvailable
        target.hikingPermitted = source.hikingPermitted
        target.inNationalCapitalRegion = source.inNationalCapitalRegion
        target.listedInLatestImport = source.listedInLatestImport
        target.lastImportId = source.lastImportId
        target.sector = source.sector
        target.area = source.area
        target.geometryJson = source.geometryJson
        target.latitude = source.latitude
        target.longitude = source.longitude
    }
}

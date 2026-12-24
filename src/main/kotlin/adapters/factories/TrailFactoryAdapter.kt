package adapters.factories

import domain.trails.*
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

internal val DEFAULT_SEASON_ID = SeasonPolicyId(UUID.fromString("00000000-0000-0000-0000-000000006001"))

@Component
class TrailFactoryAdapter : TrailFactory {
    override fun create(
        id: TrailId, name: String, type: String, surface: String, difficulty: TrailDifficulty,
        openSeason: OpenSeason, parkingAvailable: Boolean, hikingPermitted: Boolean,
        inNationalCapitalRegion: Boolean, listedInLatestImport: Boolean, lastImportId: TrailImportId,
        location: TrailLocation, geometry: RouteGeometry, startingPoint: GeoPoint
    ) = Trail(id, name, type, surface, difficulty, openSeason, parkingAvailable, hikingPermitted,
        inNationalCapitalRegion, listedInLatestImport, lastImportId, location, geometry, startingPoint)
}

@Component
class TrailDataImportFactoryAdapter : TrailDataImportFactory {
    override fun create(startedAt: Instant) = TrailDataImport(TrailImportId(UUID.randomUUID()), startedAt)
}

@Component
class SeasonPolicyFactoryAdapter : SeasonPolicyFactory {
    override fun create() = SeasonPolicy(DEFAULT_SEASON_ID)
}

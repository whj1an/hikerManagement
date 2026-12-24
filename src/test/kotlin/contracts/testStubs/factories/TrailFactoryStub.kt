// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.factories

import domain.trails.*
import java.time.Instant
import java.util.UUID

class TrailFactoryStub : TrailFactory {
    /** Builds a trail from NCC data. */
    override fun create(id: TrailId, name: String, type: String, surface: String, difficulty: TrailDifficulty,
        openSeason: OpenSeason, parkingAvailable: Boolean, hikingPermitted: Boolean,
        inNationalCapitalRegion: Boolean, listedInLatestImport: Boolean, lastImportId: TrailImportId,
        location: TrailLocation, geometry: RouteGeometry, startingPoint: GeoPoint): Trail =
        Trail(id, name, type, surface, difficulty, openSeason, parkingAvailable, hikingPermitted,
            inNationalCapitalRegion, listedInLatestImport, lastImportId, location, geometry, startingPoint)
}

class TrailDataImportFactoryStub : TrailDataImportFactory {
    /** Starts a new trail data import at the given time. */
    override fun create(startedAt: Instant): TrailDataImport =
        TrailDataImport(TrailImportId(UUID.randomUUID()), startedAt)
}

class SeasonPolicyFactoryStub : SeasonPolicyFactory {
    /** A new season policy with a random ID. */
    override fun create(): SeasonPolicy = SeasonPolicy(SeasonPolicyId(UUID.randomUUID()))
}

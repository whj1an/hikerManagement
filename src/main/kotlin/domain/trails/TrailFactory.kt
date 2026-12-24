/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.trails

import java.time.Instant

interface TrailFactory {
    fun create(id: TrailId, name: String, type: String, surface: String, difficulty: TrailDifficulty,
        openSeason: OpenSeason, parkingAvailable: Boolean, hikingPermitted: Boolean,
        inNationalCapitalRegion: Boolean, listedInLatestImport: Boolean, lastImportId: TrailImportId,
        location: TrailLocation, geometry: RouteGeometry, startingPoint: GeoPoint): Trail
}
interface TrailDataImportFactory { fun create(startedAt: Instant): TrailDataImport }
interface SeasonPolicyFactory { fun create(): SeasonPolicy }

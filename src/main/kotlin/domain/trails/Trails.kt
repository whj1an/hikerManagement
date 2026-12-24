/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.trails

import domain.common.AggregateRoot
import domain.common.DomainEvent
import java.time.*

@JvmInline
value class TrailId(val value: String) { init { require(value.isNotBlank()) } }
enum class TrailDifficulty(val rank: Int) { EASY(0), MODERATE(1), DIFFICULT(2), MOST_DIFFICULT(3) }
enum class OpenSeason { YEAR_ROUND, SUMMER, WINTER }
enum class ImportOutcome { IN_PROGRESS, SUCCEEDED, FAILED }

data class TrailLocation(val sector: String, val area: String) {
    init { require(sector.isNotBlank() && area.isNotBlank()) }
}
data class GeoPoint(val latitude: Double, val longitude: Double) {
    init { require(latitude in -90.0..90.0 && longitude in -180.0..180.0) }

    /** D3 bonus (hiking map): great-circle distance in metres (haversine formula). */
    fun distanceMetersTo(other: GeoPoint): Double {
        val dLat = Math.toRadians(other.latitude - latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val a = Math.sin(dLat / 2).let { it * it } +
            Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(other.latitude)) *
            Math.sin(dLon / 2).let { it * it }
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(a))
    }

    private companion object { const val EARTH_RADIUS_METERS = 6_371_000.0 }
}
class RouteGeometry(points: List<GeoPoint>) {
    val points = points.toList()
    init { require(points.size >= 2) }

    /** D3 bonus (hiking map): distance in metres from a point to the closest point of the route. */
    fun distanceMetersTo(point: GeoPoint): Double = points.minOf { it.distanceMetersTo(point) }
    override fun equals(other: Any?) = other is RouteGeometry && points == other.points
    override fun hashCode() = points.hashCode()
}
class Trail(val id: TrailId, val name: String, val type: String, val surface: String,
    val difficulty: TrailDifficulty, val openSeason: OpenSeason, val parkingAvailable: Boolean,
    val hikingPermitted: Boolean, val inNationalCapitalRegion: Boolean, val listedInLatestImport: Boolean,
    val lastImportId: TrailImportId, val location: TrailLocation, val geometry: RouteGeometry,
    val startingPoint: GeoPoint, override val version: Long = 0) : AggregateRoot() {
    init { require(name.isNotBlank() && type.isNotBlank() && surface.isNotBlank()) }
    fun isUsableForHiking() = hikingPermitted && inNationalCapitalRegion && listedInLatestImport
}

data class TrailImportFinished(val importId: TrailImportId, val outcome: ImportOutcome,
    override val occurredAt: Instant) : DomainEvent
class TrailDataImport(val id: TrailImportId, val startedAt: Instant,
    override val version: Long = 0) : AggregateRoot() {
    var completedAt: Instant? = null
        private set
    var outcome = ImportOutcome.IN_PROGRESS
        private set
    private var importedIds = emptySet<TrailId>()
    val trailIds get() = importedIds.toSet()
    companion object {
        fun restore(
            id: TrailImportId, startedAt: Instant, completedAt: Instant?, outcome: ImportOutcome,
            trailIds: Set<TrailId>, version: Long
        ) = TrailDataImport(id, startedAt, version).also {
            it.completedAt = completedAt
            it.outcome = outcome
            it.importedIds = trailIds.toSet()
        }
    }

    fun succeed(trailIds: Set<TrailId>, now: Instant) {
        check(outcome == ImportOutcome.IN_PROGRESS)
        require(now >= startedAt)
        importedIds = trailIds.toSet()
        completedAt = now
        outcome = ImportOutcome.SUCCEEDED
        record(TrailImportFinished(id, outcome, now))
    }
    fun fail(now: Instant) {
        check(outcome == ImportOutcome.IN_PROGRESS)
        require(now >= startedAt)
        outcome = ImportOutcome.FAILED
        record(TrailImportFinished(id, outcome, now))
    }
    fun isFreshAt(now: Instant, maxAge: Duration = Duration.ofDays(7)): Boolean {
        require(!maxAge.isNegative)
        return completedAt?.let { outcome == ImportOutcome.SUCCEEDED && now >= it && now <= it.plus(maxAge) } ?: false
    }
}

data class SeasonWindow(val season: OpenSeason, val startsOn: MonthDay, val endsOn: MonthDay) {
    init { require(season != OpenSeason.YEAR_ROUND) }
    fun contains(date: LocalDate): Boolean {
        val day = MonthDay.from(date)
        return if (startsOn <= endsOn) day >= startsOn && day <= endsOn else day >= startsOn || day <= endsOn
    }
}
class SeasonPolicy(val id: SeasonPolicyId, val timeZone: ZoneId = ZoneId.of("America/Toronto"),
    windows: List<SeasonWindow> = listOf(
        SeasonWindow(OpenSeason.SUMMER, MonthDay.of(4, 1), MonthDay.of(11, 30)),
        SeasonWindow(OpenSeason.WINTER, MonthDay.of(12, 1), MonthDay.of(3, 31))),
    override val version: Long = 0) : AggregateRoot() {
    val windows = windows.toList()
    init { require(windows.map { it.season }.toSet() == setOf(OpenSeason.SUMMER, OpenSeason.WINTER)); require(windows.size == 2) }
    fun isOpen(season: OpenSeason, localDate: LocalDate) = season == OpenSeason.YEAR_ROUND ||
        windows.single { it.season == season }.contains(localDate)
}

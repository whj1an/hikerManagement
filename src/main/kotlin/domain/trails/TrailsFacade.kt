/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.trails

import domain.common.DomainRejection
import domain.common.DomainRejectionReason.TRAIL_DATA_UNAVAILABLE
import domain.common.requireDomain
import java.time.Instant

class TrailsFacade(private val trails: TrailRepository, private val imports: TrailDataImportRepository,
    private val seasons: SeasonPolicyRepository) {
    fun find(id: TrailId): Trail? = trails.findById(id)
    fun all(): List<Trail> = trails.findAll()
    fun currentSeasons(): SeasonPolicy = seasons.current()
    fun freshSnapshot(now: Instant): TrailDataImport {
        val snapshot = imports.latestSuccessful()
            ?: throw DomainRejection(TRAIL_DATA_UNAVAILABLE, "Trail data unavailable")
        requireDomain(snapshot.isFreshAt(now), TRAIL_DATA_UNAVAILABLE, "Trail data stale")
        return snapshot
    }
}

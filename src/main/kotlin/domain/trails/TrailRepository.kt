/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.trails

interface TrailRepository {
    fun findById(id: TrailId): Trail?
    fun findAll(): List<Trail>
    /** Imports replace projections; absent trails are retained as unlisted. */
    fun save(trail: Trail, expectedVersion: Long = trail.version)
}
interface TrailDataImportRepository {
    fun findById(id: TrailImportId): TrailDataImport?
    fun latestSuccessful(): TrailDataImport?
    fun save(snapshot: TrailDataImport, expectedVersion: Long = snapshot.version)
}
interface SeasonPolicyRepository {
    fun current(): SeasonPolicy
    fun save(policy: SeasonPolicy, expectedVersion: Long = policy.version)
}

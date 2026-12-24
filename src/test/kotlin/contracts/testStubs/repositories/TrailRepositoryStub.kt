// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.repositories

import domain.trails.*

class TrailRepositoryStub : TrailRepository {
    private val trails = linkedMapOf<TrailId, Trail>()

    /** Finds a trail by ID. */
    override fun findById(id: TrailId): Trail? = trails[id]
    /** All stored trails. */
    override fun findAll(): List<Trail> = trails.values.toList()
    /** Stores or replaces the trail. */
    override fun save(trail: Trail, expectedVersion: Long) { trails[trail.id] = trail }
}

/** "Latest" means the most recently recorded successful import, as the NCC import job would leave it. */
class TrailDataImportRepositoryStub : TrailDataImportRepository {
    private val imports = linkedMapOf<TrailImportId, TrailDataImport>()

    /** Finds an import by ID. */
    override fun findById(id: TrailImportId): TrailDataImport? = imports[id]
    /** The most recently saved successful import. */
    override fun latestSuccessful(): TrailDataImport? =
        imports.values.lastOrNull { it.outcome == ImportOutcome.SUCCEEDED }
    /** Stores the import. */
    override fun save(snapshot: TrailDataImport, expectedVersion: Long) {
        imports.remove(snapshot.id)
        imports[snapshot.id] = snapshot
    }
}

class SeasonPolicyRepositoryStub(private var policy: SeasonPolicy) : SeasonPolicyRepository {
    /** The current season policy. */
    override fun current(): SeasonPolicy = policy
    /** Replaces the season policy. */
    override fun save(policy: SeasonPolicy, expectedVersion: Long) { this.policy = policy }
}

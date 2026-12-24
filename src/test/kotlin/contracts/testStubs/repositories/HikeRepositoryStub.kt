// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.repositories

import domain.hikes.Hike
import domain.hikes.HikeId
import domain.hikes.HikeRepository

class HikeRepositoryStub : HikeRepository {
    private val hikes = linkedMapOf<HikeId, Hike>()

    /** Finds a hike by ID. */
    override fun findById(id: HikeId): Hike? = hikes[id]
    /** All stored hikes. */
    override fun findAll(): List<Hike> = hikes.values.toList()
    /** Stores or replaces the hike. */
    override fun save(hike: Hike, expectedVersion: Long) { hikes[hike.id] = hike }
}

// SEG3102 Project. Mark Chen, 300354734

package infrastructure.jpa.dao

import infrastructure.jpa.entities.hikes.HikeJpaEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HikeJpaRepository : JpaRepository<HikeJpaEntity, UUID> {
    /** Every hike with its lifecycle history loaded in the same query (no N+1 for Browse Hikes). */
    @EntityGraph(attributePaths = ["lifecycle"])
    fun findAllByOrderByStartAtAscIdAsc(): List<HikeJpaEntity>
}

// SEG3102 Project. Mark Chen, 300354734

package adapters.repositories

import adapters.repositories.converters.HikeJpaConverter
import domain.common.ConcurrentUpdateException
import domain.hikes.Hike
import domain.hikes.HikeId
import domain.hikes.HikeRepository
import infrastructure.jpa.dao.HikeJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

/**
 * HikeRepository on PostgreSQL. Reads return detached domain objects; a save checks the
 * expected version and joins the transaction opened by the TransactionRunner.
 */
@Component
class HikeJpaAdapter(private val rows: HikeJpaRepository) : HikeRepository {
    @Transactional(readOnly = true)
    override fun findById(id: HikeId): Hike? = rows.findById(id.value).orElse(null)?.let(HikeJpaConverter::toDomain)

    /** Ordered by start time, then ID, the order Browse Hikes shows. */
    @Transactional(readOnly = true)
    override fun findAll(): List<Hike> = rows.findAllByOrderByStartAtAscIdAsc().map(HikeJpaConverter::toDomain)

    @Transactional
    override fun save(hike: Hike, expectedVersion: Long) {
        val row = rows.findById(hike.id.value).orElse(null)
        if (row == null) {
            if (expectedVersion != 0L) throw ConcurrentUpdateException()
            rows.save(HikeJpaConverter.toNewEntity(hike))
        } else {
            if (row.version != expectedVersion) throw ConcurrentUpdateException()
            HikeJpaConverter.copyInto(hike, row)
        }
    }
}

package adapters.repositories

import adapters.repositories.converters.TrailJpaConverter
import adapters.repositories.converters.TrailJpaConverter.toDomain
import domain.trails.*
import infrastructure.jpa.dao.TrailJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.*

@Component
@Transactional(readOnly = true)
class TrailJpaAdapter(private val rows: TrailJpaRepository) : TrailRepository {
    override fun findById(id: TrailId) = rows.findById(id.value).orElse(null)?.toDomain()
    override fun findAll() = rows.findAll().map { it.toDomain() }

    @Transactional
    override fun save(trail: Trail, expectedVersion: Long) {
        val next = TrailJpaConverter.fromDomain(trail)
        val current = rows.findById(next.id).orElse(null)
        if ((current?.version ?: 0L) != expectedVersion) throw domain.common.ConcurrentUpdateException()
        if (current == null) {
            rows.save(next)
        } else {
            TrailJpaConverter.copyInto(next, current)
        }
    }
}

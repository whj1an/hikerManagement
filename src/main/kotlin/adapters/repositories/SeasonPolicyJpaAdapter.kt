package adapters.repositories

import adapters.repositories.converters.SeasonPolicyJpaConverter
import adapters.repositories.converters.SeasonPolicyJpaConverter.toDomain
import adapters.factories.DEFAULT_SEASON_ID
import domain.trails.*
import infrastructure.jpa.dao.SeasonPolicyJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.*

@Component
@Transactional(readOnly = true)
class SeasonPolicyJpaAdapter(private val rows: SeasonPolicyJpaRepository) : SeasonPolicyRepository {
    override fun current() = checkNotNull(rows.findById(DEFAULT_SEASON_ID.value).orElse(null)).toDomain()

    @Transactional
    override fun save(policy: SeasonPolicy, expectedVersion: Long) {
        val next = SeasonPolicyJpaConverter.fromDomain(policy)
        require(next.id == DEFAULT_SEASON_ID.value)
        val current = rows.findById(next.id).orElse(null)
        if ((current?.version ?: 0L) != expectedVersion) throw domain.common.ConcurrentUpdateException()
        if (current == null) {
            rows.save(next)
        } else {
            SeasonPolicyJpaConverter.copyInto(next, current)
        }
    }
}

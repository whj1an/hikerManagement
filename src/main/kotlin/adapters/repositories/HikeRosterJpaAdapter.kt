package adapters.repositories

import adapters.repositories.converters.HikeRosterJpaConverter
import domain.common.ConcurrentUpdateException
import domain.hikes.HikeId
import domain.registrations.HikeRoster
import domain.registrations.HikeRosterRepository
import domain.registrations.SignUpId
import infrastructure.jpa.dao.HikeRosterJpaRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class HikeRosterJpaAdapter(
    private val rows: HikeRosterJpaRepository,
    private val entityManager: EntityManager,
) : HikeRosterRepository {
    @Transactional(readOnly = true)
    override fun findByHikeId(hikeId: HikeId): HikeRoster? =
        rows.findById(hikeId.value).orElse(null)?.let(HikeRosterJpaConverter::toDomain)

    @Transactional(readOnly = true)
    override fun findBySignUpId(signUpId: SignUpId): HikeRoster? =
        rows.findBySignUpId(signUpId.value)?.let(HikeRosterJpaConverter::toDomain)

    @Transactional
    override fun save(roster: HikeRoster, expectedVersion: Long) {
        val row = rows.findForUpdate(roster.hikeId.value)
        if (row == null) {
            if (expectedVersion != 0L) throw ConcurrentUpdateException()
            rows.save(HikeRosterJpaConverter.newRow(roster))
            return
        }
        if (row.version != expectedVersion) throw ConcurrentUpdateException()
        // A cancellation can change only child history. It still advances the roster version.
        if (row.nextSequence == roster.nextSequence && row.cancelled == roster.cancelled) {
            entityManager.lock(row, LockModeType.PESSIMISTIC_FORCE_INCREMENT)
        }
        HikeRosterJpaConverter.copyInto(roster, row)
    }
}

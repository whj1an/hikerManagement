package infrastructure.jpa.dao

import infrastructure.jpa.entities.registrations.HikeRosterJpaEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface HikeRosterJpaRepository : JpaRepository<HikeRosterJpaEntity, UUID> {
    @Query("select s.roster from SignUpJpaEntity s where s.id = :id")
    fun findBySignUpId(id: UUID): HikeRosterJpaEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from HikeRosterJpaEntity r where r.hikeId = :id")
    fun findForUpdate(id: UUID): HikeRosterJpaEntity?
}

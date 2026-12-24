// SEG3102 Project. Haojian Wang, 300411829

package infrastructure.jpa.dao

import infrastructure.jpa.entities.hikers.HikerJpaEntity
import infrastructure.jpa.entities.hikers.InvitationJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HikerJpaRepository : JpaRepository<HikerJpaEntity, UUID> {
    fun findByEmail(email: String): HikerJpaEntity?
}

interface InvitationJpaRepository : JpaRepository<InvitationJpaEntity, String>

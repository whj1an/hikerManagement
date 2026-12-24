// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package infrastructure.jpa.dao

import infrastructure.jpa.entities.identity.SessionJpaEntity
import infrastructure.jpa.entities.identity.UserAccountJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UserAccountJpaRepository : JpaRepository<UserAccountJpaEntity, UUID> {
    fun findByLoginEmail(loginEmail: String): UserAccountJpaEntity?
    fun findByHikerId(hikerId: UUID): UserAccountJpaEntity?
}

interface SessionJpaRepository : JpaRepository<SessionJpaEntity, UUID>

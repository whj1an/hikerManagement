package infrastructure.jpa.dao

import domain.trails.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.trails.SeasonPolicyRow
import org.springframework.data.jpa.repository.JpaRepository

interface SeasonPolicyJpaRepository : JpaRepository<SeasonPolicyRow, UUID>

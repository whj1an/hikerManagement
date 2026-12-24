package infrastructure.jpa.dao

import domain.trails.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.trails.TrailRow
import org.springframework.data.jpa.repository.JpaRepository

interface TrailJpaRepository : JpaRepository<TrailRow, String>

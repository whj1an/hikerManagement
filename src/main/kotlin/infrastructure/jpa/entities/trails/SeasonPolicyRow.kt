package infrastructure.jpa.entities.trails

import domain.trails.*
import java.time.*
import java.util.UUID
import jakarta.persistence.*

@Entity
@Table(name = "season_policy")
class SeasonPolicyRow(
    @Id val id: UUID,
    @Column(name = "time_zone", nullable = false, columnDefinition = "text")
    var timeZone: String,
    @Column(name = "windows_json", nullable = false, columnDefinition = "text")
    var windowsJson: String,
    @Version var version: Long? = null
)

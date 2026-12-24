package infrastructure.jpa.entities.trails

import domain.trails.*
import java.time.*
import java.util.UUID
import jakarta.persistence.*

@Entity
@Table(name = "trail_imports")
class TrailDataImportRow(
    @Id val id: UUID,
    @Column(name = "started_at", nullable = false)
    var startedAt: Instant,
    @Column(name = "completed_at", nullable = true)
    var completedAt: Instant?,
    @Enumerated(EnumType.STRING) @Column(name = "outcome", nullable = false)
    var outcome: ImportOutcome,
    @Column(name = "trail_ids_json", nullable = false, columnDefinition = "text")
    var trailIdsJson: String,
    @Version var version: Long? = null
)

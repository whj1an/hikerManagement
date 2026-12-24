package infrastructure.jpa.entities.trails

import domain.trails.*
import java.time.*
import java.util.UUID
import jakarta.persistence.*

@Entity
@Table(name = "trails")
class TrailRow(
    @Id val id: String,
    @Column(name = "name", nullable = false, columnDefinition = "text")
    var name: String,
    @Column(name = "type", nullable = false, columnDefinition = "text")
    var type: String,
    @Column(name = "surface", nullable = false, columnDefinition = "text")
    var surface: String,
    @Enumerated(EnumType.STRING) @Column(name = "difficulty", nullable = false)
    var difficulty: TrailDifficulty,
    @Enumerated(EnumType.STRING) @Column(name = "open_season", nullable = false)
    var openSeason: OpenSeason,
    @Column(name = "parking_available", nullable = false)
    var parkingAvailable: Boolean,
    @Column(name = "hiking_permitted", nullable = false)
    var hikingPermitted: Boolean,
    @Column(name = "in_national_capital_region", nullable = false)
    var inNationalCapitalRegion: Boolean,
    @Column(name = "listed_in_latest_import", nullable = false)
    var listedInLatestImport: Boolean,
    @Column(name = "last_import_id", nullable = false)
    var lastImportId: UUID,
    @Column(name = "sector", nullable = false, columnDefinition = "text")
    var sector: String,
    @Column(name = "area", nullable = false, columnDefinition = "text")
    var area: String,
    @Column(name = "geometry_json", nullable = false, columnDefinition = "text")
    var geometryJson: String,
    @Column(name = "latitude", nullable = false)
    var latitude: Double,
    @Column(name = "longitude", nullable = false)
    var longitude: Double,
    @Version var version: Long? = null
)

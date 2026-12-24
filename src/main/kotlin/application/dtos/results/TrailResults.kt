// SEG3102 Project. Mark Chen, 300354734

package application.dtos.results

import application.dtos.queries.GeoPointDto
import application.dtos.queries.TrailDifficulty

enum class TrailSeason { YEAR_ROUND, SUMMER, WINTER }

/** A trail an organizer can schedule a hike on (input to Create Hike). */
data class TrailSummary(
    val trailId: String,
    val name: String,
    val difficulty: TrailDifficulty,
    val openSeason: TrailSeason,
    val sector: String,
    val area: String,
)

data class ListTrailsResult(val trails: List<TrailSummary>)

/** D3 bonus (hiking map): the route of a trail, in order, and its starting point. */
data class TrailRouteResult(
    val trailId: String,
    val name: String,
    val startingPoint: GeoPointDto,
    val route: List<GeoPointDto>,
)

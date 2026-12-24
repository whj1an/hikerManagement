// SEG3102 Project. Mark Chen, 300354734

package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.GeoPointDto
import application.dtos.results.TrailRouteResult
import application.usecases.ViewTrailRoute
import domain.trails.GeoPoint
import domain.trails.TrailId
import domain.trails.TrailsFacade

class ViewTrailRouteImpl(private val trails: TrailsFacade) : ViewTrailRoute {
    override fun viewTrailRoute(trailId: String): CommandResult<TrailRouteResult> {
        val id = input { TrailId(trailId) } ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid trail ID")
        val trail = trails.find(id) ?: return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Trail not found")
        return CommandResult.Success(
            TrailRouteResult(
                trailId = trail.id.value,
                name = trail.name,
                startingPoint = trail.startingPoint.toDto(),
                route = trail.geometry.points.map { it.toDto() },
            )
        )
    }

    private fun GeoPoint.toDto() = GeoPointDto(latitude, longitude)
}

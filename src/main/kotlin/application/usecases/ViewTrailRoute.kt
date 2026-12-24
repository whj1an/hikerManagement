// SEG3102 Project. Mark Chen, 300354734

package application.usecases

import application.common.CommandResult
import application.dtos.results.TrailRouteResult

interface ViewTrailRoute {
    /**
     * D3 bonus (hiking map): the route of an NCC trail and its starting point, to draw the trail on a map
     * wherever a trail is presented. Public, like Browse Hikes: the routes are published NCC open data.
     */
    fun viewTrailRoute(trailId: String): CommandResult<TrailRouteResult>
}

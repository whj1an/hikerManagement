// SEG3102 Project. Mark Chen, 300354734

package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.TrailDifficulty
import application.dtos.results.ListTrailsResult
import application.dtos.results.TrailSeason
import application.dtos.results.TrailSummary
import application.usecases.ListTrails
import domain.trails.TrailsFacade

class ListTrailsImpl(
    private val trails: TrailsFacade,
    private val actors: AuthenticatedActorResolver,
) : ListTrails {
    override fun listTrails(actor: ActorContext): CommandResult<ListTrailsResult> {
        actors.resolve(actor) ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        val usable = trails.all()
            .filter { it.isUsableForHiking() }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id.value }))
            .map {
                TrailSummary(
                    trailId = it.id.value,
                    name = it.name,
                    difficulty = TrailDifficulty.valueOf(it.difficulty.name),
                    openSeason = TrailSeason.valueOf(it.openSeason.name),
                    sector = it.location.sector,
                    area = it.location.area,
                )
            }
        return CommandResult.Success(ListTrailsResult(usable))
    }
}

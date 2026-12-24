// SEG3102 Project. Mark Chen, 300354734

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.results.ListTrailsResult

interface ListTrails {
    /**
     * D3 query supporting UC10 Create Hike: the trails an organizer can choose from, i.e. the NCC
     * trails of the latest import that permit regional hiking. Requires a signed-in user.
     */
    fun listTrails(actor: ActorContext): CommandResult<ListTrailsResult>
}

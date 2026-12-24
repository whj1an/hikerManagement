// SEG3102 Project. Mark Chen, 300354734

package adapters.web

import application.common.ActorContext
import application.usecases.ListTrails
import application.usecases.ViewTrailRoute
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Trails an organizer can pick on the Create Hike form. Requires a signed-in user. */
@RestController
@RequestMapping("/api/trails")
class TrailController(private val listTrails: ListTrails, private val viewTrailRoute: ViewTrailRoute) {
    @GetMapping
    fun list(@RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) return unauthenticated()
        return listTrails.listTrails(actor).toResponse { it.trails }
    }

    /** D3 bonus (hiking map): the route of a trail, for the maps. Public, like Browse Hikes. */
    @GetMapping("/{trailId}/route")
    fun route(@PathVariable trailId: String): ResponseEntity<Any> =
        viewTrailRoute.viewTrailRoute(trailId).toResponse { it }
}

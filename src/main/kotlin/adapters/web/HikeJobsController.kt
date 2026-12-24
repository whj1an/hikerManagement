package adapters.web

import application.common.ActorContext
import application.usecases.RunHikeJobs
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/hike-jobs")
class HikeJobsController(private val jobs: RunHikeJobs) {
    @PostMapping("/close")
    fun close(@RequestAttribute(name = HikeController.ACTOR, required = false)
        actor: ActorContext?): ResponseEntity<Any> =
        if (actor == null) unauthenticated() else jobs.closeDue(actor).toResponse { it }

    @PostMapping("/remind")
    fun remind(@RequestAttribute(name = HikeController.ACTOR, required = false)
        actor: ActorContext?): ResponseEntity<Any> =
        if (actor == null) unauthenticated() else jobs.remindDue(actor).toResponse { it }
}

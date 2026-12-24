package adapters.web

import application.common.ActorContext
import application.dtos.queries.SignUpCancelDto
import application.dtos.queries.SignUpCreateDto
import application.usecases.CancelSignUp
import application.usecases.SignUpForHike
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
class RegistrationController(private val signUp: SignUpForHike, private val cancel: CancelSignUp) {
    @PostMapping("/hikes/{hikeId}/sign-ups")
    fun signUp(@PathVariable hikeId: String,
        @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) return unauthenticated()
        return signUp.signUpForHike(SignUpCreateDto(hikeId), actor).toResponse(HttpStatus.CREATED) { it }
    }

    @DeleteMapping("/sign-ups/{signUpId}")
    fun cancel(@PathVariable signUpId: String,
        @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) return unauthenticated()
        return cancel.cancelSignUp(SignUpCancelDto(signUpId), actor).toResponse { it }
    }
}

// SEG3102 Project. Haojian Wang, 300411829

package adapters.web

import application.common.ActorContext
import application.dtos.queries.CertificationCreateDto
import application.dtos.queries.HikerCreateDto
import application.dtos.queries.HikerProfileInput
import application.dtos.queries.HikerUpdateDto
import application.dtos.queries.LeaderCertificationInput
import application.dtos.queries.MembershipStatus
import application.dtos.queries.MembershipStatusDto
import application.usecases.RegisterHiker
import application.usecases.UpdateHiker
import application.usecases.ViewHiker
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

// Body of the membership request. The hiker ID is in the URL.
data class MembershipStatusRequest(val membershipStatus: MembershipStatus)

// REST API for Register Hiker and Update Hiker.
// Each method calls one use case. The use cases check who is allowed.
// The signed-in user is in the "actorContext" request attribute, set by the security filter (Member 1).
@RestController
@RequestMapping("/api/hikers")
class HikerController(
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val viewHiker: ViewHiker
) {
    // Register Hiker. Anyone can call it, with an invitation code.
    @PostMapping
    fun register(@RequestBody body: HikerCreateDto): ResponseEntity<Any> {
        val result = registerHiker.registerHiker(body)
        return result.toResponse(HttpStatus.CREATED) { it }
    }

    // Shows one hiker's profile.
    @GetMapping("/{hikerId}")
    fun view(@PathVariable hikerId: String,
             @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) {
            return unauthenticated()
        }
        val result = viewHiker.viewHiker(hikerId, actor)
        return result.toResponse { it }
    }

    // Finds a hiker by email, for the administrator. Example: GET /api/hikers?email=hiker@cairn.test
    @GetMapping(params = ["email"])
    fun findByEmail(@RequestParam email: String,
                    @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) {
            return unauthenticated()
        }
        val result = viewHiker.findHikerByEmail(email, actor)
        return result.toResponse { it }
    }

    // Changes the profile.
    @PutMapping("/{hikerId}/profile")
    fun updateProfile(@PathVariable hikerId: String,
                      @RequestBody profile: HikerProfileInput,
                      @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) {
            return unauthenticated()
        }
        val dto = HikerUpdateDto(hikerId, profile)
        val result = updateHiker.updateHiker(dto, actor)
        return result.toResponse { it }
    }

    // Changes the membership status. Administrator only.
    @PutMapping("/{hikerId}/membership")
    fun updateMembership(@PathVariable hikerId: String,
                         @RequestBody body: MembershipStatusRequest,
                         @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) {
            return unauthenticated()
        }
        val dto = MembershipStatusDto(hikerId, body.membershipStatus)
        val result = updateHiker.updateMembershipStatus(dto, actor)
        return result.toResponse { it }
    }

    // Records a leader certification. Administrator only.
    @PutMapping("/{hikerId}/certification")
    fun recordCertification(@PathVariable hikerId: String,
                            @RequestBody certification: LeaderCertificationInput,
                            @RequestAttribute(name = HikeController.ACTOR, required = false) actor: ActorContext?): ResponseEntity<Any> {
        if (actor == null) {
            return unauthenticated()
        }
        val dto = CertificationCreateDto(hikerId, certification)
        val result = updateHiker.recordLeaderCertification(dto, actor)
        return result.toResponse { it }
    }
}

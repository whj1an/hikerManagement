/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.registrations

import domain.common.DomainRejection
import domain.common.DomainRejectionReason.*
import domain.common.requireDomain
import domain.common.DomainOperations
import domain.hikers.HikerRepository
import domain.hikers.SkillLevel
import domain.hikes.*
import domain.identity.AuthenticatedActor
import domain.identity.SystemActor
import domain.trails.TrailDifficulty
import java.time.Instant

data class RegistrationCancellation(
    val hikeStatus: HikeStatus,
    val promoted: List<SignUpPromoted>,
    val removed: List<WaitlistEntryRemoved>,
)

class RegistrationsFacade(private val rosters: HikeRosterRepository, private val hikes: HikeRepository,
    private val hikers: HikerRepository, private val ids: SignUpIdFactory,
    private val operations: DomainOperations, private val eligibility: SkillEligibilityPolicy = SkillEligibilityPolicy()) {
    fun find(hikeId: HikeId) = rosters.findByHikeId(hikeId)
    fun activeSignUp(hikeId: HikeId, hikerId: domain.hikers.HikerId): SignUp? =
        rosters.findByHikeId(hikeId)?.activeSignUpOf(hikerId)

    fun isSkillEligible(skill: SkillLevel, difficulty: TrailDifficulty): Boolean =
        eligibility.isEligible(skill, difficulty)
    fun remainingPlaces(hikeId: HikeId): Int =
        requireNotNull(rosters.findByHikeId(hikeId)).remainingPlaces()
    fun waitlistPosition(hikeId: HikeId, signUpId: SignUpId): Int? =
        requireNotNull(rosters.findByHikeId(hikeId)).waitlistPosition(signUpId)
    fun signUp(hikeId: HikeId, actor: AuthenticatedActor, now: Instant): SignUp = operations.execute { track ->
        val hiker = hikers.findById(actor.requireHiker()) ?: throw DomainRejection(NOT_FOUND, "Hiker not found")
        val hike = hikes.findById(hikeId) ?: throw DomainRejection(NOT_FOUND, "Hike not found")
        requireDomain(hike.status != HikeStatus.CANCELLED, HIKE_NOT_JOINABLE, "Hike is cancelled")
        requireDomain(hike.isJoinableAt(now), REGISTRATION_CLOSED, "Registration closed")
        requireDomain(hiker.id != hike.organizerId, FORBIDDEN, "Leader cannot occupy a participant place")
        val roster = requireNotNull(rosters.findByHikeId(hikeId))
        val id = roster.signUp(ids.nextId(), hiker.id, AdmissionFacts(hiker.membership.status, hiker.profile.skillLevel,
            hike.difficulty), actor.toActorRef(), now, eligibility)
        if (roster.remainingPlaces() == 0 && hike.status == HikeStatus.OPEN) {
            hike.markFull(actor.toActorRef(), now); hikes.save(hike); track(hike)
        }
        rosters.save(roster); track(roster)
        roster.signUps.single { it.id == id }
    }
    fun cancel(id: SignUpId, actor: AuthenticatedActor, system: SystemActor, now: Instant): HikeStatus =
        cancelWithOutcome(id, actor, system, now).hikeStatus

    fun cancelWithOutcome(id: SignUpId, actor: AuthenticatedActor, system: SystemActor,
        now: Instant): RegistrationCancellation = operations.execute { track ->
        val roster = rosters.findBySignUpId(id) ?: throw DomainRejection(NOT_FOUND, "Sign-up not found")
        val entry = roster.signUps.single { it.id == id }
        requireDomain(entry.hikerId == actor.requireHiker(), FORBIDDEN, "Only the sign-up owner may cancel")
        val hike = hikes.findById(roster.hikeId) ?: throw DomainRejection(NOT_FOUND, "Hike not found")
        requireDomain(hike.isJoinableAt(now), REGISTRATION_CLOSED, "Registration closed")
        val previousEventCount = roster.pendingEvents.size
        roster.cancel(id, actor.toActorRef(), system, now) { hikerId ->
            hikers.findById(hikerId)?.let {
                eligibility.canJoin(AdmissionFacts(it.membership.status, it.profile.skillLevel, hike.difficulty))
            } ?: false
        }
        if (roster.remainingPlaces() > 0 && hike.status == HikeStatus.FULL) {
            hike.reopen(actor.toActorRef(), now); hikes.save(hike); track(hike)
        }
        rosters.save(roster); track(roster)
        val events = roster.pendingEvents.drop(previousEventCount)
        RegistrationCancellation(hike.effectiveStatus(now), events.filterIsInstance<SignUpPromoted>(),
            events.filterIsInstance<WaitlistEntryRemoved>().filter { it.ineligible })
    }
}

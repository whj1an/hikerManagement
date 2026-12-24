/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.registrations

import domain.common.DomainRejectionReason.*
import domain.common.requireDomain
import domain.common.AggregateRoot
import domain.hikers.*
import domain.hikes.*
import domain.identity.ActorRef
import domain.identity.SystemActor
import domain.trails.TrailDifficulty
import java.time.Instant

enum class SignUpStatus { CONFIRMED, WAITLISTED, CANCELLED }
enum class StatusChangeCause { SIGNED_UP, WAITLISTED, PROMOTED, CANCELLED_BY_HIKER, INELIGIBLE_AT_PROMOTION, HIKE_CANCELLED }
data class AdmissionFacts(val membershipStatus: MembershipStatus, val skillLevel: SkillLevel,
    val hikeDifficulty: TrailDifficulty)
class SkillEligibilityPolicy {
    fun isEligible(skill: SkillLevel, difficulty: TrailDifficulty) = difficulty.rank <= skill.rank + 1
    fun canJoin(admission: AdmissionFacts) = admission.membershipStatus == MembershipStatus.ACTIVE &&
        isEligible(admission.skillLevel, admission.hikeDifficulty)
}
data class SignUpStatusChange(val status: SignUpStatus, val cause: StatusChangeCause, val actor: ActorRef,
    val triggeredBy: ActorRef?, val at: Instant)
class SignUp internal constructor(val id: SignUpId, val hikerId: HikerId, val signedUpAt: Instant,
    val sequence: Long, initialChange: SignUpStatusChange) {
    var status = initialChange.status
        private set
    private val changes = mutableListOf(initialChange)
    val history get() = changes.toList()
    companion object {
        fun restore(id: SignUpId, hikerId: HikerId, signedUpAt: Instant,
            sequence: Long, history: List<SignUpStatusChange>): SignUp =
            SignUp(id, hikerId, signedUpAt, sequence, history.first()).also { entry ->
                history.drop(1).forEach(entry::change)
            }
    }

    fun isActive() = status != SignUpStatus.CANCELLED
    internal fun change(change: SignUpStatusChange) {
        check(isActive())
        status = change.status
        changes.add(change)
    }
}

class HikeRoster(val hikeId: HikeId, val capacity: Capacity, override val version: Long = 0) : AggregateRoot() {
    private val entries = mutableListOf<SignUp>()
    val signUps get() = entries.toList()
    var nextSequence = 1L
        private set
    var cancelled = false
        private set
    companion object {
        fun restore(hikeId: HikeId, capacity: Capacity, version: Long, nextSequence: Long,
            cancelled: Boolean, entries: List<SignUp>): HikeRoster =
            HikeRoster(hikeId, capacity, version).also { roster ->
                roster.nextSequence = nextSequence
                roster.cancelled = cancelled
                roster.entries.addAll(entries.sortedBy { it.sequence })
            }
    }

    fun confirmedCount() = entries.count { it.status == SignUpStatus.CONFIRMED }
    fun remainingPlaces() = capacity.places - confirmedCount()
    fun activeSignUpOf(hikerId: HikerId) = entries.firstOrNull { it.hikerId == hikerId && it.isActive() }
    fun waitlistPosition(signUpId: SignUpId): Int? = entries.filter { it.status == SignUpStatus.WAITLISTED }
        .sortedBy { it.sequence }.indexOfFirst { it.id == signUpId }.takeIf { it >= 0 }?.plus(1)
    fun signUp(id: SignUpId, hikerId: HikerId, admission: AdmissionFacts, actor: ActorRef,
        now: Instant, policy: SkillEligibilityPolicy = SkillEligibilityPolicy()): SignUpId {
        check(!cancelled) { "Roster cancelled" }
        requireDomain(admission.membershipStatus == MembershipStatus.ACTIVE, INACTIVE_MEMBERSHIP, "Membership is inactive")
        requireDomain(policy.canJoin(admission), SKILL_MISMATCH, "Hiker skill does not cover the hike")
        requireDomain(activeSignUpOf(hikerId) == null, DUPLICATE_SIGN_UP, "Duplicate active sign-up")
        require(entries.none { it.id == id }) { "Duplicate sign-up identifier" }
        val status = if (remainingPlaces() > 0) SignUpStatus.CONFIRMED else SignUpStatus.WAITLISTED
        val cause = if (status == SignUpStatus.CONFIRMED) StatusChangeCause.SIGNED_UP else StatusChangeCause.WAITLISTED
        entries.add(SignUp(id, hikerId, now, nextSequence++, SignUpStatusChange(status, cause, actor, null, now)))
        if (status == SignUpStatus.CONFIRMED) {
            record(SignUpConfirmed(hikeId, id, hikerId, now))
            if (remainingPlaces() == 0) record(RosterBecameFull(hikeId, actor, now))
        } else record(SignUpWaitlisted(hikeId, id, hikerId, requireNotNull(waitlistPosition(id)), now))
        return id
    }
    fun cancel(signUpId: SignUpId, actor: ActorRef, system: SystemActor, now: Instant,
        isStillEligible: (HikerId) -> Boolean) {
        check(!cancelled)
        val entry = entries.singleOrNull { it.id == signUpId } ?: error("Sign-up not found")
        requireDomain(entry.isActive(), SIGN_UP_NOT_ACTIVE, "Sign-up not active")
        val wasConfirmed = entry.status == SignUpStatus.CONFIRMED
        // Evaluate eligibility before mutation so a failed lookup cannot partially change the roster.
        val waiting = if (wasConfirmed) entries.filter { it.status == SignUpStatus.WAITLISTED }.sortedBy { it.sequence } else emptyList()
        val eligibility = mutableListOf<Pair<SignUp, Boolean>>()
        for (candidate in waiting) {
            val eligible = isStillEligible(candidate.hikerId)
            eligibility.add(candidate to eligible)
            if (eligible) break
        }
        entry.change(SignUpStatusChange(SignUpStatus.CANCELLED, StatusChangeCause.CANCELLED_BY_HIKER, actor, null, now))
        record(SignUpCancelled(hikeId, entry.id, entry.hikerId, now))
        if (!wasConfirmed) {
            record(WaitlistEntryRemoved(hikeId, entry.id, entry.hikerId, false, now))
            return
        }
        for ((candidate, eligible) in eligibility) {
            val status = if (eligible) SignUpStatus.CONFIRMED else SignUpStatus.CANCELLED
            val cause = if (eligible) StatusChangeCause.PROMOTED else StatusChangeCause.INELIGIBLE_AT_PROMOTION
            candidate.change(SignUpStatusChange(status, cause, system.toActorRef(), actor, now))
            if (eligible) record(SignUpPromoted(hikeId, candidate.id, candidate.hikerId, now))
            else record(WaitlistEntryRemoved(hikeId, candidate.id, candidate.hikerId, true, now))
        }
        if (remainingPlaces() > 0) record(SeatReleased(hikeId, actor, now))
    }
    fun cancelAll(actor: ActorRef, now: Instant): List<SignUpId> {
        if (cancelled) return emptyList()
        val active = entries.filter { it.isActive() }
        active.forEach {
            it.change(SignUpStatusChange(SignUpStatus.CANCELLED, StatusChangeCause.HIKE_CANCELLED, actor, null, now))
            record(SignUpCancelled(hikeId, it.id, it.hikerId, now))
        }
        cancelled = true
        record(RosterCancelled(hikeId, active.map { it.id }, now))
        return active.map { it.id }
    }
}

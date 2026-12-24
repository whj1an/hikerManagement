/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikers

import domain.common.AggregateRoot
import domain.common.DomainEvent
import domain.identity.ActorRef
import domain.trails.TrailDifficulty
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.util.Locale

enum class SkillLevel(val rank: Int) { BEGINNER(0), INTERMEDIATE(1), ADVANCED(2), EXPERT(3) }
enum class MembershipStatus { ACTIVE, EXPIRED, SUSPENDED }
enum class InvitationStatus { UNUSED, USED }

@JvmInline
value class EmailAddress private constructor(val value: String) {
    companion object {
        fun normalized(raw: String): EmailAddress {
            val value = raw.trim().lowercase(Locale.ROOT)
            require(value.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) { "Invalid email" }
            return EmailAddress(value)
        }
    }
}

data class PostalAddress(val text: String) { init { require(text.isNotBlank()) } }
data class EmergencyContact(val name: String, val phone: String) {
    init { require(name.isNotBlank() && phone.isNotBlank()) }
}
data class HikerProfile(val name: String, val phone: String, val dateOfBirth: LocalDate,
    val skillLevel: SkillLevel, val homeAddress: PostalAddress, val emergencyContact: EmergencyContact) {
    init { require(name.isNotBlank() && phone.isNotBlank()) }
    fun ageOn(date: LocalDate): Int {
        require(dateOfBirth <= date) { "Birth date cannot be in the future" }
        return Period.between(dateOfBirth, date).years
    }
}
data class Membership(val status: MembershipStatus, val changedBy: ActorRef, val changedAt: Instant)
data class WaiverAcceptance(val acceptedAt: Instant, val guardianName: String? = null) {
    init { require(guardianName == null || guardianName.isNotBlank()) }
}
data class LeaderCertification(val certificateNumber: String, val issueDate: LocalDate,
    val expiryDate: LocalDate, val organizerLevel: TrailDifficulty, val approvedBy: ActorRef,
    val approvedAt: Instant) {
    init { require(certificateNumber.isNotBlank()); require(issueDate <= expiryDate) }
    fun isValidOn(date: LocalDate) = date >= issueDate && date <= expiryDate
}

data class HikerRegistered(val hikerId: HikerId, override val occurredAt: Instant) : DomainEvent
data class HikerProfileUpdated(val hikerId: HikerId, override val occurredAt: Instant) : DomainEvent
data class MembershipChanged(val hikerId: HikerId, val status: MembershipStatus,
    override val occurredAt: Instant) : DomainEvent
data class CertificationRecorded(val hikerId: HikerId, val certificateNumber: String,
    override val occurredAt: Instant) : DomainEvent

class Hiker private constructor(val id: HikerId, email: EmailAddress, profile: HikerProfile,
    val waiver: WaiverAcceptance, membership: Membership, actor: ActorRef, now: Instant,
    override val version: Long = 0) : AggregateRoot() {
    var email = email
        private set
    var profile = profile
        private set
    var membership = membership
        private set
    var certification: LeaderCertification? = null
        private set
    var lastUpdatedBy = actor
        private set
    var lastUpdatedAt = now
        private set
    companion object {
        fun register(id: HikerId, email: EmailAddress, profile: HikerProfile, waiver: WaiverAcceptance,
            today: LocalDate, actor: ActorRef, now: Instant): Hiker {
            val minor = profile.ageOn(today) < 18
            require(minor == (waiver.guardianName != null)) { "Guardian required only for a minor" }
            require(waiver.acceptedAt == now)
            return Hiker(id, email, profile, waiver, Membership(MembershipStatus.ACTIVE, actor, now), actor, now)
                .also { it.record(HikerRegistered(id, now)) }
        }

        // SEG3102 Project. Haojian Wang, 300411829
        /** Rebuilds a stored hiker for a repository adapter; records no event (D3 assumption). */
        fun restore(id: HikerId, email: EmailAddress, profile: HikerProfile, waiver: WaiverAcceptance,
            membership: Membership, certification: LeaderCertification?, lastUpdatedBy: ActorRef,
            lastUpdatedAt: Instant, version: Long): Hiker =
            Hiker(id, email, profile, waiver, membership, lastUpdatedBy, lastUpdatedAt, version).also {
                it.certification = certification
            }
    }
    fun updateProfile(email: EmailAddress, profile: HikerProfile, today: LocalDate, actor: ActorRef, now: Instant) {
        profile.ageOn(today)
        this.email = email
        this.profile = profile
        audit(actor, now)
        record(HikerProfileUpdated(id, now))
    }
    fun changeMembership(status: MembershipStatus, actor: ActorRef, now: Instant) {
        membership = Membership(status, actor, now)
        audit(actor, now)
        record(MembershipChanged(id, status, now))
    }
    fun recordCertification(cert: LeaderCertification, today: LocalDate, actor: ActorRef, now: Instant) {
        require(cert.isValidOn(today)) { "Certification must be valid on recording date" }
        require(cert.approvedBy == actor && cert.approvedAt == now)
        certification = cert
        audit(actor, now)
        record(CertificationRecorded(id, cert.certificateNumber, now))
    }
    private fun audit(actor: ActorRef, now: Instant) { lastUpdatedBy = actor; lastUpdatedAt = now }
    fun isActiveMember() = membership.status == MembershipStatus.ACTIVE
    fun canLead(difficulty: TrailDifficulty, date: LocalDate) = certification?.let {
        it.isValidOn(date) && it.organizerLevel.rank >= difficulty.rank
    } ?: false
}

data class InvitationConsumed(val code: String, val hikerId: HikerId, override val occurredAt: Instant) : DomainEvent
// SEG3102 Project. Haojian Wang, 300411829
// D3: consumedBy is a constructor parameter so a repository adapter can rebuild a used invitation.
class Invitation(val code: String, override val version: Long = 0, consumedBy: HikerId? = null) : AggregateRoot() {
    init { require(code.isNotBlank()) }
    var consumedBy: HikerId? = consumedBy
        private set
    val status get() = if (consumedBy == null) InvitationStatus.UNUSED else InvitationStatus.USED
    fun consume(hikerId: HikerId, now: Instant) {
        check(consumedBy == null) { "Invitation already used" }
        consumedBy = hikerId
        record(InvitationConsumed(code, hikerId, now))
    }
}

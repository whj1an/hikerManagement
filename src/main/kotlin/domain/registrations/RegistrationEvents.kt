/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.registrations

import domain.common.DomainEvent
import domain.hikes.HikeId
import domain.hikers.HikerId
import domain.identity.ActorRef
import java.time.Instant

data class SignUpConfirmed(val hikeId: HikeId, val signUpId: SignUpId, val hikerId: HikerId, override val occurredAt: Instant) : DomainEvent
data class SignUpWaitlisted(val hikeId: HikeId, val signUpId: SignUpId, val hikerId: HikerId, val position: Int, override val occurredAt: Instant) : DomainEvent
data class SignUpPromoted(val hikeId: HikeId, val signUpId: SignUpId, val hikerId: HikerId, override val occurredAt: Instant) : DomainEvent
data class SignUpCancelled(val hikeId: HikeId, val signUpId: SignUpId, val hikerId: HikerId, override val occurredAt: Instant) : DomainEvent
data class WaitlistEntryRemoved(val hikeId: HikeId, val signUpId: SignUpId, val hikerId: HikerId, val ineligible: Boolean, override val occurredAt: Instant) : DomainEvent
data class RosterBecameFull(val hikeId: HikeId, val actor: ActorRef, override val occurredAt: Instant) : DomainEvent
data class SeatReleased(val hikeId: HikeId, val actor: ActorRef, override val occurredAt: Instant) : DomainEvent
data class RosterCancelled(val hikeId: HikeId, val signUpIds: List<SignUpId>, override val occurredAt: Instant) : DomainEvent

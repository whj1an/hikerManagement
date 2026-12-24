/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikers

import domain.common.DomainRejection
import domain.common.DomainRejectionReason.*
import domain.common.requireDomain
import domain.common.DomainOperations
import domain.identity.*
import java.time.Instant
import java.time.LocalDate

class HikersFacade(private val hikers: HikerRepository, private val invitations: InvitationRepository,
    private val factory: HikerFactory, private val accounts: UserAccountRepository,
    private val accountFactory: UserAccountFactory, private val operations: DomainOperations) {
    fun find(id: HikerId): Hiker? = hikers.findById(id)
    // SEG3102 Project. Haojian Wang, 300411829
    // Used by ViewHiker to find a hiker by email (change C04).
    fun findByEmail(email: EmailAddress): Hiker? = hikers.findByEmail(email)
    fun register(code: String, email: EmailAddress, profile: HikerProfile, waiver: WaiverAcceptance,
        credential: PasswordCredential, today: LocalDate, actor: ActorRef, now: Instant): Hiker = operations.execute { track ->
        val invitation = invitations.findByCode(code) ?: throw DomainRejection(INVALID_INVITATION, "Invalid invitation")
        requireDomain(invitation.status == InvitationStatus.UNUSED, INVALID_INVITATION, "Invitation already used")
        requireDomain(hikers.findByEmail(email) == null && accounts.findByEmail(email) == null, EMAIL_ALREADY_USED, "Email already used")
        val hiker = factory.create(email, profile, waiver, today, actor, now)
        val account = accountFactory.create(email, hiker.id, credential)
        invitation.consume(hiker.id, now)
        hikers.save(hiker)
        accounts.save(account)
        invitations.save(invitation)
        track(hiker); track(account); track(invitation)
        hiker
    }
    fun updateProfile(id: HikerId, email: EmailAddress, profile: HikerProfile, today: LocalDate,
        actor: AuthenticatedActor, now: Instant) = operations.execute { track ->
        require(actor.hikerId == id || Role.ADMINISTRATOR in actor.roles)
        val hiker = hikers.findById(id) ?: throw DomainRejection(NOT_FOUND, "Hiker not found")
        val account = requireNotNull(accounts.findByHikerId(id))
        requireDomain(hikers.findByEmail(email)?.id.let { it == null || it == id }, EMAIL_ALREADY_USED, "Email already used")
        requireDomain(accounts.findByEmail(email)?.id.let { it == null || it == account.id }, EMAIL_ALREADY_USED, "Email already used")
        hiker.updateProfile(email, profile, today, actor.toActorRef(), now)
        account.changeLoginEmail(email, now)
        hikers.save(hiker); accounts.save(account)
        track(hiker); track(account)
    }
    fun changeMembership(id: HikerId, status: MembershipStatus, actor: AuthenticatedActor, now: Instant) = operations.execute { track ->
        actor.requireAdministrator()
        val hiker = hikers.findById(id) ?: throw DomainRejection(NOT_FOUND, "Hiker not found")
        hiker.changeMembership(status, actor.toActorRef(), now)
        hikers.save(hiker); track(hiker)
    }
    fun recordCertification(id: HikerId, certificate: LeaderCertification, today: LocalDate,
        actor: AuthenticatedActor, now: Instant) = operations.execute { track ->
        actor.requireAdministrator()
        val hiker = hikers.findById(id) ?: throw DomainRejection(NOT_FOUND, "Hiker not found")
        hiker.recordCertification(certificate, today, actor.toActorRef(), now)
        hikers.save(hiker); track(hiker)
    }
}

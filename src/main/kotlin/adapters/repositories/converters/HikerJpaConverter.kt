// SEG3102 Project. Haojian Wang, 300411829

package adapters.repositories.converters

import domain.hikers.*
import domain.identity.ActorRef
import infrastructure.jpa.entities.common.ActorRefEmbeddable
import infrastructure.jpa.entities.hikers.HikerJpaEntity
import infrastructure.jpa.entities.hikers.InvitationJpaEntity

/** ActorRef <-> its three columns. Reuse it for every aggregate that stores an ActorRef. */
object ActorRefJpaConverter {
    fun toEmbeddable(actor: ActorRef) = ActorRefEmbeddable(actor.kind, actor.accountId?.value, actor.jobId)
    fun toDomain(columns: ActorRefEmbeddable) = ActorRef(
        requireNotNull(columns.kind) { "Stored actor has no kind" },
        columns.accountId?.let { domain.identity.AccountId(it) },
        columns.jobId,
    )
}

/** Hiker <-> hikers row. The domain object never leaves this converter attached to JPA. */
object HikerJpaConverter {
    fun toDomain(row: HikerJpaEntity): Hiker {
        val certification = row.certNumber?.let {
            LeaderCertification(
                certificateNumber = it,
                issueDate = requireNotNull(row.certIssueDate),
                expiryDate = requireNotNull(row.certExpiryDate),
                organizerLevel = requireNotNull(row.certOrganizerLevel),
                approvedBy = ActorRefJpaConverter.toDomain(requireNotNull(row.certApprovedBy)),
                approvedAt = requireNotNull(row.certApprovedAt),
            )
        }
        return Hiker.restore(
            id = HikerId(row.id),
            email = EmailAddress.normalized(row.email),
            profile = HikerProfile(row.name, row.phone, row.dateOfBirth, row.skillLevel,
                PostalAddress(row.homeAddress), EmergencyContact(row.emergencyContactName, row.emergencyContactPhone)),
            waiver = WaiverAcceptance(row.waiverAcceptedAt, row.waiverGuardianName),
            membership = Membership(row.membershipStatus,
                ActorRefJpaConverter.toDomain(row.membershipChangedBy), row.membershipChangedAt),
            certification = certification,
            lastUpdatedBy = ActorRefJpaConverter.toDomain(row.lastUpdatedBy),
            lastUpdatedAt = row.lastUpdatedAt,
            version = requireNotNull(row.version),
        )
    }

    /** A new row for a hiker that was never stored; Hibernate assigns version 0 on insert. */
    fun toNewEntity(hiker: Hiker): HikerJpaEntity {
        val p = hiker.profile
        val cert = hiker.certification
        return HikerJpaEntity(
            id = hiker.id.value,
            email = hiker.email.value,
            name = p.name,
            phone = p.phone,
            dateOfBirth = p.dateOfBirth,
            skillLevel = p.skillLevel,
            homeAddress = p.homeAddress.text,
            emergencyContactName = p.emergencyContact.name,
            emergencyContactPhone = p.emergencyContact.phone,
            waiverAcceptedAt = hiker.waiver.acceptedAt,
            waiverGuardianName = hiker.waiver.guardianName,
            membershipStatus = hiker.membership.status,
            membershipChangedBy = ActorRefJpaConverter.toEmbeddable(hiker.membership.changedBy),
            membershipChangedAt = hiker.membership.changedAt,
            certNumber = cert?.certificateNumber,
            certIssueDate = cert?.issueDate,
            certExpiryDate = cert?.expiryDate,
            certOrganizerLevel = cert?.organizerLevel,
            certApprovedBy = cert?.let { ActorRefJpaConverter.toEmbeddable(it.approvedBy) },
            certApprovedAt = cert?.approvedAt,
            lastUpdatedBy = ActorRefJpaConverter.toEmbeddable(hiker.lastUpdatedBy),
            lastUpdatedAt = hiker.lastUpdatedAt,
        )
    }

    /** Copies the mutable state of the hiker onto its managed row; Hibernate then bumps the version. */
    fun copyInto(hiker: Hiker, row: HikerJpaEntity) {
        val fresh = toNewEntity(hiker)
        row.email = fresh.email
        row.name = fresh.name
        row.phone = fresh.phone
        row.dateOfBirth = fresh.dateOfBirth
        row.skillLevel = fresh.skillLevel
        row.homeAddress = fresh.homeAddress
        row.emergencyContactName = fresh.emergencyContactName
        row.emergencyContactPhone = fresh.emergencyContactPhone
        row.membershipStatus = fresh.membershipStatus
        row.membershipChangedBy = fresh.membershipChangedBy
        row.membershipChangedAt = fresh.membershipChangedAt
        row.certNumber = fresh.certNumber
        row.certIssueDate = fresh.certIssueDate
        row.certExpiryDate = fresh.certExpiryDate
        row.certOrganizerLevel = fresh.certOrganizerLevel
        row.certApprovedBy = fresh.certApprovedBy
        row.certApprovedAt = fresh.certApprovedAt
        row.lastUpdatedBy = fresh.lastUpdatedBy
        row.lastUpdatedAt = fresh.lastUpdatedAt
    }
}

object InvitationJpaConverter {
    fun toDomain(row: InvitationJpaEntity) =
        Invitation(row.code, requireNotNull(row.version), row.consumedBy?.let { HikerId(it) })
}

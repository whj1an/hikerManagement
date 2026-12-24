// SEG3102 Project. Haojian Wang, 300411829

package infrastructure.jpa.entities.hikers

import domain.hikers.MembershipStatus
import domain.hikers.SkillLevel
import domain.trails.TrailDifficulty
import infrastructure.jpa.entities.common.ActorRefEmbeddable
import jakarta.persistence.AttributeOverride
import jakarta.persistence.AttributeOverrides
import jakarta.persistence.Column
import jakarta.persistence.Embedded
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Row of the hikers table (V20). Only the adapters in adapters.repositories use it. */
@Entity
@Table(name = "hikers")
class HikerJpaEntity(
    @Id
    var id: UUID,
    var email: String,
    var name: String,
    var phone: String,
    var dateOfBirth: LocalDate,
    @Enumerated(EnumType.STRING)
    var skillLevel: SkillLevel,
    var homeAddress: String,
    var emergencyContactName: String,
    var emergencyContactPhone: String,

    var waiverAcceptedAt: Instant,
    var waiverGuardianName: String?,

    @Enumerated(EnumType.STRING)
    var membershipStatus: MembershipStatus,
    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "kind", column = Column(name = "membership_changed_by_kind")),
        AttributeOverride(name = "accountId", column = Column(name = "membership_changed_by_account_id")),
        AttributeOverride(name = "jobId", column = Column(name = "membership_changed_by_job_id")),
    )
    var membershipChangedBy: ActorRefEmbeddable,
    var membershipChangedAt: Instant,

    @Column(name = "cert_number")
    var certNumber: String?,
    var certIssueDate: LocalDate?,
    var certExpiryDate: LocalDate?,
    @Enumerated(EnumType.STRING)
    var certOrganizerLevel: TrailDifficulty?,
    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "kind", column = Column(name = "cert_approved_by_kind")),
        AttributeOverride(name = "accountId", column = Column(name = "cert_approved_by_account_id")),
        AttributeOverride(name = "jobId", column = Column(name = "cert_approved_by_job_id")),
    )
    var certApprovedBy: ActorRefEmbeddable?,
    var certApprovedAt: Instant?,

    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "kind", column = Column(name = "last_updated_by_kind")),
        AttributeOverride(name = "accountId", column = Column(name = "last_updated_by_account_id")),
        AttributeOverride(name = "jobId", column = Column(name = "last_updated_by_job_id")),
    )
    var lastUpdatedBy: ActorRefEmbeddable,
    var lastUpdatedAt: Instant,

    /** Null for a new row; Hibernate then inserts it with version 0 and increments it on every update. */
    @Version
    var version: Long? = null,
)

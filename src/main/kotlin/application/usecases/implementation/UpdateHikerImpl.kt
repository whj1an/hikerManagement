package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.CertificationCreateDto
import application.dtos.queries.HikerUpdateDto
import application.dtos.queries.MembershipStatusDto
import application.dtos.results.UpdateHikerResult
import application.usecases.UpdateHiker
import domain.hikers.EmailAddress
import domain.hikers.HikerId
import domain.hikers.HikersFacade
import domain.hikers.LeaderCertification
import domain.hikers.MembershipStatus
import domain.identity.Role
import domain.trails.TrailDifficulty
import java.time.Clock

class UpdateHikerImpl(
    private val hikers: HikersFacade,
    private val actors: AuthenticatedActorResolver,
    private val clock: Clock
) : UpdateHiker {
    override fun updateHiker(dto: HikerUpdateDto, actor: ActorContext): CommandResult<UpdateHikerResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        val id = input { HikerId(parseId(dto.hikerId)) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hiker ID")
        if (authenticated.hikerId != id && Role.ADMINISTRATOR !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "Only the hiker or an administrator may edit the profile")
        }
        val now = clock.instant()
        val today = now.atZone(clubZone).toLocalDate()
        val email = input { EmailAddress.normalized(dto.profile.email) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid email")
        val profile = input { dto.profile.toDomain().also { it.ageOn(today) } }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hiker profile")

        return command {
            hikers.updateProfile(id, email, profile, today, authenticated, now)
            UpdateHikerResult(id.value.toString())
        }
    }

    override fun updateMembershipStatus(dto: MembershipStatusDto, actor: ActorContext): CommandResult<UpdateHikerResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        if (Role.ADMINISTRATOR !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "An administrator is required")
        }
        val id = input { HikerId(parseId(dto.hikerId)) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hiker ID")

        return command {
            hikers.changeMembership(id, MembershipStatus.valueOf(dto.membershipStatus.name), authenticated, clock.instant())
            UpdateHikerResult(id.value.toString())
        }
    }

    override fun recordLeaderCertification(dto: CertificationCreateDto, actor: ActorContext): CommandResult<UpdateHikerResult> {
        val authenticated = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        if (Role.ADMINISTRATOR !in authenticated.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "An administrator is required")
        }
        val id = input { HikerId(parseId(dto.hikerId)) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hiker ID")
        if (authenticated.hikerId == id) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "Self-approval is forbidden")
        }
        val now = clock.instant()
        val today = now.atZone(clubZone).toLocalDate()
        val data = dto.certification
        val certification = input {
            LeaderCertification(
                data.certificateNumber, data.issueDate, data.expiryDate,
                TrailDifficulty.valueOf(data.organizerLevel.name), authenticated.toActorRef(), now
            ).also { require(it.isValidOn(today)) }
        } ?: return CommandResult.Rejected(RejectionCode.INVALID_CERTIFICATION, "Invalid leader certification")

        return command {
            hikers.recordCertification(id, certification, today, authenticated, now)
            UpdateHikerResult(id.value.toString())
        }
    }
}

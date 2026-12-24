package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.HikerCreateDto
import application.dtos.results.RegisterHikerResult
import application.services.PasswordHasher
import application.usecases.RegisterHiker
import domain.hikers.EmailAddress
import domain.hikers.HikersFacade
import domain.hikers.WaiverAcceptance
import domain.identity.ActorRef
import java.time.Clock

class RegisterHikerImpl(
    private val hikers: HikersFacade,
    private val passwords: PasswordHasher,
    private val registrationActor: ActorRef,
    private val clock: Clock
) : RegisterHiker {
    override fun registerHiker(dto: HikerCreateDto): CommandResult<RegisterHikerResult> {
        if (dto.invitationCode.isBlank()) {
            return CommandResult.Rejected(RejectionCode.INVALID_INVITATION, "An invitation code is required")
        }
        if (!dto.waiver.accepted) {
            return CommandResult.Rejected(RejectionCode.WAIVER_REQUIRED, "Waiver acceptance is required")
        }
        if (dto.password.isBlank()) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "A password is required")
        }
        val now = clock.instant()
        val today = now.atZone(clubZone).toLocalDate()
        val email = input { EmailAddress.normalized(dto.profile.email) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid email")
        val profile = input { dto.profile.toDomain().also { it.ageOn(today) } }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hiker profile")
        val guardian = dto.waiver.guardianName?.takeUnless { it.isBlank() }
        if (profile.ageOn(today) < 18 && guardian == null) {
            return CommandResult.Rejected(RejectionCode.GUARDIAN_REQUIRED, "A guardian is required")
        }
        if (profile.ageOn(today) >= 18 && guardian != null) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Guardian applies only to minors")
        }
        val credential = input { passwords.hash(dto.password, now) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid password")
        return command {
            val hiker = hikers.register(
                dto.invitationCode, email, profile, WaiverAcceptance(now, guardian),
                credential, today, registrationActor, now
            )
            RegisterHikerResult(hiker.id.value.toString())
        }
    }
}

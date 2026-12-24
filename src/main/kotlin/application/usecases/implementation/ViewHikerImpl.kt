// SEG3102 Project. Haojian Wang, 300411829

package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.EmergencyContactInput
import application.dtos.results.CertificationDetails
import application.dtos.results.HikerDetails
import application.usecases.ViewHiker
import domain.hikers.EmailAddress
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.HikersFacade
import domain.identity.Role
import application.dtos.queries.MembershipStatus as MembershipStatusDto
import application.dtos.queries.SkillLevel as SkillLevelDto
import application.dtos.queries.TrailDifficulty as TrailDifficultyDto

class ViewHikerImpl(
    private val hikers: HikersFacade,
    private val actors: AuthenticatedActorResolver
) : ViewHiker {

    override fun viewHiker(hikerId: String, actor: ActorContext): CommandResult<HikerDetails> {
        // 1. The user must be signed in.
        val user = actors.resolve(actor)
        if (user == null) {
            return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        }

        // 2. The ID must be a valid UUID.
        val id: HikerId
        try {
            id = HikerId(parseId(hikerId))
        } catch (e: IllegalArgumentException) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid hiker ID")
        }

        // 3. Only the hiker themselves or an administrator.
        val isSameHiker = user.hikerId == id
        val isAdmin = user.roles.contains(Role.ADMINISTRATOR)
        if (!isSameHiker && !isAdmin) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "Only the hiker or an administrator may read the profile")
        }

        // 4. Load the hiker.
        val hiker = hikers.find(id)
        if (hiker == null) {
            return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Hiker not found")
        }
        return CommandResult.Success(toDetails(hiker))
    }

    override fun findHikerByEmail(email: String, actor: ActorContext): CommandResult<HikerDetails> {
        // 1. The user must be signed in.
        val user = actors.resolve(actor)
        if (user == null) {
            return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Authentication is required")
        }

        // 2. Only an administrator.
        if (!user.roles.contains(Role.ADMINISTRATOR)) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "An administrator is required")
        }

        // 3. The email must be valid.
        val address: EmailAddress
        try {
            address = EmailAddress.normalized(email)
        } catch (e: IllegalArgumentException) {
            return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid email")
        }

        // 4. Load the hiker.
        val hiker = hikers.findByEmail(address)
        if (hiker == null) {
            return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Hiker not found")
        }
        return CommandResult.Success(toDetails(hiker))
    }

    // Copies the domain hiker into the result class.
    private fun toDetails(hiker: Hiker): HikerDetails {
        val profile = hiker.profile

        var certification: CertificationDetails? = null
        val cert = hiker.certification
        if (cert != null) {
            certification = CertificationDetails(
                cert.certificateNumber,
                cert.issueDate,
                cert.expiryDate,
                TrailDifficultyDto.valueOf(cert.organizerLevel.name)
            )
        }

        return HikerDetails(
            hikerId = hiker.id.value.toString(),
            email = hiker.email.value,
            name = profile.name,
            phone = profile.phone,
            homeAddress = profile.homeAddress.text,
            dateOfBirth = profile.dateOfBirth,
            emergencyContact = EmergencyContactInput(profile.emergencyContact.name, profile.emergencyContact.phone),
            skillLevel = SkillLevelDto.valueOf(profile.skillLevel.name),
            membershipStatus = MembershipStatusDto.valueOf(hiker.membership.status.name),
            certification = certification
        )
    }
}

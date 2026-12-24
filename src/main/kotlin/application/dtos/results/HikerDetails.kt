// SEG3102 Project. Haojian Wang, 300411829

package application.dtos.results

import application.dtos.queries.EmergencyContactInput
import application.dtos.queries.MembershipStatus
import application.dtos.queries.SkillLevel
import application.dtos.queries.TrailDifficulty
import java.time.LocalDate

// One hiker's data, returned by ViewHiker. It never contains the password.
data class HikerDetails(
    val hikerId: String,
    val email: String,
    val name: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContact: EmergencyContactInput,
    val skillLevel: SkillLevel,
    val membershipStatus: MembershipStatus,
    val certification: CertificationDetails? // null if the hiker has no certification
)

data class CertificationDetails(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: TrailDifficulty
)

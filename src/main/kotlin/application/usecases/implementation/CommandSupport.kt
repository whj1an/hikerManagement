package application.usecases.implementation

import application.common.CommandResult
import application.common.RejectionCode
import application.dtos.queries.HikerProfileInput
import domain.common.ConcurrentUpdateException
import domain.common.DomainRejection
import domain.hikers.EmergencyContact
import domain.hikers.HikerProfile
import domain.hikers.PostalAddress
import domain.hikers.SkillLevel
import java.time.ZoneId
import java.util.UUID

internal val clubZone: ZoneId = ZoneId.of("America/Toronto")

internal fun HikerProfileInput.toDomain() = HikerProfile(
    name, phone, dateOfBirth, SkillLevel.valueOf(skillLevel.name),
    PostalAddress(homeAddress), EmergencyContact(emergencyContact.name, emergencyContact.phone)
)

internal fun parseId(value: String): UUID = UUID.fromString(value).also {
    require(it.toString().equals(value, ignoreCase = true)) { "Invalid identifier" }
}

internal inline fun <T> command(block: () -> T): CommandResult<T> = try {
    CommandResult.Success(block())
} catch (failure: DomainRejection) {
    CommandResult.Rejected(RejectionCode.valueOf(failure.reason.name), checkNotNull(failure.message))
} catch (_: ConcurrentUpdateException) {
    CommandResult.Rejected(RejectionCode.CONFLICT, "Aggregate version conflict")
}

internal inline fun <T> input(block: () -> T): T? = try {
    block()
} catch (_: IllegalArgumentException) {
    null
}

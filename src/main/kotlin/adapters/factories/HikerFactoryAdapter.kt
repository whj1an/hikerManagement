// SEG3102 Project. Haojian Wang, 300411829

package adapters.factories

import domain.hikers.*
import domain.identity.ActorRef
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Gives each new hiker a random UUID; the row is written when HikerRepository.save runs. */
@Component
class HikerFactoryAdapter : HikerFactory {
    override fun create(email: EmailAddress, profile: HikerProfile, waiver: WaiverAcceptance,
        today: LocalDate, actor: ActorRef, now: Instant): Hiker =
        Hiker.register(HikerId(UUID.randomUUID()), email, profile, waiver, today, actor, now)
}

@Component
class InvitationFactoryAdapter : InvitationFactory {
    override fun create(code: String): Invitation = Invitation(code)
}

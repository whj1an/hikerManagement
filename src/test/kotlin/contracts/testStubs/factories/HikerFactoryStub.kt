// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.factories

import domain.hikers.*
import domain.identity.ActorRef
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class HikerFactoryStub : HikerFactory {
    /** Registers a new hiker with a random ID. */
    override fun create(email: EmailAddress, profile: HikerProfile, waiver: WaiverAcceptance,
        today: LocalDate, actor: ActorRef, now: Instant): Hiker =
        Hiker.register(HikerId(UUID.randomUUID()), email, profile, waiver, today, actor, now)
}

class InvitationFactoryStub : InvitationFactory {
    /** A new unused invitation with the given code. */
    override fun create(code: String): Invitation = Invitation(code)
}

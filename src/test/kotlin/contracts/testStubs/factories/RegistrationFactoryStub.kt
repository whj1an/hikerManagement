// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.factories

import domain.hikes.Capacity
import domain.hikes.HikeId
import domain.registrations.HikeRoster
import domain.registrations.HikeRosterFactory
import domain.registrations.SignUpId
import domain.registrations.SignUpIdFactory
import java.util.UUID

class HikeRosterFactoryStub : HikeRosterFactory {
    /** A new empty roster for the hike. */
    override fun create(hikeId: HikeId, capacity: Capacity): HikeRoster = HikeRoster(hikeId, capacity)
}

class SignUpIdFactoryStub : SignUpIdFactory {
    /** A new random sign-up ID. */
    override fun nextId(): SignUpId = SignUpId(UUID.randomUUID())
}

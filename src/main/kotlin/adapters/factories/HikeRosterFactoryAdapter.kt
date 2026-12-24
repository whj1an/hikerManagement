package adapters.factories

import domain.hikes.Capacity
import domain.hikes.HikeId
import domain.registrations.HikeRoster
import domain.registrations.HikeRosterFactory
import domain.registrations.SignUpId
import domain.registrations.SignUpIdFactory
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class HikeRosterFactoryAdapter : HikeRosterFactory, SignUpIdFactory {
    override fun create(hikeId: HikeId, capacity: Capacity) = HikeRoster(hikeId, capacity)
    override fun nextId() = SignUpId(UUID.randomUUID())
}

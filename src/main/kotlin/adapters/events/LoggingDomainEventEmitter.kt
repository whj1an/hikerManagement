// SEG3102 Project. Haojian Wang, 300411829

package adapters.events

import domain.common.DomainEvent
import domain.common.DomainEventEmitter
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

// Writes each domain event to the log. Nothing else uses the events in D3.
@Component
class LoggingDomainEventEmitter : DomainEventEmitter {
    private val log = LoggerFactory.getLogger(LoggingDomainEventEmitter::class.java)

    override fun emit(events: List<DomainEvent>) {
        for (event in events) {
            log.info("Domain event: " + event::class.simpleName)
        }
    }
}

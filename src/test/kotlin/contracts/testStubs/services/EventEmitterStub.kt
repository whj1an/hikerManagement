// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import domain.common.DomainEvent
import domain.common.DomainEventEmitter

/** Records every event published after a committed domain operation. */
class EventEmitterStub : DomainEventEmitter {
    private val emitted = mutableListOf<DomainEvent>()

    /** Records the published events. */
    override fun emit(events: List<DomainEvent>) { emitted.addAll(events) }

    val count: Int get() = emitted.size
    /** Every event emitted so far. */
    fun all(): List<DomainEvent> = emitted.toList()
    /** Events emitted after the first mark events. */
    fun since(mark: Int): List<DomainEvent> = emitted.drop(mark)
}

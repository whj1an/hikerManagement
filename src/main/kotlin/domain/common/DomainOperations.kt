/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.common

/** Repository reads must return detached aggregates. Saves participate in TransactionRunner. */
class DomainOperations(private val transactions: TransactionRunner, private val emitter: DomainEventEmitter) {
    fun <T> execute(block: (track: (AggregateRoot) -> Unit) -> T): T {
        val changed = linkedSetOf<AggregateRoot>()
        val result = transactions.inTransaction { block { changed.add(it) } }
        val events = changed.flatMap { it.pendingEvents }
        if (events.isNotEmpty()) emitter.emit(events)
        changed.forEach { it.clearEvents() }
        return result
    }
}

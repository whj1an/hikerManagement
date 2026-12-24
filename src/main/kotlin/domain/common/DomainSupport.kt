/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.common

import java.time.Instant

interface DomainEvent { val occurredAt: Instant }

/** Publish only after the surrounding transaction commits. */
fun interface DomainEventEmitter { fun emit(events: List<DomainEvent>) }

abstract class AggregateRoot {
    abstract val version: Long
    private val events = mutableListOf<DomainEvent>()
    val pendingEvents: List<DomainEvent> get() = events.toList()
    protected fun record(event: DomainEvent) { events.add(event) }
    fun clearEvents() { events.clear() }
}

/** Adapters must reject stale versions and roll back all writes on failure. */
interface TransactionRunner { fun <T> inTransaction(block: () -> T): T }

class ConcurrentUpdateException : RuntimeException("Aggregate version conflict")

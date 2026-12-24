// SEG3102 Project. Haojian Wang, 300411829

package adapters.transactions

import domain.common.ConcurrentUpdateException
import domain.common.TransactionRunner
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

/**
 * TransactionRunner on Spring's transaction manager. Every repository save inside the block
 * joins one database transaction; any exception rolls all of them back.
 * A version conflict that Hibernate detects at commit becomes the domain's ConcurrentUpdateException.
 */
@Component
class SpringTransactionRunner(private val transactions: TransactionTemplate) : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = try {
        @Suppress("UNCHECKED_CAST")
        transactions.execute { block() } as T
    } catch (e: OptimisticLockingFailureException) {
        throw ConcurrentUpdateException()
    }
}

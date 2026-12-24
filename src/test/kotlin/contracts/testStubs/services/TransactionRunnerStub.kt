// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import domain.common.TransactionRunner

/** Runs the block directly; the in-memory stubs have no rollback. */
class TransactionRunnerStub : TransactionRunner {
    var transactions = 0
        private set

    /** Runs the block and returns its result. */
    override fun <T> inTransaction(block: () -> T): T {
        transactions++
        return block()
    }
}

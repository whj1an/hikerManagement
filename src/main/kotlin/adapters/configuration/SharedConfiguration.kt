// SEG3102 Project. Haojian Wang, 300411829

package adapters.configuration

import domain.common.DomainEventEmitter
import domain.common.DomainOperations
import domain.common.TransactionRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

// Beans that everyone uses. Do not create them again in your own configuration.
@Configuration
class SharedConfiguration {
    // The use cases change the time to the club's time zone themselves.
    @Bean
    fun clock(): Clock {
        return Clock.systemUTC()
    }

    // Runs each command in one transaction.
    @Bean
    fun domainOperations(transactions: TransactionRunner, emitter: DomainEventEmitter): DomainOperations {
        return DomainOperations(transactions, emitter)
    }
}

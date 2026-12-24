// SEG3102 Project. Haojian Wang, 300411829

package persistence

import org.springframework.boot.SpringBootConfiguration
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * Spring configuration for the persistence tests only: JPA and Flyway, without web or security.
 * It does not depend on the application class. The database comes from PostgresContainer.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan("infrastructure.jpa.entities")
@EnableJpaRepositories("infrastructure.jpa.dao")
class PersistenceTestApplication

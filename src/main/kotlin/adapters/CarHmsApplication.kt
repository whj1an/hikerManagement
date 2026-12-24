// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

// Starts the backend. Spring only scans the outer layers: the domain and application
// classes are plain Kotlin and are created in adapters.configuration.
@SpringBootApplication(scanBasePackages = ["adapters", "infrastructure"])
@EntityScan("infrastructure.jpa.entities")
@EnableJpaRepositories("infrastructure.jpa.dao")
class CarHmsApplication

fun main(args: Array<String>) {
    runApplication<CarHmsApplication>(*args)
}

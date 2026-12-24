package adapters.services

import application.common.CommandResult
import application.common.SystemContext
import application.usecases.CloseHike
import application.usecases.SendHikeReminder
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

/** Operator-only demonstration hook, enabled by an explicit Spring Boot profile. */
@Component
@Profile("demo-jobs")
class DemoHikeJob(private val close: CloseHike, private val reminder: SendHikeReminder) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        val operation = args.getOptionValues("demo.hike-command")?.singleOrNull()
            ?: error("Specify --demo.hike-command=close or --demo.hike-command=reminder")
        val id = args.getOptionValues("demo.hike-id")?.singleOrNull()
            ?: error("Specify --demo.hike-id=<hike UUID>")
        val context = SystemContext("demo-$operation")
        val result = when (operation) {
            "close" -> close.closeHike(id, context)
            "reminder" -> reminder.sendHikeReminder(id, context)
            else -> error("Unknown demo hike command: $operation")
        }
        when (result) {
            is CommandResult.Success -> LoggerFactory.getLogger(javaClass).info("Demo hike job: {}", result.value)
            is CommandResult.Rejected -> error("Demo hike job rejected: ${result.code}: ${result.message}")
        }
    }
}

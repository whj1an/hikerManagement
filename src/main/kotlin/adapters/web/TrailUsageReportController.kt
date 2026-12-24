package adapters.web

import application.common.ActorContext
import application.common.CommandResult
import application.common.RejectionCode
import application.usecases.GenerateTrailUsageReport
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.transaction.annotation.Isolation
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

@RestController
class TrailUsageReportController(private val report: GenerateTrailUsageReport) {
    @GetMapping("/api/reports/trail-usage")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    fun generate(
        @RequestParam trailId: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) through: LocalDate,
        @RequestAttribute(name = "actorContext", required = false) actor: ActorContext?
    ): ResponseEntity<*> {
        if (actor == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build<Void>()
        return when (val result = report.generate(trailId, from, through, actor)) {
            is CommandResult.Success -> ResponseEntity.ok(result.value)
            is CommandResult.Rejected -> {
                val status = when (result.code) {
                    RejectionCode.UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED
                    RejectionCode.FORBIDDEN -> HttpStatus.FORBIDDEN
                    RejectionCode.NOT_FOUND -> HttpStatus.NOT_FOUND
                    else -> HttpStatus.BAD_REQUEST
                }
                ResponseEntity.status(status).body(result)
            }
        }
    }
}

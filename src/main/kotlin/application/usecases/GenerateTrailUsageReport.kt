package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import java.time.LocalDate

fun interface GenerateTrailUsageReport {
    fun generate(trailId: String, from: LocalDate, through: LocalDate, actor: ActorContext): CommandResult<TrailUsageReportResult>
}

data class TrailUsageReportResult(
    val trailId: String,
    val from: LocalDate,
    val through: LocalDate,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int
)

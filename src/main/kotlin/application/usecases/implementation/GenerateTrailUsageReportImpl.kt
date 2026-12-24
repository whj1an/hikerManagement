package application.usecases.implementation

import application.common.ActorContext
import application.common.AuthenticatedActorResolver
import application.common.CommandResult
import application.common.RejectionCode
import application.usecases.GenerateTrailUsageReport
import application.usecases.TrailUsageReportResult
import domain.identity.Role
import domain.reports.ReportPeriod
import domain.reports.ReportsFacade
import domain.trails.TrailId
import domain.trails.TrailsFacade
import java.time.LocalDate

class GenerateTrailUsageReportImpl(
    private val actors: AuthenticatedActorResolver,
    private val trails: TrailsFacade,
    private val reports: ReportsFacade
) : GenerateTrailUsageReport {
    override fun generate(trailId: String, from: LocalDate, through: LocalDate, actor: ActorContext): CommandResult<TrailUsageReportResult> {
        val verified = actors.resolve(actor)
            ?: return CommandResult.Rejected(RejectionCode.UNAUTHENTICATED, "Sign in required")
        if (Role.ADMINISTRATOR !in verified.roles) {
            return CommandResult.Rejected(RejectionCode.FORBIDDEN, "Administrator required")
        }
        val id = input { TrailId(trailId) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Trail ID is required")
        val period = input { ReportPeriod(from, through) }
            ?: return CommandResult.Rejected(RejectionCode.INVALID_INPUT, "Invalid report date range")
        if (trails.find(id) == null) return CommandResult.Rejected(RejectionCode.NOT_FOUND, "Trail not found")

        val statistics = reports.trailUsage(id, period, verified).statistics
        return CommandResult.Success(TrailUsageReportResult(
            id.value, from, through, statistics.hikeCount, statistics.participantCount, statistics.cancelledHikeCount
        ))
    }
}

/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.reports

import domain.hikes.HikeRepository
import domain.hikes.HikeStatus
import domain.identity.AuthenticatedActor
import domain.registrations.HikeRosterRepository
import domain.trails.TrailId
import java.time.LocalDate
import java.time.ZoneId

data class ReportPeriod(val start: LocalDate, val end: LocalDate) {
    init { require(start <= end) }
    fun contains(date: LocalDate) = date >= start && date <= end
}
data class TrailUsageStatistics(val hikeCount: Int, val participantCount: Int, val cancelledHikeCount: Int)
data class TrailUsageReport(val trailId: TrailId, val period: ReportPeriod, val statistics: TrailUsageStatistics)

class ReportsFacade(private val hikes: HikeRepository, private val rosters: HikeRosterRepository,
    private val zone: ZoneId = ZoneId.of("America/Toronto")) {
    fun trailUsage(trailId: TrailId, period: ReportPeriod, actor: AuthenticatedActor): TrailUsageReport {
        actor.requireAdministrator()
        val selected = hikes.findAll().filter { it.trailId == trailId && period.contains(it.schedule.localStartDate(zone)) }
        val nonCancelled = selected.filter { it.status != HikeStatus.CANCELLED }
        val participants = nonCancelled.sumOf { requireNotNull(rosters.findByHikeId(it.id)).confirmedCount() }
        return TrailUsageReport(trailId, period, TrailUsageStatistics(nonCancelled.size, participants, selected.size - nonCancelled.size))
    }
}

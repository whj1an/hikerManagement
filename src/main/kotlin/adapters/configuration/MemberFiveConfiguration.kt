package adapters.configuration

import application.common.AuthenticatedActorResolver
import application.services.WeatherService
import application.usecases.GenerateTrailUsageReport
import application.usecases.SendHikeReminder
import application.usecases.implementation.GenerateTrailUsageReportImpl
import application.usecases.implementation.SendHikeReminderImpl
import domain.hikes.HikeRepository
import domain.hikes.HikesFacade
import domain.notifications.NotificationsFacade
import domain.registrations.HikeRosterRepository
import domain.reports.ReportsFacade
import domain.trails.SeasonPolicyRepository
import domain.trails.TrailDataImportRepository
import domain.trails.TrailRepository
import domain.trails.TrailsFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration(proxyBeanMethods = false)
class MemberFiveConfiguration {
    @Bean
    fun trailsFacade(trails: TrailRepository, imports: TrailDataImportRepository, seasons: SeasonPolicyRepository) =
        TrailsFacade(trails, imports, seasons)

    @Bean
    fun generateTrailUsageReport(
        actors: AuthenticatedActorResolver, trails: TrailsFacade, hikes: HikeRepository, rosters: HikeRosterRepository
    ): GenerateTrailUsageReport = GenerateTrailUsageReportImpl(actors, trails, ReportsFacade(hikes, rosters))

    @Bean
    fun sendHikeReminder(
        hikes: HikesFacade, trails: TrailsFacade, notifications: NotificationsFacade, weather: WeatherService, clock: Clock
    ): SendHikeReminder = SendHikeReminderImpl(hikes, trails, notifications, weather, clock)
}

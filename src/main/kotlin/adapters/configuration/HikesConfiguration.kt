// SEG3102 Project. Mark Chen, 300354734

package adapters.configuration

import application.common.AuthenticatedActorResolver
import application.usecases.BrowseHikes
import application.usecases.CancelHike
import application.usecases.CreateHike
import application.usecases.ListTrails
import application.usecases.ViewTrailRoute
import application.usecases.implementation.BrowseHikesImpl
import application.usecases.implementation.CancelHikeImpl
import application.usecases.implementation.CreateHikeImpl
import application.usecases.implementation.ListTrailsImpl
import application.usecases.implementation.ViewTrailRouteImpl
import domain.common.DomainOperations
import domain.hikers.HikerRepository
import domain.hikers.HikersFacade
import domain.hikes.HikeFactory
import domain.hikes.HikeRepository
import domain.hikes.HikesFacade
import domain.notifications.NotificationsFacade
import domain.registrations.HikeRosterFactory
import domain.registrations.HikeRosterRepository
import domain.registrations.RegistrationsFacade
import domain.trails.TrailsFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

/**
 * Member 3 wiring: the hikes facade and the Browse Hikes, Create Hike, Cancel Hike and List Trails
 * use cases. The domain and application classes are plain Kotlin; Spring only passes the adapters
 * to their constructors here.
 *
 * Beans this needs from the other members: DomainOperations, Clock and AuthenticatedActorResolver
 * (Member 1), HikersFacade (Member 2), HikeRosterRepository, HikeRosterFactory and
 * RegistrationsFacade (Member 4), TrailsFacade and NotificationsFacade (Member 5).
 */
@Configuration(proxyBeanMethods = false)
class HikesConfiguration {
    @Bean
    fun hikesFacade(hikes: HikeRepository, hikers: HikerRepository, trails: TrailsFacade, factory: HikeFactory,
        rosters: HikeRosterRepository, rosterFactory: HikeRosterFactory, operations: DomainOperations) =
        HikesFacade(hikes, hikers, trails, factory, rosters, rosterFactory, operations)

    @Bean
    fun browseHikes(hikes: HikesFacade, trails: TrailsFacade, hikers: HikersFacade,
        registrations: RegistrationsFacade, clock: Clock): BrowseHikes =
        BrowseHikesImpl(hikes, trails, hikers, registrations, clock)

    @Bean
    fun createHike(hikes: HikesFacade, actors: AuthenticatedActorResolver, clock: Clock): CreateHike =
        CreateHikeImpl(hikes, actors, clock)

    @Bean
    fun cancelHike(hikes: HikesFacade, registrations: RegistrationsFacade, notifications: NotificationsFacade,
        actors: AuthenticatedActorResolver, clock: Clock): CancelHike =
        CancelHikeImpl(hikes, registrations, notifications, actors, clock)

    @Bean
    fun listTrails(trails: TrailsFacade, actors: AuthenticatedActorResolver): ListTrails =
        ListTrailsImpl(trails, actors)

    /** D3 bonus (hiking map). */
    @Bean
    fun viewTrailRoute(trails: TrailsFacade): ViewTrailRoute = ViewTrailRouteImpl(trails)
}

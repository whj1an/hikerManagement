package adapters.configuration

import application.common.AuthenticatedActorResolver
import application.usecases.CancelSignUp
import application.usecases.CloseHike
import application.usecases.SignUpForHike
import application.usecases.SendHikeReminder
import application.usecases.implementation.RunHikeJobsImpl
import application.usecases.implementation.CancelSignUpImpl
import application.usecases.implementation.CloseHikeImpl
import application.usecases.implementation.SignUpForHikeImpl
import domain.common.DomainOperations
import domain.hikers.HikerRepository
import domain.hikes.HikeRepository
import domain.hikes.HikesFacade
import domain.identity.SystemActor
import domain.notifications.*
import domain.registrations.HikeRosterRepository
import domain.registrations.RegistrationsFacade
import domain.registrations.SignUpIdFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import java.time.Clock

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class RegistrationsConfiguration {
    @Bean
    fun registrationsFacade(rosters: HikeRosterRepository, hikes: HikeRepository, hikers: HikerRepository,
        ids: SignUpIdFactory, operations: DomainOperations) =
        RegistrationsFacade(rosters, hikes, hikers, ids, operations)

    @Bean
    fun notificationsFacade(notifications: NotificationRepository, batches: ReminderBatchRepository,
        factory: NotificationFactory, batchFactory: ReminderBatchFactory, hikes: HikeRepository,
        rosters: HikeRosterRepository, hikers: HikerRepository, operations: DomainOperations) =
        NotificationsFacade(notifications, batches, factory, batchFactory, hikes, rosters, hikers, operations)

    @Bean
    fun signUpForHike(registrations: RegistrationsFacade, actors: AuthenticatedActorResolver,
        notifications: NotificationsFacade, clock: Clock): SignUpForHike =
        SignUpForHikeImpl(registrations, actors, notifications, clock)

    @Bean
    fun cancelSignUp(registrations: RegistrationsFacade, notifications: NotificationsFacade,
        actors: AuthenticatedActorResolver, clock: Clock): CancelSignUp =
        CancelSignUpImpl(registrations, notifications, actors, SystemActor("waitlist-promotion", "promoteWaitlist"), clock)

    @Bean
    fun runHikeJobs(hikes: HikesFacade, close: CloseHike, reminders: SendHikeReminder,
        actors: AuthenticatedActorResolver, clock: Clock) = RunHikeJobsImpl(hikes, close, reminders, actors, clock)

    @Bean
    fun closeHike(hikes: HikesFacade, clock: Clock): CloseHike = CloseHikeImpl(hikes, clock)
}

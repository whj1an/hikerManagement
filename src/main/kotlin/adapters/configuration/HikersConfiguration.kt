// SEG3102 Project. Haojian Wang, 300411829

package adapters.configuration

import application.common.AuthenticatedActorResolver
import application.services.PasswordHasher
import application.usecases.RegisterHiker
import application.usecases.UpdateHiker
import application.usecases.ViewHiker
import application.usecases.implementation.RegisterHikerImpl
import application.usecases.implementation.UpdateHikerImpl
import application.usecases.implementation.ViewHikerImpl
import domain.common.DomainOperations
import domain.hikers.HikerFactory
import domain.hikers.HikerRepository
import domain.hikers.HikersFacade
import domain.hikers.InvitationRepository
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.identity.UserAccountFactory
import domain.identity.UserAccountRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

// Creates the hikers facade and the hiker use cases.
// From Member 1 it needs: UserAccountRepository, UserAccountFactory, PasswordHasher, AuthenticatedActorResolver.
@Configuration
class HikersConfiguration {
    @Bean
    fun hikersFacade(hikers: HikerRepository, invitations: InvitationRepository, factory: HikerFactory,
                     accounts: UserAccountRepository, accountFactory: UserAccountFactory,
                     operations: DomainOperations): HikersFacade {
        return HikersFacade(hikers, invitations, factory, accounts, accountFactory, operations)
    }

    @Bean
    fun registerHiker(hikers: HikersFacade, passwords: PasswordHasher, clock: Clock): RegisterHiker {
        // Nobody is signed in during registration, so the system is recorded as the actor.
        val registrationActor = ActorRef(ActorKind.SYSTEM, jobId = "hiker-registration")
        return RegisterHikerImpl(hikers, passwords, registrationActor, clock)
    }

    @Bean
    fun updateHiker(hikers: HikersFacade, actors: AuthenticatedActorResolver, clock: Clock): UpdateHiker {
        return UpdateHikerImpl(hikers, actors, clock)
    }

    @Bean
    fun viewHiker(hikers: HikersFacade, actors: AuthenticatedActorResolver): ViewHiker {
        return ViewHikerImpl(hikers, actors)
    }
}

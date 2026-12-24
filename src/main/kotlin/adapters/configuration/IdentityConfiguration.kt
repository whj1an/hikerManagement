// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package adapters.configuration

import application.usecases.CurrentSession
import application.usecases.SignIn
import application.usecases.SignOut
import application.usecases.implementation.CurrentSessionImpl
import application.usecases.implementation.SignInImpl
import application.usecases.implementation.SignOutImpl
import domain.common.DomainOperations
import domain.hikers.HikersFacade
import domain.identity.IdentityFacade
import domain.identity.PasswordVerifier
import domain.identity.SessionFactory
import domain.identity.SessionRepository
import domain.identity.UserAccountRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration

// Creates the identity facade and the Sign In / Sign Out use cases.
@Configuration
class IdentityConfiguration {
    @Bean
    fun identityFacade(accounts: UserAccountRepository, sessions: SessionRepository, factory: SessionFactory,
                       verifier: PasswordVerifier, operations: DomainOperations): IdentityFacade {
        return IdentityFacade(accounts, sessions, factory, verifier, operations)
    }

    @Bean
    fun currentSession(identity: IdentityFacade, hikers: HikersFacade, clock: Clock) =
        CurrentSessionImpl(identity, hikers, clock)

    @Bean
    fun signIn(identity: IdentityFacade, sessions: CurrentSession, clock: Clock,
               @Value("\${carhms.session.hours:8}") hours: Long): SignIn =
        SignInImpl(identity, sessions, clock, Duration.ofHours(hours))

    @Bean
    fun signOut(identity: IdentityFacade, clock: Clock): SignOut = SignOutImpl(identity, clock)
}

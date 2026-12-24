// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.common.ActorContext
import application.common.CommandResult
import application.usecases.*
import application.usecases.implementation.*
import contracts.testStubs.factories.*
import contracts.testStubs.repositories.*
import contracts.testStubs.services.*
import domain.common.DomainEvent
import domain.common.DomainOperations
import domain.hikers.HikersFacade
import domain.hikes.HikesFacade
import domain.identity.ActorKind
import domain.identity.ActorRef
import domain.identity.SystemActor
import domain.identity.IdentityFacade
import domain.notifications.Notification
import domain.notifications.NotificationsFacade
import domain.registrations.RegistrationsFacade
import domain.trails.TrailsFacade
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.test.assertIs
import application.common.Role as ActorRole

/** Who issues the command under test. */
sealed interface Caller {
    data object Visitor : Caller
    data class Member(val hiker: HikerFixture) : Caller
    data class Admin(val admin: AdminFixture) : Caller
}

/**
 * Scenario state shared by every step class (picocontainer creates one World per scenario).
 * It wires the domain facades to the test stubs and builds the use case implementations under test.
 */
class World {
    val zone: ZoneId = ZoneId.of("America/Toronto")
    val clock = ServerClockStub(OffsetDateTime.parse("2026-10-11T09:00:00-04:00").toInstant())

    // Services
    val emitter = EventEmitterStub()
    val transactions = TransactionRunnerStub()
    val operations = DomainOperations(transactions, emitter)
    val passwordHasher = PasswordHasherStub()
    val passwordVerifier = PasswordVerifierStub()
    val email = EmailServiceStub()
    val weather = WeatherServiceStub()

    // Factories
    val hikerFactory = HikerFactoryStub()
    val invitationFactory = InvitationFactoryStub()
    val accountFactory = UserAccountFactoryStub()
    val sessionFactory = SessionFactoryStub()
    val hikeFactory = HikeFactoryStub()
    val rosterFactory = HikeRosterFactoryStub()
    val signUpIds = SignUpIdFactoryStub()
    val notificationFactory = NotificationFactoryStub()
    val batchFactory = ReminderBatchFactoryStub()
    val trailFactory = TrailFactoryStub()
    val importFactory = TrailDataImportFactoryStub()
    val seasonFactory = SeasonPolicyFactoryStub()

    // Repositories
    val hikerRepository = HikerRepositoryStub()
    val invitationRepository = InvitationRepositoryStub()
    val accountRepository = UserAccountRepositoryStub()
    val sessionRepository = SessionRepositoryStub()
    val hikeRepository = HikeRepositoryStub()
    val rosterRepository = HikeRosterRepositoryStub()
    val trailRepository = TrailRepositoryStub()
    val importRepository = TrailDataImportRepositoryStub()
    val seasonRepository = SeasonPolicyRepositoryStub(seasonFactory.create())
    val notificationRepository = NotificationRepositoryStub()
    val batchRepository = ReminderBatchRepositoryStub()

    // Domain facades
    val hikersFacade = HikersFacade(hikerRepository, invitationRepository, hikerFactory, accountRepository,
        accountFactory, operations)
    val identityFacade = IdentityFacade(accountRepository, sessionRepository, sessionFactory, passwordVerifier, operations)
    val trailsFacade = TrailsFacade(trailRepository, importRepository, seasonRepository)
    val hikesFacade = HikesFacade(hikeRepository, hikerRepository, trailsFacade, hikeFactory, rosterRepository,
        rosterFactory, operations)
    val registrationsFacade = RegistrationsFacade(rosterRepository, hikeRepository, hikerRepository, signUpIds, operations)
    val notificationsFacade = NotificationsFacade(notificationRepository, batchRepository, notificationFactory,
        batchFactory, hikeRepository, rosterRepository, hikerRepository, operations)

    // Use cases under test
    /** Resolves ActorContext to a domain identity the way the server's authentication adapter would. */
    val actorResolver = AuthenticatedActorResolverStub(accountRepository)
    val registrationActor = ActorRef(ActorKind.SYSTEM, jobId = "hiker-registration")
    val promotionActor = SystemActor("waitlist-promotion", "Waitlist promotion")

    val browseHikes: BrowseHikes by lazy {
        BrowseHikesImpl(hikesFacade, trailsFacade, hikersFacade, registrationsFacade, clock)
    }
    val registerHiker: RegisterHiker by lazy { RegisterHikerImpl(hikersFacade, passwordHasher, registrationActor, clock) }
    val createHike: CreateHike by lazy { CreateHikeImpl(hikesFacade, actorResolver, clock) }
    val signUpForHike: SignUpForHike by lazy { SignUpForHikeImpl(registrationsFacade, actorResolver, notificationsFacade, clock) }
    val cancelSignUp: CancelSignUp by lazy { CancelSignUpImpl(registrationsFacade, notificationsFacade, actorResolver, promotionActor, clock) }
    val updateHiker: UpdateHiker by lazy { UpdateHikerImpl(hikersFacade, actorResolver, clock) }
    val closeHike: CloseHike by lazy { CloseHikeImpl(hikesFacade, clock) }
    val sendHikeReminder: SendHikeReminder by lazy {
        SendHikeReminderImpl(hikesFacade, trailsFacade, notificationsFacade, weather, clock)
    }
    val cancelHike: CancelHike by lazy { CancelHikeImpl(hikesFacade, registrationsFacade, notificationsFacade, actorResolver, clock) }

    // Fixture bookkeeping (see Fixtures.kt)
    var sequence = 0
    val trailSpecs = linkedMapOf<String, TrailSpec>()
    var adminFixture: AdminFixture? = null
    var organizerFixture: HikerFixture? = null

    // Command under test
    var caller: Caller = Caller.Visitor
    var result: CommandResult<*>? = null
    private var eventMark = 0
    private var notificationMark = 0

    /** Context of an authenticated caller, or null for a visitor; an administrator has no hiker, so it uses the AccountId. */
    fun actorContext(): ActorContext? = when (val c = caller) {
        Caller.Visitor -> null
        is Caller.Member -> contextOf(c.hiker)
        is Caller.Admin -> ActorContext(c.admin.accountId.value.toString(), setOf(ActorRole.ADMINISTRATOR))
    }

    /** For commands whose interface needs a context: a visitor is an identity the server cannot resolve. */
    fun requiredActorContext(): ActorContext = actorContext() ?: ActorContext("anonymous", emptySet())

    /**
     * Context for the given hiker: HIKER, plus ORGANIZER once certified.
     * userId is the HikerId, as the use case realizations convert it (D2 section 6.1).
     */
    fun contextOf(hiker: HikerFixture): ActorContext {
        val certified = hikerRepository.findById(hiker.hikerId)?.certification != null
        val roles = if (certified) setOf(ActorRole.HIKER, ActorRole.ORGANIZER) else setOf(ActorRole.HIKER)
        return ActorContext(hiker.hikerId.value.toString(), roles)
    }

    /** Runs the command under test and remembers what existed before it, for the rejection invariant. */
    fun <T> command(block: () -> CommandResult<T>): CommandResult<T> {
        eventMark = emitter.count
        notificationMark = notificationRepository.all().size
        return block().also { result = it }
    }

    /** Events emitted since the command under test started. */
    fun eventsSinceCommand(): List<DomainEvent> = emitter.since(eventMark)
    /** Notifications queued since the command under test started. */
    fun notificationsSinceCommand(): List<Notification> = notificationRepository.all().drop(notificationMark)

    /** Result of the command under test, failing the step if it was rejected. */
    inline fun <reified T> success(): T {
        val r = result
        assertIs<CommandResult.Success<*>>(r, "Expected a successful command but got $r")
        return assertIs<T>(r.value)
    }
}

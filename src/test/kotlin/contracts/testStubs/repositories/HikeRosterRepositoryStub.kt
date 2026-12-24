// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.repositories

import domain.hikes.HikeId
import domain.registrations.HikeRoster
import domain.registrations.HikeRosterRepository
import domain.registrations.SignUpId

class HikeRosterRepositoryStub : HikeRosterRepository {
    private val rosters = linkedMapOf<HikeId, HikeRoster>()

    /** Finds the roster of a hike. */
    override fun findByHikeId(hikeId: HikeId): HikeRoster? = rosters[hikeId]
    /** Finds the roster that holds the sign-up. */
    override fun findBySignUpId(signUpId: SignUpId): HikeRoster? =
        rosters.values.firstOrNull { roster -> roster.signUps.any { it.id == signUpId } }
    /** Stores or replaces the roster. */
    override fun save(roster: HikeRoster, expectedVersion: Long) { rosters[roster.hikeId] = roster }
}

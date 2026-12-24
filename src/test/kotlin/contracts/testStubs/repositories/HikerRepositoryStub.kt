// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.repositories

import domain.hikers.*

/** In-memory store. Like the real adapter, a save rejects an email already used by another hiker. */
class HikerRepositoryStub : HikerRepository {
    private val hikers = linkedMapOf<HikerId, Hiker>()

    /** Finds a hiker by ID. */
    override fun findById(id: HikerId): Hiker? = hikers[id]
    /** Finds a hiker by email. */
    override fun findByEmail(email: EmailAddress): Hiker? = hikers.values.firstOrNull { it.email == email }
    /** Stores the hiker, rejecting an email another hiker already uses. */
    override fun save(hiker: Hiker, expectedVersion: Long) {
        require(hikers.values.none { it.id != hiker.id && it.email == hiker.email }) { "Email already used" }
        hikers[hiker.id] = hiker
    }

    /** All stored hikers. */
    fun all(): List<Hiker> = hikers.values.toList()
}

class InvitationRepositoryStub : InvitationRepository {
    private val invitations = linkedMapOf<String, Invitation>()

    /** Finds an invitation by code. */
    override fun findByCode(code: String): Invitation? = invitations[code]
    /** Stores or replaces the invitation. */
    override fun save(invitation: Invitation, expectedVersion: Long) { invitations[invitation.code] = invitation }
}

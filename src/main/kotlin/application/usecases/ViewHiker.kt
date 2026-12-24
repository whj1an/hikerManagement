// SEG3102 Project. Haojian Wang, 300411829

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.results.HikerDetails

// Reads a hiker's data so the Update Hiker page can show it (change C03).
interface ViewHiker {
    // Only the hiker themselves or an administrator can see the profile.
    fun viewHiker(hikerId: String, actor: ActorContext): CommandResult<HikerDetails>

    // Only an administrator can search by email.
    fun findHikerByEmail(email: String, actor: ActorContext): CommandResult<HikerDetails>
}

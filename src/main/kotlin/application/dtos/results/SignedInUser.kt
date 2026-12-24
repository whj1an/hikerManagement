// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

package application.dtos.results

import application.common.Role

/**
 * The signed-in user. userId is the HikerId of a hiker, or the AccountId of an administrator
 * (same as ActorContext). The password is never part of it.
 */
data class SignedInUser(
    val sessionToken: String,
    val userId: String,
    val displayName: String,
    val roles: Set<Role>,
)

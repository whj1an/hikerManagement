/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikers

import domain.identity.ActorRef
import java.time.Instant
import java.time.LocalDate

interface HikerFactory {
    fun create(email: EmailAddress, profile: HikerProfile, waiver: WaiverAcceptance,
        today: LocalDate, actor: ActorRef, now: Instant): Hiker
}
interface InvitationFactory { fun create(code: String): Invitation }

/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.common

enum class Role { HIKER, ORGANIZER, ADMINISTRATOR }

/** Established by authentication infrastructure, never bound from public form input. */
data class ActorContext(val userId: String, val roles: Set<Role>)

/** Established by the scheduler; validation must restrict it to trusted system callers. */
data class SystemContext(val jobId: String)

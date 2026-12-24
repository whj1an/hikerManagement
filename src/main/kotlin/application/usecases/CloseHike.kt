/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.CommandResult
import application.common.SystemContext
import application.dtos.results.CloseHikeResult

interface CloseHike {
    /** UC08: Trusted scheduled command. Use server time, audit as SYSTEM, and safely repeat without duplicate transitions. */
    fun closeHike(hikeId: String, system: SystemContext): CommandResult<CloseHikeResult>
}

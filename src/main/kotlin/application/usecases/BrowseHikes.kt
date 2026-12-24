/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.ActorContext
import application.common.CommandResult
import application.dtos.queries.HikeSearchDto
import application.dtos.results.BrowseHikesResult

interface BrowseHikes {
    /** UC01: Public browsing. Skill-only filtering requires a signed-in hiker. A03 controls full-hike visibility. */
    fun browseHikes(dto: HikeSearchDto, actor: ActorContext? = null): CommandResult<BrowseHikesResult>
}

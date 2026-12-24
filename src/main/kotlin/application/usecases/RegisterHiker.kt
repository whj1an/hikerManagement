/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.usecases

import application.common.CommandResult
import application.dtos.queries.HikerCreateDto
import application.dtos.results.RegisterHikerResult

interface RegisterHiker {
    /** UC02: Public invitation-based registration. Never persist/log a plaintext password; validate waiver and age. */
    fun registerHiker(dto: HikerCreateDto): CommandResult<RegisterHikerResult>
}

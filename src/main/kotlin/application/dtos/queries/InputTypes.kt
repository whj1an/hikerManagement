/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package application.dtos.queries

import java.time.LocalDate

enum class SkillLevel { BEGINNER, INTERMEDIATE, ADVANCED, EXPERT }
enum class TrailDifficulty { EASY, MODERATE, DIFFICULT, MOST_DIFFICULT }
enum class MembershipStatus { ACTIVE, EXPIRED, SUSPENDED }

data class EmergencyContactInput(val name: String, val phone: String)

/** Complete replacement of editable profile data. Membership/certification are separate commands. */
data class HikerProfileInput(
    val name: String,
    val email: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContact: EmergencyContactInput,
    val skillLevel: SkillLevel
)

data class WaiverAcceptanceInput(val accepted: Boolean, val guardianName: String? = null)

data class LeaderCertificationInput(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: TrailDifficulty
)

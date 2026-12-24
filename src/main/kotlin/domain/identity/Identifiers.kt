/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.identity

import java.util.UUID

@JvmInline
value class AccountId(val value: UUID)

@JvmInline
value class SessionId(val value: UUID)

/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.registrations

import domain.hikes.Capacity
import domain.hikes.HikeId

interface HikeRosterFactory { fun create(hikeId: HikeId, capacity: Capacity): HikeRoster }
fun interface SignUpIdFactory { fun nextId(): SignUpId }

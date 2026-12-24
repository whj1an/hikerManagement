/*
 * Author: Miller Ding
 * Student Number: 300361017
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

package domain.hikes

interface HikeRepository {
    fun findById(id: HikeId): Hike?
    fun findAll(): List<Hike>
    fun save(hike: Hike, expectedVersion: Long = hike.version)
}

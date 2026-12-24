// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** A server clock the scenarios can set; the use cases read it as a java.time.Clock. */
class ServerClockStub(var current: Instant, private val zoneId: ZoneId = ZoneId.of("America/Toronto")) : Clock() {
    /** The time the scenario set. */
    fun now(): Instant = current

    /** The time the scenario set, as Clock.instant(). */
    override fun instant(): Instant = current

    /** The server zone. */
    override fun getZone(): ZoneId = zoneId

    /** A view of this clock in another zone that still follows the time the scenario sets. */
    override fun withZone(zone: ZoneId): Clock = object : Clock() {
        override fun instant(): Instant = current
        override fun getZone(): ZoneId = zone
        override fun withZone(zone: ZoneId): Clock = this@ServerClockStub.withZone(zone)
    }
}

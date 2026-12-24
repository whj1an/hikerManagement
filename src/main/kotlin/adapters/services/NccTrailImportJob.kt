package adapters.services

import domain.common.TransactionRunner
import domain.trails.*
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock

@Component
class NccTrailImportJob(
    private val source: NccTrailSource,
    private val trails: TrailRepository,
    private val imports: TrailDataImportRepository,
    private val trailFactory: TrailFactory,
    private val importFactory: TrailDataImportFactory,
    private val transactions: TransactionRunner,
    private val jdbc: JdbcTemplate
) {
    private val clock = Clock.systemUTC()
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(
        initialDelayString = "\${carhms.ncc.initial-delay-ms:1000}",
        fixedDelayString = "\${carhms.ncc.refresh-ms:21600000}"
    )
    fun refresh() {
        val snapshot = importFactory.create(clock.instant())
        try {
            val incoming = source.fetch()
            transactions.inTransaction {
                // Serialize writes from all app instances, without holding a DB lock during HTTP.
                jdbc.execute("SELECT pg_advisory_xact_lock(310260)")
                if (imports.latestSuccessful()?.startedAt?.isAfter(snapshot.startedAt) == true) return@inTransaction
                val existing = trails.findAll().associateBy { it.id }
                val seen = incoming.mapTo(mutableSetOf()) { it.id }
                for (record in incoming) {
                    val row = trailFactory.create(record.id, record.name, record.type, record.surface,
                        record.difficulty, record.season, record.parking, true, true, true, snapshot.id,
                        record.location, record.route, record.route.points.first())
                    trails.save(row, existing[record.id]?.version ?: 0)
                }
                for (old in existing.values.filter { it.id.value.startsWith("ncc-") && it.listedInLatestImport && it.id !in seen }) {
                    val unlisted = trailFactory.create(old.id, old.name, old.type, old.surface,
                        old.difficulty, old.openSeason, old.parkingAvailable, old.hikingPermitted,
                        old.inNationalCapitalRegion, false, old.lastImportId, old.location, old.geometry, old.startingPoint)
                    trails.save(unlisted, old.version)
                }
                snapshot.succeed(seen, clock.instant())
                imports.save(snapshot)
                log.info("NCC trail snapshot contains {} trails", seen.size)
            }
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (failure: Exception) {
            log.warn("NCC trail refresh failed, retaining the last successful snapshot", failure)
            val failed = TrailDataImport(snapshot.id, snapshot.startedAt)
            failed.fail(clock.instant())
            imports.save(failed)
        }
    }
}

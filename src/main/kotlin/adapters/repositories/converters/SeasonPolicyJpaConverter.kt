package adapters.repositories.converters

import com.fasterxml.jackson.databind.ObjectMapper
import domain.trails.*
import java.time.*
import java.util.UUID
import infrastructure.jpa.entities.trails.SeasonPolicyRow

internal object SeasonPolicyJpaConverter {
    private val json = ObjectMapper()

    fun SeasonPolicyRow.toDomain() = SeasonPolicy(SeasonPolicyId(id), ZoneId.of(timeZone), json.readTree(windowsJson).map {
        SeasonWindow(OpenSeason.valueOf(it.path(0).asText()), MonthDay.parse(it.path(1).asText()), MonthDay.parse(it.path(2).asText()))
    }, checkNotNull(version))

    fun fromDomain(n: SeasonPolicy) = SeasonPolicyRow(
        n.id.value, n.timeZone.id, json.writeValueAsString(n.windows.map {
        listOf(it.season.name, it.startsOn.toString(), it.endsOn.toString())
    })
    )

    fun copyInto(source: SeasonPolicyRow, target: SeasonPolicyRow) {
        target.timeZone = source.timeZone
        target.windowsJson = source.windowsJson
    }
}

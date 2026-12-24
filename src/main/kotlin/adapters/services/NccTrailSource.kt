package adapters.services

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import domain.trails.*
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration

internal data class NccTrail(
    val id: TrailId, val name: String, val type: String, val surface: String,
    val difficulty: TrailDifficulty, val season: OpenSeason, val parking: Boolean,
    val location: TrailLocation, val route: RouteGeometry
)

@Component
class NccTrailSource(
    @param:Value("\${carhms.ncc.url:https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/Pistes_et_sentiers_de_la_CCN/FeatureServer/1/query}")
    private val endpoint: String
) {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()
    private val json = ObjectMapper()

    internal fun fetch(): List<NccTrail> {
        val result = mutableListOf<NccTrail>()
        var previousId = 0L
        // Keyset pagination avoids skipped/duplicated records when OBJECTIDs are sparse.
        repeat(50) {
            val where = URLEncoder.encode("HIKING = 'Y' AND OBJECTID > $previousId", UTF_8)
            val fields = "OBJECTID,TRAIL_NAME,TRAIL_NAME_FR,TRAIL_TYPE,SURFACE,PARKING,SEASON,DIFFICULTY,SECTOR,PORTFOLIO"
            val uri = URI.create("$endpoint?where=$where&outFields=$fields&outSR=4326&returnGeometry=true" +
                "&orderByFields=OBJECTID&resultRecordCount=250&f=json")
            val request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
            if (response.statusCode() != 200) throw IOException("NCC HTTP ${response.statusCode()}")
            val payload = json.readTree(response.body())
            val features = payload.path("features")
            require(features.isArray && !payload.has("error")) { "Invalid NCC response" }
            for (feature in features) {
                val id = feature.path("attributes").path("OBJECTID").asLong()
                require(id > previousId) { "NCC OBJECTIDs are missing or out of order" }
                previousId = id
                decode(feature, id)?.let(result::add)
            }
            if (!payload.path("exceededTransferLimit").asBoolean() && features.size() < 250) {
                require(result.isNotEmpty()) { "NCC returned no usable trails" }
                return result
            }
            require(!features.isEmpty) { "NCC returned an empty continuation page" }
        }
        error("NCC pagination limit exceeded")
    }

    private fun decode(feature: JsonNode, id: Long): NccTrail? {
        val fields = feature.path("attributes")
        fun label(key: String) = fields.path(key).asText("").substringBefore(" / ").trim()
        val name = sequenceOf("TRAIL_NAME", "TRAIL_NAME_FR")
            .map { fields.path(it).asText("").trim() }
            .firstOrNull { it.isNotEmpty() && it.uppercase() !in setOf("N/A", "UNKNOWN", "INCONNU") }
            ?: return null
        val region = label("PORTFOLIO")
        if (region !in setOf("Gatineau Park", "Greenbelt", "Ontario Urban Lands", "Québec Urban Lands")) return null
        val difficulty = when (label("DIFFICULTY")) {
            "Easy" -> TrailDifficulty.EASY
            "Moderate" -> TrailDifficulty.MODERATE
            "Difficult" -> TrailDifficulty.DIFFICULT
            "Most Difficult" -> TrailDifficulty.MOST_DIFFICULT
            else -> return null
        }
        val season = when (label("SEASON")) {
            "Year-Round" -> OpenSeason.YEAR_ROUND
            "Summer" -> OpenSeason.SUMMER
            "Winter" -> OpenSeason.WINTER
            else -> return null
        }
        val type = when (fields.path("TRAIL_TYPE").asInt()) {
            4 -> "Multi-use pathway"
            5 -> "Multi-use pathway link"
            7 -> "Trail"
            8 -> "Trail link"
            9 -> "Segregated pathway"
            10 -> "Segregated pathway link"
            else -> return null
        }
        val path = feature.path("geometry").path("paths").filter { it.isArray && it.size() >= 2 }
            .maxByOrNull { it.size() } ?: return null
        val points = path.map {
            require(it.path(0).isNumber && it.path(1).isNumber) { "Invalid NCC coordinate for $id" }
            GeoPoint(it.path(1).doubleValue(), it.path(0).doubleValue())
        }
        return NccTrail(TrailId("ncc-$id"), name, type, label("SURFACE").ifBlank { "Unknown" },
            difficulty, season, fields.path("PARKING").asText() == "Y",
            TrailLocation(label("SECTOR").ifBlank { region }, region), RouteGeometry(points))
    }
}

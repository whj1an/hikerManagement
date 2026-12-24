package adapters.services

import application.services.WeatherService
import com.fasterxml.jackson.databind.ObjectMapper
import domain.notifications.Precipitation
import domain.trails.GeoPoint
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.LocalDate

@Component
class OpenMeteoWeatherService(
    @param:Value("\${carhms.weather.url:https://api.open-meteo.com/v1/forecast}") private val endpoint: String,
    @param:Value("\${carhms.weather.timeout-ms:2000}") private val timeoutMs: Int
) : WeatherService {
    private val json = ObjectMapper()
    private val log = LoggerFactory.getLogger(javaClass)

    init {
        require(timeoutMs in 1..10_000)
    }

    override fun precipitationAt(point: GeoPoint, date: LocalDate): Precipitation? = try {
        val query = "latitude=${point.latitude}&longitude=${point.longitude}" +
            "&daily=rain_sum,showers_sum,snowfall_sum&timezone=America%2FToronto&start_date=$date&end_date=$date"
        val uri = URI.create("$endpoint?$query")
        require(uri.scheme in setOf("http", "https"))
        val connection = uri.toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        connection.instanceFollowRedirects = false
        try {
            if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
            val daily = connection.inputStream.use { json.readTree(it.readNBytes(65537)) }.path("daily")
            val index = daily.path("time").indexOfFirst { it.asText() == date.toString() }
            val snow = daily.path("snowfall_sum").path(index)
            val rain = daily.path("rain_sum").path(index)
            val showers = daily.path("showers_sum").path(index)
            when {
                snow.isNumber && snow.doubleValue() > 0 -> Precipitation.SNOW
                listOf(rain, showers).any { it.isNumber && it.doubleValue() > 0 } -> Precipitation.RAIN
                else -> null
            }
        } finally {
            connection.disconnect()
        }
    } catch (failure: IOException) {
        log.warn("Open-Meteo forecast unavailable ({})", failure.javaClass.simpleName)
        null
    } catch (failure: IllegalArgumentException) {
        log.warn("Open-Meteo endpoint is invalid")
        null
    }
}

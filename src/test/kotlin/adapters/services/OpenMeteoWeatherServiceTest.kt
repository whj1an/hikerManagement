package adapters.services

import com.sun.net.httpserver.HttpServer
import domain.notifications.Precipitation
import domain.trails.GeoPoint
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OpenMeteoWeatherServiceTest {
    private val date = LocalDate.parse("2026-12-06")
    private val point = GeoPoint(45.4, -75.7)

    @Test
    fun `selects the Toronto forecast date and prioritizes snow`() {
        withServer("""{"daily":{"time":["2026-12-05","2026-12-06"],"rain_sum":[0,4],
            "showers_sum":[0,0],"snowfall_sum":[0,2]}}""") { service ->
            assertEquals(Precipitation.SNOW, service.precipitationAt(point, date))
            assertNull(service.precipitationAt(point, date.plusDays(1)))
        }
    }

    @Test
    fun `showers count as rain`() {
        withServer("""{"daily":{"time":["2026-12-06"],"rain_sum":[0],"showers_sum":[1],"snowfall_sum":[0]}}""") {
            assertEquals(Precipitation.RAIN, it.precipitationAt(point, date))
        }
    }

    @Test
    fun `service timeout and bad data both yield no warning`() {
        withServer("not-json") { assertNull(it.precipitationAt(point, date)) }
        withServer("{}", delay = 400, timeout = 50) { assertNull(it.precipitationAt(point, date)) }
        withServer("{}", status = 503) { assertNull(it.precipitationAt(point, date)) }
    }

    private fun withServer(body: String, delay: Long = 0, timeout: Int = 1000, status: Int = 200,
        test: (OpenMeteoWeatherService) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/forecast") { exchange ->
            exchange.use {
                if (delay > 0) Thread.sleep(delay)
                val bytes = body.toByteArray()
                it.sendResponseHeaders(status, bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
        server.start()
        try {
            test(OpenMeteoWeatherService("http://127.0.0.1:${server.address.port}/forecast", timeout))
        } finally {
            server.stop(0)
        }
    }
}

// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import application.services.WeatherService
import domain.notifications.Precipitation
import domain.trails.GeoPoint
import java.time.LocalDate

class WeatherServiceStub : WeatherService {
    data class Request(val location: GeoPoint, val date: LocalDate)

    var available = true
    var predicted: Precipitation? = null
    val requests = mutableListOf<Request>()

    /** Records the request, then returns the predicted precipitation, or null when the service is unavailable. */
    override fun precipitationAt(point: GeoPoint, date: LocalDate): Precipitation? {
        requests.add(Request(point, date))
        return if (available) predicted else null
    }
}

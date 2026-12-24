package application.services

import domain.notifications.Precipitation
import domain.trails.GeoPoint
import java.time.LocalDate

fun interface WeatherService {
    /** Returns null when there is no rain or snow forecast, or when a forecast is unavailable. */
    fun precipitationAt(point: GeoPoint, date: LocalDate): Precipitation?
}

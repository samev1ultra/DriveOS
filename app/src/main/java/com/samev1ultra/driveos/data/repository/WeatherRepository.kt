package com.samev1ultra.driveos.data.repository

import android.content.Context
import android.location.Geocoder
import com.samev1ultra.driveos.core.database.WeatherCacheDao
import com.samev1ultra.driveos.core.database.WeatherCacheEntity
import com.samev1ultra.driveos.data.remote.GeocodingResultDto
import com.samev1ultra.driveos.data.remote.OpenMeteoForecastApi
import com.samev1ultra.driveos.data.remote.OpenMeteoGeocodingApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale

data class WeatherState(
    val locationName: String = "Location Unavailable",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val temperatureC: Double = 0.0,
    val apparentTempC: Double = 0.0,
    val humidityPercent: Int = 0,
    val windSpeedKmh: Double = 0.0,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val updatedAtMillis: Long = 0L,
    val isCached: Boolean = false,
    val hasData: Boolean = false
) {
    val conditionLabel: String
        get() = wmoCodeToCondition(weatherCode)

    companion object {
        fun wmoCodeToCondition(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Fog"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75 -> "Snowfall"
            77 -> "Snow Grains"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Thunderstorm & Hail"
            else -> "Fair"
        }
    }
}

class WeatherRepository(
    private val context: Context,
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val weatherCacheDao: WeatherCacheDao
) {
    val cachedWeather: Flow<WeatherCacheEntity?> = weatherCacheDao.observeCachedWeather()

    suspend fun refreshWeather(
        latitude: Double,
        longitude: Double,
        preferredName: String? = null
    ): Result<WeatherState> = withContext(Dispatchers.IO) {
        runCatching {
            val response = forecastApi.getCurrentWeather(latitude = latitude, longitude = longitude)
            val current = response.current ?: error("Weather payload missing current block")
            val resolvedName = preferredName?.takeIf { it.isNotBlank() }
                ?: reverseGeocodeCity(latitude, longitude)
                ?: String.format(Locale.US, "%.2f, %.2f", latitude, longitude)

            val now = System.currentTimeMillis()
            val entity = WeatherCacheEntity(
                id = 1,
                locationName = resolvedName,
                latitude = latitude,
                longitude = longitude,
                temperatureC = current.temperature2m,
                apparentTempC = current.apparentTemperature,
                humidityPercent = current.relativeHumidity2m,
                windSpeedKmh = current.windSpeed10m,
                weatherCode = current.weatherCode,
                isDay = current.isDay == 1,
                updatedAtMillis = now
            )
            weatherCacheDao.upsertWeather(entity)
            entity.toState(isCached = false)
        }
    }

    suspend fun searchCities(query: String): Result<List<GeocodingResultDto>> = withContext(Dispatchers.IO) {
        runCatching {
            if (query.trim().length < 2) emptyList()
            else geocodingApi.searchCity(query.trim()).results.orEmpty()
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeCity(lat: Double, lon: Double): String? {
        return runCatching {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val first = addresses?.firstOrNull()
            first?.locality ?: first?.subAdminArea ?: first?.adminArea
        }.getOrNull()
    }
}

fun WeatherCacheEntity.toState(isCached: Boolean = true): WeatherState = WeatherState(
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    temperatureC = temperatureC,
    apparentTempC = apparentTempC,
    humidityPercent = humidityPercent,
    windSpeedKmh = windSpeedKmh,
    weatherCode = weatherCode,
    isDay = isDay,
    updatedAtMillis = updatedAtMillis,
    isCached = isCached,
    hasData = true
)

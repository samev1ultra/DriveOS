package com.samev1ultra.driveos.features.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.data.remote.GeocodingResultDto
import com.samev1ultra.driveos.data.repository.WeatherState
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.weatherConditionIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    settings: DriveOsSettings,
    weather: WeatherState,
    isLoading: Boolean,
    errorMessage: String?,
    searchResults: List<GeocodingResultDto>,
    onRefresh: () -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectCity: (GeocodingResultDto) -> Unit,
    onUseGpsLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    var cityQuery by remember { mutableStateOf("") }

    val tempVal = if (settings.tempUnit == TempUnit.CELSIUS) weather.temperatureC else (weather.temperatureC * 9.0 / 5.0 + 32.0)
    val feelsLikeVal = if (settings.tempUnit == TempUnit.CELSIUS) weather.apparentTempC else (weather.apparentTempC * 9.0 / 5.0 + 32.0)
    val windVal = if (settings.speedUnit == SpeedUnit.MPH) weather.windSpeedKmh * 0.621371 else weather.windSpeedKmh
    val windUnit = if (settings.speedUnit == SpeedUnit.MPH) "mph" else "km/h"

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 760.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 28.dp else 20.dp,
                vertical = if (isTablet) 18.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HmiSectionTitle(
                    title = "Weather & Conditions",
                    subtitle = if (settings.weatherUseGps) "Automatic GPS Location" else "Manual City: ${settings.weatherManualCity}",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onUseGpsLocation, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("GPS")
                            }
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = t.accent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("weather_refresh_btn")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh")
                            }
                        }
                    }
                )
            }

            if (isTablet) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            WeatherCurrentSummary(
                                weather = weather,
                                settings = settings,
                                tempVal = tempVal,
                                feelsLikeVal = feelsLikeVal,
                                windVal = windVal,
                                windUnit = windUnit,
                                errorMessage = errorMessage
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WeatherCitySearchBar(
                                cityQuery = cityQuery,
                                onQueryChange = { cityQuery = it },
                                onSearch = { onSearchCity(cityQuery) }
                            )
                            searchResults.forEach { city ->
                                WeatherCityResultCard(city = city, onSelect = { onSelectCity(city) })
                            }
                        }
                    }
                }
            } else {
                item {
                    WeatherCurrentSummary(
                        weather = weather,
                        settings = settings,
                        tempVal = tempVal,
                        feelsLikeVal = feelsLikeVal,
                        windVal = windVal,
                        windUnit = windUnit,
                        errorMessage = errorMessage
                    )
                }

                item { HmiHairlineHorizontal() }

                item {
                    WeatherCitySearchBar(
                        cityQuery = cityQuery,
                        onQueryChange = { cityQuery = it },
                        onSearch = { onSearchCity(cityQuery) }
                    )
                }

                items(searchResults, key = { it.id }) { city ->
                    WeatherCityResultCard(city = city, onSelect = { onSelectCity(city) })
                }
            }
        }
    }
}

@Composable
private fun WeatherCurrentSummary(
    weather: WeatherState,
    settings: DriveOsSettings,
    tempVal: Double,
    feelsLikeVal: Double,
    windVal: Double,
    windUnit: String,
    errorMessage: String?
) {
    val t = LocalDriveOsColors.current
    if (weather.hasData) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "${tempVal.roundToInt()}${settings.tempUnit.symbol}",
                    fontFamily = EurostileFamily,
                    fontSize = 52.sp,
                    color = t.textPrimary
                )
                Text(weather.conditionLabel, style = MaterialTheme.typography.headlineMedium, color = t.accent)
                Text(
                    text = "${weather.locationName} · Feels like ${feelsLikeVal.roundToInt()}${settings.tempUnit.symbol}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
            Icon(
                imageVector = weatherConditionIcon(weather.weatherCode, weather.isDay),
                contentDescription = weather.conditionLabel,
                tint = t.accent,
                modifier = Modifier.size(64.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            WeatherStat("Humidity", "${weather.humidityPercent}%")
            WeatherStat("Wind", "${windVal.roundToInt()} $windUnit")
            val updatedStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(weather.updatedAtMillis))
            WeatherStat(if (weather.isCached) "Cached At" else "Updated", updatedStr)
        }
    } else {
        Text("No weather data cached yet. Tap Refresh or select a city below.", style = MaterialTheme.typography.bodyLarge, color = t.textSecondary)
    }

    if (!errorMessage.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = t.warning)
    }
}

@Composable
private fun WeatherCitySearchBar(
    cityQuery: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    val t = LocalDriveOsColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HmiSectionTitle(title = "Manual City Selection", subtitle = "Open-Meteo geocoding (keyless)")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = cityQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Enter city name (e.g. Stuttgart, Tokyo)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("weather_city_input")
            )
            Button(
                onClick = onSearch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = t.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("weather_city_search_btn")
            ) {
                Icon(Icons.Outlined.Search, contentDescription = "Search city")
            }
        }
    }
}

@Composable
private fun WeatherCityResultCard(
    city: GeocodingResultDto,
    onSelect: () -> Unit
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(10.dp),
        color = t.surfaceRaised,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = t.accent)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(city.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                Text(
                    text = listOfNotNull(city.admin1, city.country).joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
        }
    }
}

@Composable
private fun WeatherStat(label: String, value: String) {
    val t = LocalDriveOsColors.current
    Column {
        Text(
            text = value,
            fontFamily = EurostileFamily,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = t.textPrimary
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = t.textMuted)
    }
}

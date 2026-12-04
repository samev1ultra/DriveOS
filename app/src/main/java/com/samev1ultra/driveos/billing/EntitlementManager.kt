package com.samev1ultra.driveos.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DriveOsFeature(
    val title: String,
    val description: String
) {
    CORE_LAUNCHER("Launcher & Companion Mode", "Full automotive home & app drawer"),
    CORE_GPS_SPEEDO("GPS Speedometer & Trip Computer", "Live speed, compass, and local trip logs"),
    CORE_WEATHER("Weather & Forecasts", "Open-Meteo live and cached conditions"),
    CORE_MEDIA("Media Session Controls", "Album art, track info, and playback controls"),
    CORE_THEMES("Complete Theme & Cluster Suite", "Luxury, Sport, Minimal, and Executive clusters")
}

data class EntitlementState(
    val isFullyUnlocked: Boolean = true
)

/**
 * DriveOS is completely free with no subscriptions, Pro locks, or advertisements.
 */
interface EntitlementProvider {
    val state: StateFlow<EntitlementState>
}

class PlayBillingEntitlementManager : EntitlementProvider {
    private val _state = MutableStateFlow(EntitlementState(isFullyUnlocked = true))
    override val state: StateFlow<EntitlementState> = _state.asStateFlow()

    fun isFeatureAvailable(feature: DriveOsFeature): Boolean = true
}

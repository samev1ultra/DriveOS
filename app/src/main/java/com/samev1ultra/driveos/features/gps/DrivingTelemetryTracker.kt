package com.samev1ultra.driveos.features.gps

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.samev1ultra.driveos.core.database.TripRecordEntity
import com.samev1ultra.driveos.data.repository.TripRepository
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class GpsSignalStatus(val label: String) {
    PERMISSION_REQUIRED("Permission Required"),
    LOCATION_SERVICES_OFF("Location Services Off"),
    ACQUIRING("Acquiring GPS"),
    FIX_ACTIVE("GPS Locked"),
    SIGNAL_LOST("Signal Lost")
}

enum class LocationProviderSource(val label: String) {
    NONE("None"),
    FUSED("Fused (Play Services)"),
    GPS("GNSS / GPS"),
    NETWORK("Network"),
    PASSIVE("Passive")
}

data class DrivingTelemetryState(
    val hasLocationPermission: Boolean = false,
    val hasPreciseLocation: Boolean = false,
    val isGpsEnabled: Boolean = false,
    val isGpsProviderEnabled: Boolean = false,
    val isPlayServicesAvailable: Boolean = false,
    val hasGpsHardware: Boolean = true,
    val hasGpsFix: Boolean = false,
    val signalStatus: GpsSignalStatus = GpsSignalStatus.ACQUIRING,
    val providerSource: LocationProviderSource = LocationProviderSource.NONE,
    val currentSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val accuracyMeters: Float? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val satelliteCount: Int? = null,
    val satellitesUsed: Int? = null,
    val hasCompassSensor: Boolean = false,
    val hasReliableHeading: Boolean = false,
    val isHeadingFromGps: Boolean = false,
    val isDeviceOrientationSuitableForCompass: Boolean = false,
    val headingDegrees: Float = 0f,
    val cardinalDirection: String = "—",
    val lastFixTimestampMs: Long = 0L,
    val isTripActive: Boolean = false,
    val tripStartTimeMs: Long = 0L,
    val tripDistanceMeters: Double = 0.0,
    val tripDurationSeconds: Long = 0L
)

object VehicleHeadingFilter {
    const val MIN_GPS_BEARING_SPEED_KMH = 5.0
    const val MAX_GPS_BEARING_ACCURACY_DEG = 45f
    const val MAX_GPS_HORIZONTAL_ACCURACY_M = 60f
    const val MAX_COMPASS_TILT_DEG = 48f

    fun isCompassMountSuitable(pitchDeg: Float, rollDeg: Float): Boolean {
        return abs(pitchDeg) <= MAX_COMPASS_TILT_DEG && abs(rollDeg) <= MAX_COMPASS_TILT_DEG
    }

    fun isGpsBearingReliable(
        speedKmh: Double,
        hasBearing: Boolean,
        bearingAccuracyDeg: Float?,
        horizontalAccuracyMeters: Float?
    ): Boolean {
        if (!hasBearing || speedKmh < MIN_GPS_BEARING_SPEED_KMH) return false
        if (bearingAccuracyDeg != null && bearingAccuracyDeg > MAX_GPS_BEARING_ACCURACY_DEG) return false
        if (horizontalAccuracyMeters != null && horizontalAccuracyMeters > MAX_GPS_HORIZONTAL_ACCURACY_M) return false
        return true
    }

    fun smoothAngle(currentDeg: Float, targetDeg: Float, alpha: Float): Float {
        val normTarget = ((targetDeg % 360f) + 360f) % 360f
        val normCurrent = ((currentDeg % 360f) + 360f) % 360f
        val delta = ((normTarget - normCurrent + 540f) % 360f) - 180f
        return ((normCurrent + delta * alpha.coerceIn(0f, 1f)) + 360f) % 360f
    }

    fun shouldAcceptFixOverPrevious(
        newProvider: LocationProviderSource,
        newAccuracyMeters: Float?,
        prevProvider: LocationProviderSource,
        prevAccuracyMeters: Float?,
        msSincePrevFix: Long
    ): Boolean {
        if (prevProvider == LocationProviderSource.NONE || msSincePrevFix > 6_000L) return true
        val newIsCoarse = newProvider == LocationProviderSource.NETWORK || newProvider == LocationProviderSource.PASSIVE
        val prevIsAccurateGps = (prevProvider == LocationProviderSource.GPS || prevProvider == LocationProviderSource.FUSED) &&
            (prevAccuracyMeters != null && prevAccuracyMeters <= 25f)
        if (newIsCoarse && prevIsAccurateGps) {
            val newAcc = newAccuracyMeters ?: 999f
            if (newAcc > prevAccuracyMeters!! + 20f) return false
        }
        return true
    }
}

class DrivingTelemetryTracker(
    private val context: Context,
    private val tripRepository: TripRepository,
    private val appScope: CoroutineScope
) {
    private val _state = MutableStateFlow(DrivingTelemetryState())
    val state: StateFlow<DrivingTelemetryState> = _state.asStateFlow()

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val fusedClient: FusedLocationProviderClient? = runCatching {
        LocationServices.getFusedLocationProviderClient(context)
    }.getOrNull()

    private var lastLocation: Location? = null
    private var lastFixElapsedMs: Long = 0L
    private var lastGpsBearingElapsedMs: Long = 0L
    private var isLocationListening = false
    private var isFusedListening = false
    private var isSensorListening = false
    private var isProviderReceiverRegistered = false
    private var timerJob: Job? = null
    private var signalWatchdogJob: Job? = null

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasMagnetic = false
    private var lastMagAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var smoothedAzimuth = 0f
    private var hasInitializedAzimuth = false

    private val locationProviderReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val wasEnabled = _state.value.isGpsEnabled
            refreshHardwareStatus()
            val nowEnabled = _state.value.isGpsEnabled
            if (!wasEnabled && nowEnabled && _state.value.hasLocationPermission) {
                restartLocationProviders()
            } else if (wasEnabled && !nowEnabled) {
                unregisterLocationListenersOnly()
            }
        }
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocationUpdate(location, mapProviderToSource(location.provider))
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

        override fun onProviderEnabled(provider: String) {
            refreshHardwareStatus()
            if (_state.value.hasLocationPermission && _state.value.isGpsEnabled) {
                restartLocationProviders()
            }
        }

        override fun onProviderDisabled(provider: String) {
            refreshHardwareStatus()
        }
    }

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            handleLocationUpdate(loc, LocationProviderSource.FUSED)
        }
    }

    private val gnssCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            val total = status.satelliteCount
            var used = 0
            for (i in 0 until total) {
                if (status.usedInFix(i)) used++
            }
            _state.value = _state.value.copy(
                satelliteCount = total,
                satellitesUsed = used
            )
        }
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    processOrientationAngles()
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                    computeFallbackOrientation()
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasMagnetic = true
                    computeFallbackOrientation()
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                lastMagAccuracy = accuracy
            }
        }
    }

    private fun computeFallbackOrientation() {
        if (hasGravity && hasMagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            processOrientationAngles()
        }
    }

    private fun processOrientationAngles() {
        val pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
        val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
        val suitableMount = VehicleHeadingFilter.isCompassMountSuitable(pitchDeg, rollDeg)
        val azimuth = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()

        val current = _state.value
        val nowElapsed = SystemClock.elapsedRealtime()
        val recentGpsHeading = (nowElapsed - lastGpsBearingElapsedMs) <= 6_000L
        val compassAllowed = suitableMount &&
            lastMagAccuracy != SensorManager.SENSOR_STATUS_UNRELIABLE &&
            current.currentSpeedKmh < VehicleHeadingFilter.MIN_GPS_BEARING_SPEED_KMH &&
            !recentGpsHeading

        if (compassAllowed) {
            smoothedAzimuth = if (!hasInitializedAzimuth) {
                hasInitializedAzimuth = true
                azimuth
            } else {
                VehicleHeadingFilter.smoothAngle(smoothedAzimuth, azimuth, alpha = 0.18f)
            }
            _state.value = current.copy(
                hasReliableHeading = true,
                isHeadingFromGps = false,
                isDeviceOrientationSuitableForCompass = true,
                headingDegrees = smoothedAzimuth,
                cardinalDirection = degreesToCardinal(smoothedAzimuth)
            )
        } else if (current.isDeviceOrientationSuitableForCompass != suitableMount) {
            _state.value = current.copy(isDeviceOrientationSuitableForCompass = suitableMount)
        }
    }

    private fun applyGpsHeading(bearingDeg: Float) {
        lastGpsBearingElapsedMs = SystemClock.elapsedRealtime()
        smoothedAzimuth = if (!hasInitializedAzimuth) {
            hasInitializedAzimuth = true
            ((bearingDeg % 360f) + 360f) % 360f
        } else {
            VehicleHeadingFilter.smoothAngle(smoothedAzimuth, bearingDeg, alpha = 0.35f)
        }
        _state.value = _state.value.copy(
            hasReliableHeading = true,
            isHeadingFromGps = true,
            headingDegrees = smoothedAzimuth,
            cardinalDirection = degreesToCardinal(smoothedAzimuth)
        )
    }

    fun refreshHardwareStatus() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasPerm = fineGranted || coarseGranted

        val hasGpsHw = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
        val locationServicesOn = locationManager?.let {
            runCatching { LocationManagerCompat.isLocationEnabled(it) }.getOrDefault(false)
        } ?: false
        val gpsProviderEnabled = runCatching {
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        }.getOrDefault(false)
        val playServicesOk = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        }.getOrDefault(false)

        val rotSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasCompass = rotSensor != null || (accelSensor != null && magSensor != null)

        val current = _state.value
        val nextStatus = when {
            !hasPerm -> GpsSignalStatus.PERMISSION_REQUIRED
            !locationServicesOn -> GpsSignalStatus.LOCATION_SERVICES_OFF
            current.hasGpsFix -> GpsSignalStatus.FIX_ACTIVE
            current.signalStatus == GpsSignalStatus.SIGNAL_LOST -> GpsSignalStatus.SIGNAL_LOST
            else -> GpsSignalStatus.ACQUIRING
        }

        _state.value = current.copy(
            hasLocationPermission = hasPerm,
            hasPreciseLocation = fineGranted,
            isGpsEnabled = locationServicesOn,
            isGpsProviderEnabled = gpsProviderEnabled,
            isPlayServicesAvailable = playServicesOk,
            hasGpsHardware = hasGpsHw,
            hasCompassSensor = hasCompass,
            hasGpsFix = if (!hasPerm || !locationServicesOn) false else current.hasGpsFix,
            currentSpeedKmh = if (!hasPerm || !locationServicesOn) 0.0 else current.currentSpeedKmh,
            signalStatus = nextStatus
        )
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        refreshHardwareStatus()
        registerProviderReceiver()
        startCompass()
        startSignalWatchdog()

        if (!_state.value.hasLocationPermission || !_state.value.isGpsEnabled) return
        if (isLocationListening || isFusedListening) return
        registerLocationListeners()
    }

    @SuppressLint("MissingPermission")
    private fun restartLocationProviders() {
        unregisterLocationListenersOnly()
        if (_state.value.hasLocationPermission && _state.value.isGpsEnabled) {
            registerLocationListeners()
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerLocationListeners() {
        val lm = locationManager
        val stateNow = _state.value
        if (!stateNow.hasLocationPermission || !stateNow.isGpsEnabled) return

        // 1. Register Play Services FusedLocationProviderClient when GMS is available
        val client = fusedClient
        if (stateNow.isPlayServicesAvailable && client != null && !isFusedListening) {
            runCatching {
                val priority = if (stateNow.hasPreciseLocation) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                val request = LocationRequest.Builder(priority, 1000L)
                    .setMinUpdateIntervalMillis(500L)
                    .setMinUpdateDistanceMeters(1f)
                    .build()
                client.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
                client.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null && isLocationRecent(loc, maxAgeMs = 120_000L)) {
                        handleLocationUpdate(loc, LocationProviderSource.FUSED)
                    }
                }
                isFusedListening = true
            }
        }

        // 2. Also register Android LocationManager (essential on non-GMS / TS9 / TS10 headunits)
        if (lm != null && !isLocationListening) {
            runCatching {
                if (stateNow.hasPreciseLocation && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000L,
                        1f,
                        locationListener,
                        Looper.getMainLooper()
                    )
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        3000L,
                        5f,
                        locationListener,
                        Looper.getMainLooper()
                    )
                }
                if (lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
                    lm.requestLocationUpdates(
                        LocationManager.PASSIVE_PROVIDER,
                        1000L,
                        1f,
                        locationListener,
                        Looper.getMainLooper()
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    lm.registerGnssStatusCallback(gnssCallback, null)
                }

                // Pick newest recent last-known fix across providers (never blindly trust stale fixes)
                val candidates = listOfNotNull(
                    lm.getLastKnownLocation(LocationManager.GPS_PROVIDER),
                    lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER),
                    lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                ).filter { isLocationRecent(it, maxAgeMs = 120_000L) }
                val freshest = candidates.maxByOrNull { it.elapsedRealtimeNanos }
                if (freshest != null) {
                    handleLocationUpdate(freshest, mapProviderToSource(freshest.provider))
                }
                isLocationListening = true
            }
        }
    }

    private fun isLocationRecent(location: Location, maxAgeMs: Long): Boolean {
        val ageMs = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
        return ageMs in 0..maxAgeMs
    }

    private fun mapProviderToSource(provider: String?): LocationProviderSource = when (provider) {
        LocationManager.GPS_PROVIDER -> LocationProviderSource.GPS
        LocationManager.NETWORK_PROVIDER -> LocationProviderSource.NETWORK
        LocationManager.PASSIVE_PROVIDER -> LocationProviderSource.PASSIVE
        else -> LocationProviderSource.FUSED
    }

    private fun registerProviderReceiver() {
        if (isProviderReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                addAction(LocationManager.MODE_CHANGED_ACTION)
            }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(locationProviderReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(locationProviderReceiver, filter)
            }
            isProviderReceiverRegistered = true
        }
    }

    private fun startSignalWatchdog() {
        if (signalWatchdogJob?.isActive == true) return
        signalWatchdogJob = appScope.launch(Dispatchers.Default) {
            while (true) {
                delay(2000L)
                val s = _state.value
                if (!s.hasLocationPermission || !s.isGpsEnabled) continue
                if (s.hasGpsFix && lastFixElapsedMs > 0L) {
                    val ageMs = SystemClock.elapsedRealtime() - lastFixElapsedMs
                    if (ageMs > 12_000L) {
                        _state.value = s.copy(
                            hasGpsFix = false,
                            currentSpeedKmh = 0.0,
                            signalStatus = GpsSignalStatus.SIGNAL_LOST
                        )
                    }
                }
            }
        }
    }

    private fun startCompass() {
        if (isSensorListening || sensorManager == null) return
        val rot = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rot != null) {
            sensorManager.registerListener(sensorListener, rot, SensorManager.SENSOR_DELAY_UI)
            isSensorListening = true
        } else {
            val acc = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (acc != null && mag != null) {
                sensorManager.registerListener(sensorListener, acc, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(sensorListener, mag, SensorManager.SENSOR_DELAY_UI)
                isSensorListening = true
            }
        }
    }

    private fun unregisterLocationListenersOnly() {
        val client = fusedClient
        if (isFusedListening && client != null) {
            runCatching { client.removeLocationUpdates(fusedCallback) }
            isFusedListening = false
        }
        val lm = locationManager
        if (isLocationListening && lm != null) {
            runCatching {
                lm.removeUpdates(locationListener)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    lm.unregisterGnssStatusCallback(gnssCallback)
                }
            }
            isLocationListening = false
        }
    }

    fun stopTracking() {
        unregisterLocationListenersOnly()
        signalWatchdogJob?.cancel()
        signalWatchdogJob = null
        if (isProviderReceiverRegistered) {
            runCatching { context.unregisterReceiver(locationProviderReceiver) }
            isProviderReceiverRegistered = false
        }
        val sm = sensorManager
        if (isSensorListening && sm != null) {
            runCatching { sm.unregisterListener(sensorListener) }
            isSensorListening = false
        }
    }

    private fun handleLocationUpdate(location: Location, source: LocationProviderSource) {
        val current = _state.value
        val nowElapsed = SystemClock.elapsedRealtime()
        val newAcc = if (location.hasAccuracy()) location.accuracy else null

        if (!VehicleHeadingFilter.shouldAcceptFixOverPrevious(
                newProvider = source,
                newAccuracyMeters = newAcc,
                prevProvider = current.providerSource,
                prevAccuracyMeters = current.accuracyMeters,
                msSincePrevFix = nowElapsed - lastFixElapsedMs
            )
        ) {
            return
        }

        lastFixElapsedMs = nowElapsed
        val speedKmh = if (location.hasSpeed()) (location.speed * 3.6).coerceAtLeast(0.0) else 0.0
        val cleanSpeed = if (speedKmh < 1.2) 0.0 else speedKmh

        var updatedDistance = current.tripDistanceMeters
        val prev = lastLocation
        if (current.isTripActive && prev != null) {
            val deltaMeters = prev.distanceTo(location).toDouble()
            if (deltaMeters in 1.5..250.0 && (newAcc == null || newAcc <= 40f)) {
                updatedDistance += deltaMeters
            }
        }
        lastLocation = location

        val newMax = maxOf(current.maxSpeedKmh, cleanSpeed)
        val elapsedSec = if (current.isTripActive && current.tripStartTimeMs > 0L) {
            ((System.currentTimeMillis() - current.tripStartTimeMs) / 1000L).coerceAtLeast(1L)
        } else current.tripDurationSeconds

        val avgSpeed = if (current.isTripActive && elapsedSec > 0) {
            (updatedDistance / 1000.0) / (elapsedSec / 3600.0)
        } else current.avgSpeedKmh

        val bearingAccuracy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasBearingAccuracy()) {
            location.bearingAccuracyDegrees
        } else null

        val useGpsBearing = VehicleHeadingFilter.isGpsBearingReliable(
            speedKmh = cleanSpeed,
            hasBearing = location.hasBearing(),
            bearingAccuracyDeg = bearingAccuracy,
            horizontalAccuracyMeters = newAcc
        )

        _state.value = current.copy(
            hasGpsFix = true,
            signalStatus = GpsSignalStatus.FIX_ACTIVE,
            providerSource = source,
            currentSpeedKmh = cleanSpeed,
            maxSpeedKmh = newMax,
            avgSpeedKmh = avgSpeed,
            accuracyMeters = newAcc,
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else null,
            lastFixTimestampMs = System.currentTimeMillis(),
            tripDistanceMeters = updatedDistance,
            tripDurationSeconds = elapsedSec
        )

        if (useGpsBearing) {
            applyGpsHeading(location.bearing)
        }
    }

    fun startTrip() {
        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(
            isTripActive = true,
            tripStartTimeMs = now,
            tripDistanceMeters = 0.0,
            tripDurationSeconds = 0L,
            avgSpeedKmh = 0.0,
            maxSpeedKmh = _state.value.currentSpeedKmh
        )
        timerJob?.cancel()
        timerJob = appScope.launch(Dispatchers.Default) {
            while (true) {
                delay(1000L)
                val s = _state.value
                if (!s.isTripActive) break
                val elapsed = ((System.currentTimeMillis() - s.tripStartTimeMs) / 1000L).coerceAtLeast(0L)
                val avg = if (elapsed > 0L) (s.tripDistanceMeters / 1000.0) / (elapsed / 3600.0) else 0.0
                _state.value = s.copy(tripDurationSeconds = elapsed, avgSpeedKmh = avg)
            }
        }
    }

    fun stopAndSaveTrip() {
        timerJob?.cancel()
        val s = _state.value
        if (!s.isTripActive) return
        val now = System.currentTimeMillis()
        val durationSec = ((now - s.tripStartTimeMs) / 1000L).coerceAtLeast(1L)
        val avg = if (durationSec > 0L) (s.tripDistanceMeters / 1000.0) / (durationSec / 3600.0) else 0.0

        _state.value = s.copy(isTripActive = false)

        if (s.tripDistanceMeters >= 10.0 || durationSec >= 5L) {
            appScope.launch(Dispatchers.IO) {
                tripRepository.saveTrip(
                    TripRecordEntity(
                        startTimeMs = s.tripStartTimeMs,
                        endTimeMs = now,
                        distanceMeters = s.tripDistanceMeters,
                        durationSeconds = durationSec,
                        avgSpeedKmh = avg,
                        maxSpeedKmh = s.maxSpeedKmh
                    )
                )
            }
        }
    }

    companion object {
        fun degreesToCardinal(deg: Float): String {
            val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
            return dirs[index]
        }

        fun formatSpeed(kmh: Double, mph: Boolean): Int {
            return if (mph) (kmh * 0.621371).roundToInt() else kmh.roundToInt()
        }
    }
}

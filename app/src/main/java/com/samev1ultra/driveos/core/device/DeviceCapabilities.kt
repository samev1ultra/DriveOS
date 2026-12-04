package com.samev1ultra.driveos.core.device

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.samev1ultra.driveos.features.media.DriveOsNotificationListenerService
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

enum class GoogleMapsLocationState {
    PRECISE_GRANTED,
    APPROXIMATE_ONLY,
    DENIED_OR_UNAVAILABLE,
    NOT_INSTALLED
}

data class DeviceCapabilitiesSnapshot(
    val hasGpsHardware: Boolean,
    val hasLocationPermission: Boolean,
    val hasFineLocationPermission: Boolean = false,
    val hasCoarseLocationPermission: Boolean = false,
    val isLocationServicesEnabled: Boolean = false,
    val isGpsProviderEnabled: Boolean,
    val isNetworkProviderEnabled: Boolean = false,
    val isPlayServicesAvailable: Boolean = false,
    val isGoogleMapsInstalled: Boolean = false,
    val googleMapsLocationState: GoogleMapsLocationState = GoogleMapsLocationState.NOT_INSTALLED,
    val hasCompassSensors: Boolean,
    val hasBluetoothHardware: Boolean,
    val isBluetoothEnabled: Boolean,
    val hasBluetoothConnectPermission: Boolean = false,
    val hasWifiHardware: Boolean = false,
    val isWifiEnabled: Boolean = false,
    val isWifiConnected: Boolean = false,
    val wifiSsidLabel: String? = null,
    val wifiLinkSpeedMbps: Int? = null,
    val isDefaultHomeLauncher: Boolean,
    val currentDefaultLauncherPackage: String?,
    val currentDefaultLauncherLabel: String? = null,
    val isMediaListenerEnabled: Boolean,
    val androidVersion: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val deviceBoard: String,
    val hardwareAbi: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val totalStorageGb: Double,
    val availableStorageGb: Double,
    val batteryPercent: Int?,
    val isCharging: Boolean?,
    val appVersionName: String
)

object LocationDiagnosticsHelper {
    const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    fun diagnoseGoogleMapsReason(snapshot: DeviceCapabilitiesSnapshot): String {
        if (!snapshot.isGoogleMapsInstalled) {
            return "Google Maps is not installed on this headunit."
        }
        if (!snapshot.isLocationServicesEnabled) {
            return "Android Location Services are disabled system-wide. Neither DriveOS nor Google Maps can receive location until turned on in Android Settings."
        }
        return when (snapshot.googleMapsLocationState) {
            GoogleMapsLocationState.DENIED_OR_UNAVAILABLE ->
                "Google Maps does not have its own Android location permission. Grant DriveOS permission alone does not grant Google Maps access — open Google Maps App Settings and allow Location."
            GoogleMapsLocationState.APPROXIMATE_ONLY ->
                "Google Maps only has Approximate location permission. Enable Precise location in Google Maps App Settings for turn-by-turn accuracy."
            GoogleMapsLocationState.PRECISE_GRANTED -> {
                if (!snapshot.isPlayServicesAvailable) {
                    "Google Maps has permission, but Google Play Services is missing or outdated on this headunit firmware. Google Maps location may be unreliable."
                } else if (!snapshot.isGpsProviderEnabled && !snapshot.isNetworkProviderEnabled) {
                    "Location permission is granted, but no hardware GPS or network location provider is active."
                } else {
                    "Google Maps has Precise location permission, Location Services are active, and Google Play Services is available."
                }
            }
            GoogleMapsLocationState.NOT_INSTALLED ->
                "Google Maps is not installed on this headunit."
        }
    }
}

class DeviceCapabilityDetector(private val context: Context) {

    fun inspect(): DeviceCapabilitiesSnapshot {
        val pm = context.packageManager
        val hasGpsHw = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
        val hasFinePerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarsePerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasLocationPerm = hasFinePerm || hasCoarsePerm

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val locationServicesOn = lm?.let {
            runCatching { LocationManagerCompat.isLocationEnabled(it) }.getOrDefault(false)
        } ?: false
        val gpsProviderEnabled = runCatching {
            lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        }.getOrDefault(false)
        val networkProviderEnabled = runCatching {
            lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        }.getOrDefault(false)

        val playServicesAvailable = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        }.getOrDefault(false)

        val gmapsInstalled = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE, 0)
            true
        }.getOrDefault(false)

        val gmapsLocationState = if (!gmapsInstalled) {
            GoogleMapsLocationState.NOT_INSTALLED
        } else {
            val gmapsFine = runCatching {
                pm.checkPermission(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE
                ) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
            val gmapsCoarse = runCatching {
                pm.checkPermission(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE
                ) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
            when {
                gmapsFine -> GoogleMapsLocationState.PRECISE_GRANTED
                gmapsCoarse -> GoogleMapsLocationState.APPROXIMATE_ONLY
                else -> GoogleMapsLocationState.DENIED_OR_UNAVAILABLE
            }
        }

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val hasCompass = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btAdapter = btManager?.adapter
        val hasBt = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) && btAdapter != null
        val btEnabled = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false)
        val hasBtConnectPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }

        val hasWifiHw = pm.hasSystemFeature(PackageManager.FEATURE_WIFI)
        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val isWifiEnabled = runCatching { wifiMgr?.isWifiEnabled == true }.getOrDefault(false)
        val connMgr = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = connMgr?.activeNetwork
        val netCaps = activeNetwork?.let { runCatching { connMgr.getNetworkCapabilities(it) }.getOrNull() }
        val isWifiConnected = netCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        @Suppress("DEPRECATION")
        @SuppressLint("MissingPermission")
        val wifiInfo = if (isWifiConnected) runCatching { wifiMgr?.connectionInfo }.getOrNull() else null
        val rawSsid = wifiInfo?.ssid?.trim('"')
        val cleanSsid = rawSsid?.takeIf {
            it.isNotBlank() && !it.equals("<unknown ssid>", ignoreCase = true)
        }
        val linkSpeed = wifiInfo?.linkSpeed?.takeIf { it > 0 }

        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolvedHome = runCatching {
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        val defaultHomePkg = resolvedHome?.activityInfo?.packageName
        val defaultHomeLabel = resolvedHome?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
        val isDefaultHome = defaultHomePkg == context.packageName

        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val listenerComponent = ComponentName(context, DriveOsNotificationListenerService::class.java)
        val isMediaListenerEnabled = enabledListeners.contains(listenerComponent.flattenToString()) ||
            enabledListeners.contains(listenerComponent.flattenToShortString())

        val metrics = context.resources.displayMetrics
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.totalBytes
        val availBytes = statFs.availableBytes

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else null
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = if (status != -1) {
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        } else null

        val pkgInfo = runCatching { pm.getPackageInfo(context.packageName, 0) }.getOrNull()

        return DeviceCapabilitiesSnapshot(
            hasGpsHardware = hasGpsHw,
            hasLocationPermission = hasLocationPerm,
            hasFineLocationPermission = hasFinePerm,
            hasCoarseLocationPermission = hasCoarsePerm,
            isLocationServicesEnabled = locationServicesOn,
            isGpsProviderEnabled = gpsProviderEnabled || networkProviderEnabled,
            isNetworkProviderEnabled = networkProviderEnabled,
            isPlayServicesAvailable = playServicesAvailable,
            isGoogleMapsInstalled = gmapsInstalled,
            googleMapsLocationState = gmapsLocationState,
            hasCompassSensors = hasCompass,
            hasBluetoothHardware = hasBt,
            isBluetoothEnabled = btEnabled,
            hasBluetoothConnectPermission = hasBtConnectPerm,
            hasWifiHardware = hasWifiHw,
            isWifiEnabled = isWifiEnabled,
            isWifiConnected = isWifiConnected,
            wifiSsidLabel = cleanSsid,
            wifiLinkSpeedMbps = linkSpeed,
            isDefaultHomeLauncher = isDefaultHome,
            currentDefaultLauncherPackage = defaultHomePkg,
            currentDefaultLauncherLabel = defaultHomeLabel,
            isMediaListenerEnabled = isMediaListenerEnabled,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            deviceBoard = "${Build.BOARD} / ${Build.HARDWARE}",
            hardwareAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            screenWidthPx = metrics.widthPixels,
            screenHeightPx = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            totalRamMb = memInfo.totalMem / (1024 * 1024),
            availableRamMb = memInfo.availMem / (1024 * 1024),
            totalStorageGb = totalBytes / (1024.0 * 1024.0 * 1024.0),
            availableStorageGb = availBytes / (1024.0 * 1024.0 * 1024.0),
            batteryPercent = batteryPct,
            isCharging = charging,
            appVersionName = pkgInfo?.versionName ?: "1.0"
        )
    }
}

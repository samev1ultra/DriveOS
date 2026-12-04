package com.samev1ultra.driveos

import android.app.Application
import com.samev1ultra.driveos.billing.PlayBillingEntitlementManager
import com.samev1ultra.driveos.core.database.DriveOsDatabase
import com.samev1ultra.driveos.core.device.DeviceCapabilityDetector
import com.samev1ultra.driveos.core.settings.DriveOsPreferencesRepository
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetController
import com.samev1ultra.driveos.data.remote.OpenMeteoForecastApi
import com.samev1ultra.driveos.data.remote.OpenMeteoGeocodingApi
import com.samev1ultra.driveos.data.repository.AppRepository
import com.samev1ultra.driveos.data.repository.TripRepository
import com.samev1ultra.driveos.data.repository.VehicleRepository
import com.samev1ultra.driveos.data.repository.WeatherRepository
import com.samev1ultra.driveos.features.gps.DrivingTelemetryTracker
import com.samev1ultra.driveos.features.media.MediaSessionBridge
import com.samev1ultra.driveos.features.obd.Elm327BluetoothManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class DriveOsContainer(application: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val preferences = DriveOsPreferencesRepository(application)
    val database = DriveOsDatabase.getInstance(application)
    val capabilityDetector = DeviceCapabilityDetector(application)
    val appWidgetController = DriveOsAppWidgetController(application)
    val entitlementManager = PlayBillingEntitlementManager()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    val weatherRepository = WeatherRepository(
        context = application,
        forecastApi = forecastApi,
        geocodingApi = geocodingApi,
        weatherCacheDao = database.weatherCacheDao()
    )

    val appRepository = AppRepository(application)
    val tripRepository = TripRepository(database.tripDao())
    val vehicleRepository = VehicleRepository(database.vehicleDao())
    val mediaBridge = MediaSessionBridge(application)
    val drivingTracker = DrivingTelemetryTracker(application, tripRepository, appScope)
    val obdManager = Elm327BluetoothManager(application, appScope)
}

class DriveOsApplication : Application() {
    lateinit var container: DriveOsContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DriveOsContainer(this)
    }
}

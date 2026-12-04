package com.samev1ultra.driveos.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trip_records")
data class TripRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val distanceMeters: Double,
    val durationSeconds: Long,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val startLabel: String = "Recorded Trip"
)

@Entity(tableName = "vehicle_profiles")
data class VehicleProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val makeModel: String,
    val year: Int,
    val registrationPlate: String,
    val vin: String = "",
    val odometerKm: Int = 0,
    val oilIntervalKm: Int = 10000,
    val lastOilChangeKm: Int = 0,
    val nextServiceDueKm: Int = 15000,
    val nextServiceDateLabel: String = ""
)

@Entity(tableName = "maintenance_records")
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val title: String,
    val category: String,
    val odometerKm: Int,
    val costAmount: Double,
    val dateMillis: Long,
    val notes: String = ""
)

@Entity(tableName = "fuel_refills")
data class FuelRefillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val liters: Double,
    val totalCost: Double,
    val odometerKm: Int,
    val fullTank: Boolean = true,
    val dateMillis: Long
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val id: Int = 1,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val updatedAtMillis: Long
)

@Dao
interface TripDao {
    @Query("SELECT * FROM trip_records ORDER BY startTimeMs DESC")
    fun observeTrips(): Flow<List<TripRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripRecordEntity): Long

    @Query("DELETE FROM trip_records WHERE id = :id")
    suspend fun deleteTrip(id: Long)

    @Query("DELETE FROM trip_records")
    suspend fun clearAll()
}

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle_profiles ORDER BY id ASC")
    fun observeVehicles(): Flow<List<VehicleProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleProfileEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleProfileEntity)

    @Query("DELETE FROM vehicle_profiles WHERE id = :id")
    suspend fun deleteVehicle(id: Long)

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId ORDER BY dateMillis DESC")
    fun observeMaintenance(vehicleId: Long): Flow<List<MaintenanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenance(record: MaintenanceRecordEntity): Long

    @Query("DELETE FROM maintenance_records WHERE id = :id")
    suspend fun deleteMaintenance(id: Long)

    @Query("SELECT * FROM fuel_refills WHERE vehicleId = :vehicleId ORDER BY dateMillis DESC")
    fun observeFuelRefills(vehicleId: Long): Flow<List<FuelRefillEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelRefill(refill: FuelRefillEntity): Long

    @Query("DELETE FROM fuel_refills WHERE id = :id")
    suspend fun deleteFuelRefill(id: Long)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE id = 1")
    fun observeCachedWeather(): Flow<WeatherCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeather(cache: WeatherCacheEntity)
}

@Database(
    entities = [
        TripRecordEntity::class,
        VehicleProfileEntity::class,
        MaintenanceRecordEntity::class,
        FuelRefillEntity::class,
        WeatherCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DriveOsDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun weatherCacheDao(): WeatherCacheDao

    companion object {
        @Volatile
        private var INSTANCE: DriveOsDatabase? = null

        fun getInstance(context: Context): DriveOsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DriveOsDatabase::class.java,
                    "driveos_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

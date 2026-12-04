package com.samev1ultra.driveos.data.repository

import com.samev1ultra.driveos.core.database.FuelRefillEntity
import com.samev1ultra.driveos.core.database.MaintenanceRecordEntity
import com.samev1ultra.driveos.core.database.TripDao
import com.samev1ultra.driveos.core.database.TripRecordEntity
import com.samev1ultra.driveos.core.database.VehicleDao
import com.samev1ultra.driveos.core.database.VehicleProfileEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class TripRepository(private val tripDao: TripDao) {
    val trips: Flow<List<TripRecordEntity>> = tripDao.observeTrips()

    suspend fun saveTrip(trip: TripRecordEntity): Long = tripDao.insertTrip(trip)

    suspend fun deleteTrip(id: Long) = tripDao.deleteTrip(id)

    suspend fun clearAllTrips() = tripDao.clearAll()
}

class VehicleRepository(private val vehicleDao: VehicleDao) {
    val vehicles: Flow<List<VehicleProfileEntity>> = vehicleDao.observeVehicles()

    fun observeMaintenance(vehicleId: Long): Flow<List<MaintenanceRecordEntity>> =
        vehicleDao.observeMaintenance(vehicleId)

    fun observeFuelRefills(vehicleId: Long): Flow<List<FuelRefillEntity>> =
        vehicleDao.observeFuelRefills(vehicleId)

    suspend fun addVehicle(vehicle: VehicleProfileEntity): Long = vehicleDao.insertVehicle(vehicle)

    suspend fun updateVehicle(vehicle: VehicleProfileEntity) = vehicleDao.updateVehicle(vehicle)

    suspend fun deleteVehicle(id: Long) = vehicleDao.deleteVehicle(id)

    suspend fun addMaintenance(record: MaintenanceRecordEntity): Long = vehicleDao.insertMaintenance(record)

    suspend fun deleteMaintenance(id: Long) = vehicleDao.deleteMaintenance(id)

    suspend fun addFuelRefill(refill: FuelRefillEntity): Long = vehicleDao.insertFuelRefill(refill)

    suspend fun deleteFuelRefill(id: Long) = vehicleDao.deleteFuelRefill(id)

    fun exportVehicleBackupJson(
        vehicle: VehicleProfileEntity,
        maintenance: List<MaintenanceRecordEntity>,
        refills: List<FuelRefillEntity>
    ): String {
        val root = JSONObject().apply {
            put("app", "DriveOS")
            put("exportedAtMillis", System.currentTimeMillis())
            put("vehicle", JSONObject().apply {
                put("name", vehicle.name)
                put("makeModel", vehicle.makeModel)
                put("year", vehicle.year)
                put("registrationPlate", vehicle.registrationPlate)
                put("vin", vehicle.vin)
                put("odometerKm", vehicle.odometerKm)
                put("oilIntervalKm", vehicle.oilIntervalKm)
                put("lastOilChangeKm", vehicle.lastOilChangeKm)
                put("nextServiceDueKm", vehicle.nextServiceDueKm)
            })
            put("maintenance", JSONArray().apply {
                maintenance.forEach { item ->
                    put(JSONObject().apply {
                        put("title", item.title)
                        put("category", item.category)
                        put("odometerKm", item.odometerKm)
                        put("costAmount", item.costAmount)
                        put("dateMillis", item.dateMillis)
                        put("notes", item.notes)
                    })
                }
            })
            put("fuelRefills", JSONArray().apply {
                refills.forEach { refill ->
                    put(JSONObject().apply {
                        put("liters", refill.liters)
                        put("totalCost", refill.totalCost)
                        put("odometerKm", refill.odometerKm)
                        put("fullTank", refill.fullTank)
                        put("dateMillis", refill.dateMillis)
                    })
                }
            })
        }
        return root.toString(2)
    }
}

package com.samev1ultra.driveos.features.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samev1ultra.driveos.DriveOsContainer
import com.samev1ultra.driveos.core.database.FuelRefillEntity
import com.samev1ultra.driveos.core.database.MaintenanceRecordEntity
import com.samev1ultra.driveos.core.database.VehicleProfileEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleViewModel(private val container: DriveOsContainer) : ViewModel() {

    val vehicles: StateFlow<List<VehicleProfileEntity>> = container.vehicleRepository.vehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeVehicleId: StateFlow<Long> = container.preferences.settingsFlow
        .map { it.activeVehicleId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1L)

    val activeVehicle: StateFlow<VehicleProfileEntity?> = combine(vehicles, activeVehicleId) { list, activeId ->
        list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val maintenanceRecords: StateFlow<List<MaintenanceRecordEntity>> = activeVehicle
        .flatMapLatest { vehicle ->
            if (vehicle == null) flowOf(emptyList())
            else container.vehicleRepository.observeMaintenance(vehicle.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fuelRefills: StateFlow<List<FuelRefillEntity>> = activeVehicle
        .flatMapLatest { vehicle ->
            if (vehicle == null) flowOf(emptyList())
            else container.vehicleRepository.observeFuelRefills(vehicle.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    fun selectVehicle(id: Long) {
        viewModelScope.launch { container.preferences.setActiveVehicleId(id) }
    }

    fun addOrUpdateVehicle(
        existingId: Long? = null,
        name: String,
        makeModel: String,
        year: Int,
        plate: String,
        vin: String,
        odometerKm: Int,
        oilIntervalKm: Int,
        lastOilChangeKm: Int,
        nextServiceDueKm: Int,
        nextServiceDateLabel: String
    ) {
        viewModelScope.launch {
            val entity = VehicleProfileEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                makeModel = makeModel.trim(),
                year = year,
                registrationPlate = plate.trim().uppercase(),
                vin = vin.trim().uppercase(),
                odometerKm = odometerKm,
                oilIntervalKm = oilIntervalKm.coerceAtLeast(1000),
                lastOilChangeKm = lastOilChangeKm,
                nextServiceDueKm = nextServiceDueKm,
                nextServiceDateLabel = nextServiceDateLabel.trim()
            )
            if (existingId != null && existingId > 0L) {
                container.vehicleRepository.updateVehicle(entity)
            } else {
                val insertedId = container.vehicleRepository.addVehicle(entity)
                container.preferences.setActiveVehicleId(insertedId)
            }
        }
    }

    fun deleteVehicle(id: Long) {
        viewModelScope.launch { container.vehicleRepository.deleteVehicle(id) }
    }

    fun addMaintenanceRecord(
        title: String,
        category: String,
        odometerKm: Int,
        costAmount: Double,
        notes: String
    ) {
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch {
            container.vehicleRepository.addMaintenance(
                MaintenanceRecordEntity(
                    vehicleId = vehicle.id,
                    title = title.trim(),
                    category = category,
                    odometerKm = odometerKm,
                    costAmount = costAmount,
                    dateMillis = System.currentTimeMillis(),
                    notes = notes.trim()
                )
            )
            if (odometerKm > vehicle.odometerKm) {
                container.vehicleRepository.updateVehicle(vehicle.copy(odometerKm = odometerKm))
            }
        }
    }

    fun deleteMaintenanceRecord(id: Long) {
        viewModelScope.launch { container.vehicleRepository.deleteMaintenance(id) }
    }

    fun addFuelRefill(liters: Double, totalCost: Double, odometerKm: Int, fullTank: Boolean) {
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch {
            container.vehicleRepository.addFuelRefill(
                FuelRefillEntity(
                    vehicleId = vehicle.id,
                    liters = liters,
                    totalCost = totalCost,
                    odometerKm = odometerKm,
                    fullTank = fullTank,
                    dateMillis = System.currentTimeMillis()
                )
            )
            if (odometerKm > vehicle.odometerKm) {
                container.vehicleRepository.updateVehicle(vehicle.copy(odometerKm = odometerKm))
            }
        }
    }

    fun deleteFuelRefill(id: Long) {
        viewModelScope.launch { container.vehicleRepository.deleteFuelRefill(id) }
    }

    fun generateBackupExport() {
        val vehicle = activeVehicle.value ?: return
        _exportedJson.value = container.vehicleRepository.exportVehicleBackupJson(
            vehicle = vehicle,
            maintenance = maintenanceRecords.value,
            refills = fuelRefills.value
        )
    }

    fun dismissBackupExport() {
        _exportedJson.value = null
    }

    class Factory(private val container: DriveOsContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VehicleViewModel(container) as T
        }
    }
}

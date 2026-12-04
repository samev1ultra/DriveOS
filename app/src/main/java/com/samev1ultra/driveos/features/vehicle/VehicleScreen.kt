package com.samev1ultra.driveos.features.vehicle

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.database.FuelRefillEntity
import com.samev1ultra.driveos.core.database.MaintenanceRecordEntity
import com.samev1ultra.driveos.core.database.VehicleProfileEntity
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.HmiSurface
import com.samev1ultra.driveos.ui.components.HorizontalTelemetryBar
import com.samev1ultra.driveos.ui.components.LuxuryVehicleSilhouette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VehicleScreen(
    vehicles: List<VehicleProfileEntity>,
    activeVehicle: VehicleProfileEntity?,
    maintenance: List<MaintenanceRecordEntity>,
    fuelRefills: List<FuelRefillEntity>,
    exportedJson: String?,
    onSelectVehicle: (Long) -> Unit,
    onAddOrUpdateVehicle: (Long?, String, String, Int, String, String, Int, Int, Int, Int, String) -> Unit,
    onDeleteVehicle: (Long) -> Unit,
    onAddMaintenance: (String, String, Int, Double, String) -> Unit,
    onDeleteMaintenance: (Long) -> Unit,
    onAddFuelRefill: (Double, Double, Int, Boolean) -> Unit,
    onDeleteFuelRefill: (Long) -> Unit,
    onRequestExport: () -> Unit,
    onDismissExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showAddMaintenanceDialog by remember { mutableStateOf(false) }
    var showAddFuelDialog by remember { mutableStateOf(false) }

    val totalMaintCost = maintenance.sumOf { it.costAmount }
    val totalFuelCost = fuelRefills.sumOf { it.totalCost }
    val totalExpenses = totalMaintCost + totalFuelCost

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 780.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1120.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 28.dp else 20.dp,
                vertical = if (isTablet) 18.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Garage & Service Log", style = MaterialTheme.typography.headlineMedium, color = t.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeVehicle != null) {
                        OutlinedButton(onClick = onRequestExport) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export")
                        }
                    }
                    Button(
                        onClick = { showAddVehicleDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = t.accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("vehicle_add_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Vehicle")
                    }
                }
            }
        }

        if (vehicles.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vehicles, key = { it.id }) { v ->
                        FilterChip(
                            selected = v.id == activeVehicle?.id,
                            onClick = { onSelectVehicle(v.id) },
                            label = { Text("${v.name} (${v.registrationPlate.ifBlank { v.year.toString() }})") }
                        )
                    }
                }
            }
        }

        if (activeVehicle == null) {
            item {
                HmiSurface {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = t.accent, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No Vehicle Profile Configured", style = MaterialTheme.typography.titleLarge, color = t.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add a vehicle profile to record registration details, fuel refills, oil/service intervals, and maintenance expenses locally.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = t.textSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showAddVehicleDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = t.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Create Vehicle Profile")
                        }
                    }
                }
            }
        } else if (isTablet) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ActiveVehicleSummarySection(
                            activeVehicle = activeVehicle,
                            totalFuelCost = totalFuelCost,
                            totalMaintCost = totalMaintCost,
                            totalExpenses = totalExpenses,
                            onDeleteVehicle = onDeleteVehicle,
                            onLogFuel = { showAddFuelDialog = true },
                            onLogService = { showAddMaintenanceDialog = true }
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Maintenance History", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                        if (maintenance.isEmpty()) {
                            Text("No maintenance records logged yet.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                        } else {
                            maintenance.forEach { rec ->
                                MaintenanceRecordRow(
                                    rec = rec,
                                    onDelete = { onDeleteMaintenance(rec.id) }
                                )
                            }
                        }

                        HmiHairlineHorizontal()

                        Text("Fuel Refill Log", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                        if (fuelRefills.isEmpty()) {
                            Text("No fuel refills recorded yet.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                        } else {
                            fuelRefills.forEach { refill ->
                                FuelRefillRow(
                                    refill = refill,
                                    onDelete = { onDeleteFuelRefill(refill.id) }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                ActiveVehicleSummarySection(
                    activeVehicle = activeVehicle,
                    totalFuelCost = totalFuelCost,
                    totalMaintCost = totalMaintCost,
                    totalExpenses = totalExpenses,
                    onDeleteVehicle = onDeleteVehicle,
                    onLogFuel = { showAddFuelDialog = true },
                    onLogService = { showAddMaintenanceDialog = true }
                )
            }

            item { HmiHairlineHorizontal() }

            item {
                Text("Maintenance History", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            }
            if (maintenance.isEmpty()) {
                item {
                    Text("No maintenance records logged yet.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                }
            } else {
                items(maintenance, key = { it.id }) { rec ->
                    MaintenanceRecordRow(
                        rec = rec,
                        onDelete = { onDeleteMaintenance(rec.id) }
                    )
                }
            }

            item {
                Text("Fuel Refill Log", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            }
            if (fuelRefills.isEmpty()) {
                item {
                    Text("No fuel refills recorded yet.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                }
            } else {
                items(fuelRefills, key = { it.id }) { refill ->
                    FuelRefillRow(
                        refill = refill,
                        onDelete = { onDeleteFuelRefill(refill.id) }
                    )
                }
            }
        }
        }
    }

    if (showAddVehicleDialog) {
        AddVehicleDialog(
            onDismiss = { showAddVehicleDialog = false },
            onSave = { name, makeModel, year, plate, vin, odo, oilInt, lastOil, nextSvc, nextDate ->
                onAddOrUpdateVehicle(null, name, makeModel, year, plate, vin, odo, oilInt, lastOil, nextSvc, nextDate)
                showAddVehicleDialog = false
            }
        )
    }

    if (showAddMaintenanceDialog && activeVehicle != null) {
        AddMaintenanceDialog(
            defaultOdometer = activeVehicle.odometerKm,
            onDismiss = { showAddMaintenanceDialog = false },
            onSave = { title, cat, odo, cost, notes ->
                onAddMaintenance(title, cat, odo, cost, notes)
                showAddMaintenanceDialog = false
            }
        )
    }

    if (showAddFuelDialog && activeVehicle != null) {
        AddFuelDialog(
            defaultOdometer = activeVehicle.odometerKm,
            onDismiss = { showAddFuelDialog = false },
            onSave = { liters, cost, odo ->
                onAddFuelRefill(liters, cost, odo, true)
                showAddFuelDialog = false
            }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onDismissExport,
            containerColor = t.surfaceElevated,
            titleContentColor = t.textPrimary,
            textContentColor = t.textSecondary,
            title = { Text("Vehicle Backup JSON") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(exportedJson, style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "DriveOS Vehicle Backup")
                        putExtra(Intent.EXTRA_TEXT, exportedJson)
                    }
                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Export Vehicle Backup")) }
                    onDismissExport()
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissExport) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ActiveVehicleSummarySection(
    activeVehicle: VehicleProfileEntity,
    totalFuelCost: Double,
    totalMaintCost: Double,
    totalExpenses: Double,
    onDeleteVehicle: (Long) -> Unit,
    onLogFuel: () -> Unit,
    onLogService: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val oilDriven = (activeVehicle.odometerKm - activeVehicle.lastOilChangeKm).coerceAtLeast(0)
    val oilRemaining = activeVehicle.oilIntervalKm - oilDriven
    val serviceRemaining = activeVehicle.nextServiceDueKm - activeVehicle.odometerKm

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HmiSectionTitle(
            title = activeVehicle.name,
            subtitle = "${activeVehicle.year} ${activeVehicle.makeModel} · Plate: ${activeVehicle.registrationPlate.ifBlank { "N/A" }}",
            trailing = {
                IconButton(onClick = { onDeleteVehicle(activeVehicle.id) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete vehicle", tint = t.textMuted)
                }
            }
        )

        LuxuryVehicleSilhouette(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            VehicleStat("Odometer", "${activeVehicle.odometerKm} km")
            VehicleStat("Fuel Spend", String.format(Locale.US, "%.2f", totalFuelCost))
            VehicleStat("Maintenance", String.format(Locale.US, "%.2f", totalMaintCost))
            VehicleStat("Total Expenses", String.format(Locale.US, "%.2f", totalExpenses), highlight = true)
        }

        HorizontalTelemetryBar(
            label = if (oilRemaining >= 0) "OIL CHANGE INTERVAL ($oilRemaining km remaining)" else "OIL CHANGE OVERDUE (${-oilRemaining} km)",
            valueText = "$oilDriven / ${activeVehicle.oilIntervalKm} km",
            fraction = oilDriven.toFloat() / activeVehicle.oilIntervalKm.coerceAtLeast(1).toFloat(),
            barColor = if (oilRemaining <= 500) t.warning else t.accent
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (serviceRemaining <= 500 || oilRemaining <= 500) {
                Icon(Icons.Outlined.Warning, contentDescription = null, tint = t.warning, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = if (serviceRemaining >= 0) {
                    "Next service due in $serviceRemaining km (${activeVehicle.nextServiceDueKm} km)"
                } else {
                    "Service overdue by ${-serviceRemaining} km"
                } + if (activeVehicle.nextServiceDateLabel.isNotBlank()) " · ${activeVehicle.nextServiceDateLabel}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = if (serviceRemaining <= 500) t.warning else t.textSecondary
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onLogFuel,
                colors = ButtonDefaults.buttonColors(
                    containerColor = t.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("vehicle_log_fuel_btn")
            ) {
                Icon(Icons.Outlined.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Fuel")
            }
            OutlinedButton(
                onClick = onLogService,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("vehicle_log_maint_btn")
            ) {
                Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Service")
            }
        }
    }
}

@Composable
private fun MaintenanceRecordRow(
    rec: MaintenanceRecordEntity,
    onDelete: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val date = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(rec.dateMillis))
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${rec.title} · ${rec.category}", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                Text(
                    "$date · ${rec.odometerKm} km · Cost: ${String.format(Locale.US, "%.2f", rec.costAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
                if (rec.notes.isNotBlank()) {
                    Text(rec.notes, style = MaterialTheme.typography.bodyMedium, color = t.textMuted)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete record", tint = t.textMuted)
            }
        }
        HmiHairlineHorizontal()
    }
}

@Composable
private fun FuelRefillRow(
    refill: FuelRefillEntity,
    onDelete: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val date = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(refill.dateMillis))
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    String.format(Locale.US, "%.1f L · Cost %.2f", refill.liters, refill.totalCost),
                    style = MaterialTheme.typography.titleMedium,
                    color = t.textPrimary
                )
                Text(
                    "$date · Odometer ${refill.odometerKm} km",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete refill", tint = t.textMuted)
            }
        }
        HmiHairlineHorizontal()
    }
}

@Composable
private fun VehicleStat(label: String, value: String, highlight: Boolean = false) {
    val t = LocalDriveOsColors.current
    Column {
        Text(
            text = value,
            fontFamily = EurostileFamily,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = if (highlight) t.accent else t.textPrimary
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = t.textMuted)
    }
}

@Composable
private fun AddVehicleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, Int, Int, Int, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("Daily Sedan") }
    var makeModel by remember { mutableStateOf("Executive Sedan") }
    var year by remember { mutableStateOf("2022") }
    var plate by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf("42500") }
    var oilInt by remember { mutableStateOf("10000") }
    var lastOil by remember { mutableStateOf("38000") }
    var nextSvc by remember { mutableStateOf("50000") }
    var nextDate by remember { mutableStateOf("Oct 2026") }

    val t = LocalDriveOsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.surfaceElevated,
        titleContentColor = t.textPrimary,
        textContentColor = t.textSecondary,
        title = { Text("Add Vehicle Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Vehicle Nickname") }, singleLine = true)
                OutlinedTextField(value = makeModel, onValueChange = { makeModel = it }, label = { Text("Make & Model") }, singleLine = true)
                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Model Year") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = plate, onValueChange = { plate = it }, label = { Text("Registration Plate") }, singleLine = true)
                OutlinedTextField(value = vin, onValueChange = { vin = it }, label = { Text("VIN (Optional)") }, singleLine = true)
                OutlinedTextField(value = odo, onValueChange = { odo = it }, label = { Text("Odometer (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = oilInt, onValueChange = { oilInt = it }, label = { Text("Oil Interval (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = lastOil, onValueChange = { lastOil = it }, label = { Text("Last Oil Change (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = nextSvc, onValueChange = { nextSvc = it }, label = { Text("Next Service Due (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = nextDate, onValueChange = { nextDate = it }, label = { Text("Next Service Date") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name, makeModel,
                            year.toIntOrNull() ?: 2022,
                            plate, vin,
                            odo.toIntOrNull() ?: 0,
                            oilInt.toIntOrNull() ?: 10000,
                            lastOil.toIntOrNull() ?: 0,
                            nextSvc.toIntOrNull() ?: 15000,
                            nextDate
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddMaintenanceDialog(
    defaultOdometer: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Double, String) -> Unit
) {
    var title by remember { mutableStateOf("Oil & Filter Service") }
    var category by remember { mutableStateOf("Engine") }
    var odo by remember { mutableStateOf(defaultOdometer.toString()) }
    var cost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val t = LocalDriveOsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.surfaceElevated,
        titleContentColor = t.textPrimary,
        textContentColor = t.textSecondary,
        title = { Text("Log Maintenance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Service Title") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = odo, onValueChange = { odo = it }, label = { Text("Odometer (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(title, category, odo.toIntOrNull() ?: defaultOdometer, cost.toDoubleOrNull() ?: 0.0, notes)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddFuelDialog(
    defaultOdometer: Int,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Int) -> Unit
) {
    var liters by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf(defaultOdometer.toString()) }

    val t = LocalDriveOsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.surfaceElevated,
        titleContentColor = t.textPrimary,
        textContentColor = t.textSecondary,
        title = { Text("Log Fuel Refill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = liters, onValueChange = { liters = it }, label = { Text("Fuel Volume (Liters)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Total Cost") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = odo, onValueChange = { odo = it }, label = { Text("Odometer (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(liters.toDoubleOrNull() ?: 0.0, cost.toDoubleOrNull() ?: 0.0, odo.toIntOrNull() ?: defaultOdometer)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

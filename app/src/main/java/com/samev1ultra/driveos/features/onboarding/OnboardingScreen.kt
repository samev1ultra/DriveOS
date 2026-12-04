package com.samev1ultra.driveos.features.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.theme.AmbientColor
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSurface
import com.samev1ultra.driveos.ui.components.LuxuryVehicleSilhouette

@Composable
fun OnboardingScreen(
    settings: DriveOsSettings,
    hasLocationPermission: Boolean,
    onSelectAmbient: (AmbientColor) -> Unit,
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onLocationPermissionResult: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onLocationPermissionResult()
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 720.dp
        val wide = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (isTablet) 32.dp else 24.dp,
                    vertical = if (isTablet) 24.dp else 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DriveOS", style = MaterialTheme.typography.labelLarge, color = t.accent)
                        Spacer(Modifier.height(4.dp))
                        Text("Automotive Cockpit & Launcher", style = MaterialTheme.typography.headlineLarge, color = t.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Designed for aftermarket Android headunits. Works completely offline with no account or subscription required.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = t.textSecondary
                        )
                    }
                    LuxuryVehicleSilhouette(modifier = Modifier.weight(0.9f).height(100.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("DriveOS", style = MaterialTheme.typography.labelLarge, color = t.accent)
                    Text("Automotive Cockpit & Launcher", style = MaterialTheme.typography.headlineLarge, color = t.textPrimary)
                    LuxuryVehicleSilhouette(modifier = Modifier.fillMaxWidth().height(84.dp))
                    Text(
                        text = "Designed for Android headunits and in-car displays. Completely offline-first with no accounts or subscriptions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary
                    )
                }
            }

        HmiHairlineHorizontal()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HmiSurface(modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Apps, contentDescription = null, tint = t.accent)
                Spacer(Modifier.height(6.dp))
                Text("Companion Mode", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                Text(
                    text = "Launch anytime from your stock headunit launcher without replacing your home screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
            HmiSurface(modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Home, contentDescription = null, tint = t.accent)
                Spacer(Modifier.height(6.dp))
                Text("Launcher Mode", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                Text(
                    text = "Optionally set DriveOS as your Android HOME app for native boot-to-cockpit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Accent Color", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AmbientColor.entries.forEach { color ->
                    val selected = settings.effectiveAccent == color
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color.accentFor(t.effectiveDisplayMode))
                            .then(
                                if (selected) Modifier.border(2.5.dp, t.textPrimary, CircleShape)
                                else Modifier
                            )
                            .clickable { onSelectAmbient(color) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = color.displayName,
                                tint = color.onAccentFor(t.effectiveDisplayMode),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Speed Unit:", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                SpeedUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = settings.speedUnit == unit,
                        onClick = { onSelectSpeedUnit(unit) },
                        label = { Text(unit.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    enabled = !hasLocationPermission,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasLocationPermission) "GPS Enabled" else "Enable GPS (Optional)")
                }
                OutlinedButton(
                    onClick = onOpenDefaultLauncherSettings,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Default Home Settings")
                }
            }
        }

        Button(
            onClick = onFinishOnboarding,
            colors = ButtonDefaults.buttonColors(
                containerColor = t.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_enter_cockpit_btn")
        ) {
            Text("Enter Cockpit", style = MaterialTheme.typography.titleMedium)
        }
        }
    }
}

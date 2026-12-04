package com.samev1ultra.driveos.features.controlcenter

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.HmiSurface

@Composable
fun QuickControlCenterDialog(
    onDismiss: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenSystemAction: (String) -> Unit,
    onOpenDriveOsSettings: () -> Unit,
    onOpenPersonalization: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    val canWriteSystem = Settings.System.canWrite(context)
    var brightness by remember {
        val currentWindowAttr = (context as? Activity)?.window?.attributes?.screenBrightness ?: 0.7f
        mutableFloatStateOf(if (currentWindowAttr in 0.05f..1f) currentWindowAttr else 0.7f)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 560.dp),
        containerColor = t.surfaceElevated,
        titleContentColor = t.textPrimary,
        textContentColor = t.textSecondary,
        title = { Text("System Controls") },
        text = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val fourColumnTiles = maxWidth >= 420.dp
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HmiSurface(elevated = false) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Brightness6, contentDescription = null, tint = t.accent, modifier = Modifier.size(18.dp))
                                Text("  Cockpit Brightness", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                            }
                            Text("${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = t.accent)
                        }
                        Slider(
                            value = brightness,
                            onValueChange = { value ->
                                brightness = value
                                val activity = context as? Activity
                                if (activity != null) {
                                    val lp = activity.window.attributes
                                    lp.screenBrightness = value.coerceIn(0.05f, 1f)
                                    activity.window.attributes = lp
                                }
                                if (canWriteSystem) {
                                    runCatching {
                                        Settings.System.putInt(
                                            context.contentResolver,
                                            Settings.System.SCREEN_BRIGHTNESS,
                                            (value * 255).toInt().coerceIn(10, 255)
                                        )
                                    }
                                }
                            },
                            colors = SliderDefaults.colors(thumbColor = t.accent, activeTrackColor = t.accent)
                        )
                        if (!canWriteSystem) {
                            Text(
                                text = "Controls DriveOS screen brightness. Global brightness uses Android Display Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                color = t.textSecondary
                            )
                        }
                    }

                    if (fourColumnTiles) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlTile("Wi-Fi", Icons.Outlined.Wifi, Modifier.weight(1f), onOpenWifi)
                            ControlTile("Bluetooth", Icons.Outlined.Bluetooth, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_BLUETOOTH_SETTINGS)
                            }
                            ControlTile("Display", Icons.Outlined.DisplaySettings, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_DISPLAY_SETTINGS)
                            }
                            ControlTile("Sound", Icons.Outlined.VolumeUp, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_SOUND_SETTINGS)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlTile("Location", Icons.Outlined.LocationOn, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                            }
                            ControlTile("Launcher", Icons.Outlined.Home, Modifier.weight(1f)) {
                                onOpenDefaultLauncher()
                            }
                            ControlTile("Appearance", Icons.Outlined.Palette, Modifier.weight(1f)) {
                                onDismiss()
                                onOpenPersonalization()
                            }
                            ControlTile("Settings", Icons.Outlined.Settings, Modifier.weight(1f)) {
                                onDismiss()
                                onOpenDriveOsSettings()
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlTile("Wi-Fi", Icons.Outlined.Wifi, Modifier.weight(1f), onOpenWifi)
                            ControlTile("Bluetooth", Icons.Outlined.Bluetooth, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_BLUETOOTH_SETTINGS)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlTile("Display", Icons.Outlined.DisplaySettings, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_DISPLAY_SETTINGS)
                            }
                            ControlTile("Sound", Icons.Outlined.VolumeUp, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_SOUND_SETTINGS)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlTile("Location", Icons.Outlined.LocationOn, Modifier.weight(1f)) {
                                onOpenSystemAction(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                            }
                            ControlTile("Launcher", Icons.Outlined.Home, Modifier.weight(1f)) {
                                onOpenDefaultLauncher()
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlTile("Appearance", Icons.Outlined.Palette, Modifier.weight(1f)) {
                                onDismiss()
                                onOpenPersonalization()
                            }
                            ControlTile("Settings", Icons.Outlined.Settings, Modifier.weight(1f)) {
                                onDismiss()
                                onOpenDriveOsSettings()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ControlTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = t.surfaceRaised,
        modifier = modifier.height(62.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = t.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = t.textPrimary, maxLines = 1)
        }
    }
}

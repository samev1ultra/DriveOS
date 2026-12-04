package com.samev1ultra.driveos.features.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.HmiSurface

@Composable
fun MediaScreen(
    media: ActiveMediaState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onRefresh: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onLaunchSourceApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val largeTablet = maxWidth >= 860.dp
        val wide = maxWidth >= 620.dp
        val artSize = when {
            largeTablet -> 310.dp
            wide -> 250.dp
            else -> 230.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1000.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (largeTablet) 32.dp else 24.dp, vertical = if (largeTablet) 24.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (!media.hasPermission) {
                HmiSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Media Session Access Optional", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                            Text(
                                text = "Grant Notification Access to display live track metadata, album artwork, and Bluetooth phone audio info.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = t.textSecondary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Button(
                            onClick = onOpenMediaAccessSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = t.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("media_enable_access_btn")
                        ) {
                            Text("Enable Access")
                        }
                    }
                }
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (largeTablet) 40.dp else 32.dp)
                ) {
                    AlbumStageArtwork(
                        media = media,
                        modifier = Modifier.size(artSize)
                    )
                    MediaStageControls(
                        media = media,
                        largeTablet = largeTablet,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onSeek = onSeek,
                        onRefresh = onRefresh,
                        onLaunchSourceApp = onLaunchSourceApp,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    AlbumStageArtwork(
                        media = media,
                        modifier = Modifier.size(artSize)
                    )
                    MediaStageControls(
                        media = media,
                        largeTablet = false,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onSeek = onSeek,
                        onRefresh = onRefresh,
                        onLaunchSourceApp = onLaunchSourceApp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumStageArtwork(media: ActiveMediaState, modifier: Modifier = Modifier) {
    val t = LocalDriveOsColors.current
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(t.surfaceRaised),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = media.albumArt, label = "album_art_fade") { art ->
            if (art != null) {
                Image(
                    bitmap = art,
                    contentDescription = "Album artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = "No album artwork",
                        tint = t.textMuted,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaStageControls(
    media: ActiveMediaState,
    largeTablet: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onRefresh: () -> Unit,
    onLaunchSourceApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val durationMs = media.durationMs.coerceAtLeast(0L)
    val trackKey = Triple(media.sourceAppPackage, media.title, durationMs)
    var isDragging by remember(trackKey) { mutableStateOf(false) }
    var dragFraction by remember(trackKey) { mutableFloatStateOf(0f) }

    val liveFraction = if (media.hasActiveSession && durationMs > 0L) {
        (media.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedFraction = if (isDragging) dragFraction else liveFraction
    val displayedPositionMs = if (isDragging && durationMs > 0L) {
        (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
    } else {
        media.positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
    }

    val canOpenApp = (media.hasActiveSession && media.sourceAppPackage.isNotBlank()) ||
        (media.isBluetoothConnected && media.vendorBluetoothAppPackage.isNotBlank())

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (media.isBluetoothAudioSource || media.isBluetoothConnected) {
                    Icon(
                        imageVector = Icons.Outlined.Bluetooth,
                        contentDescription = "Bluetooth audio",
                        tint = t.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = when {
                        media.hasActiveSession && media.sourceAppName.isNotBlank() -> media.sourceAppName
                        media.isBluetoothConnected && media.bluetoothDeviceName.isNotBlank() ->
                            "Bluetooth · ${media.bluetoothDeviceName}"
                        media.isBluetoothConnected -> "Bluetooth Audio"
                        else -> "Media Player"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = t.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canOpenApp) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLaunchSourceApp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = t.textSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open App", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh session", tint = t.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = when {
                media.hasActiveSession && media.title.isNotBlank() -> media.title
                media.hasActiveSession && media.isBluetoothAudioSource -> "Bluetooth Audio"
                media.isBluetoothConnected && media.bluetoothDeviceName.isNotBlank() -> media.bluetoothDeviceName
                media.isBluetoothConnected -> "Bluetooth Audio Connected"
                else -> "No Active Media Session"
            },
            style = MaterialTheme.typography.headlineLarge,
            color = t.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when {
                media.hasActiveSession -> {
                    listOf(media.artist, media.album).filter { it.isNotBlank() }.joinToString(" · ")
                        .ifBlank { media.sourceAppName }
                }
                media.isBluetoothConnected -> {
                    "Connected via Bluetooth. Start audio on your phone or press Play to send an AVRCP/media command."
                }
                else -> {
                    "Play audio in any compatible media app or press Play to dispatch a hardware media command."
                }
            },
            style = MaterialTheme.typography.titleMedium,
            color = t.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(20.dp))

        if (media.hasActiveSession && durationMs > 0L) {
            Slider(
                value = displayedFraction,
                onValueChange = { value ->
                    if (media.canSeek) {
                        isDragging = true
                        dragFraction = value.coerceIn(0f, 1f)
                    }
                },
                onValueChangeFinished = {
                    if (media.canSeek) {
                        val targetMs = (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
                        isDragging = false
                        onSeek(targetMs)
                    } else {
                        isDragging = false
                    }
                },
                enabled = media.canSeek,
                colors = SliderDefaults.colors(
                    thumbColor = t.accent,
                    activeTrackColor = t.accent,
                    inactiveTrackColor = t.divider,
                    disabledThumbColor = t.textMuted,
                    disabledActiveTrackColor = t.accent,
                    disabledInactiveTrackColor = t.divider
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("media_seek_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDuration(displayedPositionMs), fontFamily = EurostileFamily, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = t.textSecondary)
                Text(formatDuration(durationMs), fontFamily = EurostileFamily, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = t.textSecondary)
            }
            Spacer(Modifier.height(20.dp))
        }

        val secondaryBtnSize = if (largeTablet) 70.dp else 62.dp
        val playBtnSize = if (largeTablet) 86.dp else 76.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (largeTablet) 28.dp else 24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onPrevious,
                shape = CircleShape,
                color = t.surfaceRaised,
                modifier = Modifier.size(secondaryBtnSize).testTag("media_prev_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = t.textPrimary, modifier = Modifier.size(30.dp))
                }
            }
            Surface(
                onClick = onPlayPause,
                shape = CircleShape,
                color = t.accent,
                modifier = Modifier.size(playBtnSize).testTag("media_play_pause_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (media.isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Surface(
                onClick = onNext,
                shape = CircleShape,
                color = t.surfaceRaised,
                modifier = Modifier.size(secondaryBtnSize).testTag("media_next_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = t.textPrimary, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

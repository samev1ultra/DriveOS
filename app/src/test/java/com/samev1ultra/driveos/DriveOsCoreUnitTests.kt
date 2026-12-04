package com.samev1ultra.driveos

import android.media.session.PlaybackState
import com.samev1ultra.driveos.core.device.DeviceCapabilitiesSnapshot
import com.samev1ultra.driveos.core.device.GoogleMapsLocationState
import com.samev1ultra.driveos.core.device.LocationDiagnosticsHelper
import com.samev1ultra.driveos.core.settings.BuiltInShortcut
import com.samev1ultra.driveos.core.settings.CockpitConfig
import com.samev1ultra.driveos.core.settings.CockpitConfigLogic
import com.samev1ultra.driveos.core.settings.CockpitGaugeMetric
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.QuickAccessLogic
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.AmbientColor
import com.samev1ultra.driveos.core.theme.AppearanceMode
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.EffectiveDisplayMode
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.HomeInstrumentStyle
import com.samev1ultra.driveos.core.theme.buildDriveOsTokens
import com.samev1ultra.driveos.core.theme.resolveEffectiveDisplayMode
import com.samev1ultra.driveos.core.widgets.HomeWidgetPlacement
import com.samev1ultra.driveos.core.widgets.HomeWidgetStorage
import com.samev1ultra.driveos.core.widgets.WidgetGridLayoutEngine
import com.samev1ultra.driveos.core.widgets.WidgetSizeConstraints
import com.samev1ultra.driveos.data.repository.AppRepository
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.gps.DrivingTelemetryTracker
import com.samev1ultra.driveos.features.gps.LocationProviderSource
import com.samev1ultra.driveos.features.gps.VehicleHeadingFilter
import com.samev1ultra.driveos.features.media.MediaSessionBridge
import com.samev1ultra.driveos.features.obd.ObdPidParser
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import com.samev1ultra.driveos.ui.components.DriveOsWindowBreakpoints
import com.samev1ultra.driveos.ui.components.computeSpeedGaugeProgress
import com.samev1ultra.driveos.ui.components.sportBarMajorTicks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveOsCoreUnitTests {

    @Test
    fun `obd pid parser decodes rpm speed coolant load throttle intake and dtcs`() {
        assertEquals(2000, ObdPidParser.parseRpm("41 0C 1F 40"))
        assertEquals(0, ObdPidParser.parseRpm("41 0C 00 00"))
        assertNull(ObdPidParser.parseRpm("NO DATA"))

        assertEquals(85, ObdPidParser.parseSpeedKmh("41 0D 55"))
        assertEquals(90, ObdPidParser.parseCoolantTempC("41 05 82"))
        assertEquals(50, ObdPidParser.parseEngineLoadPct("41 04 80"))
        assertEquals(19, ObdPidParser.parseThrottlePct("41 11 32"))
        assertEquals(25, ObdPidParser.parseIntakeTempC("41 0F 41"))
        assertEquals(14.2, ObdPidParser.parseVoltage("14.2V") ?: 0.0, 0.01)

        assertEquals(listOf("P0301", "C0123"), ObdPidParser.parseTroubleCodes("43 03 01 41 23 00 00"))
    }

    @Test
    fun `driving telemetry formats speed and cardinal directions`() {
        assertEquals("N", DrivingTelemetryTracker.degreesToCardinal(0f))
        assertEquals("NE", DrivingTelemetryTracker.degreesToCardinal(45f))
        assertEquals("E", DrivingTelemetryTracker.degreesToCardinal(90f))
        assertEquals("SW", DrivingTelemetryTracker.degreesToCardinal(225f))
        assertEquals("N", DrivingTelemetryTracker.degreesToCardinal(355f))

        assertEquals(100, DrivingTelemetryTracker.formatSpeed(100.0, mph = false))
        assertEquals(62, DrivingTelemetryTracker.formatSpeed(100.0, mph = true))
    }

    @Test
    fun `media session position interpolates while playing and clamps within duration`() {
        val playingPos = MediaSessionBridge.computeLivePositionMs(
            basePositionMs = 30_000L,
            lastUpdateElapsedMs = 1_000L,
            playbackSpeed = 1.0f,
            isPlaying = true,
            durationMs = 180_000L,
            nowElapsedMs = 6_000L
        )
        assertEquals(35_000L, playingPos)

        val fastSpeedPos = MediaSessionBridge.computeLivePositionMs(
            basePositionMs = 10_000L,
            lastUpdateElapsedMs = 1_000L,
            playbackSpeed = 1.5f,
            isPlaying = true,
            durationMs = 180_000L,
            nowElapsedMs = 5_000L
        )
        assertEquals(16_000L, fastSpeedPos)

        val pausedPos = MediaSessionBridge.computeLivePositionMs(
            basePositionMs = 42_000L,
            lastUpdateElapsedMs = 1_000L,
            playbackSpeed = 1.0f,
            isPlaying = false,
            durationMs = 180_000L,
            nowElapsedMs = 9_000L
        )
        assertEquals(42_000L, pausedPos)

        val clampedPos = MediaSessionBridge.computeLivePositionMs(
            basePositionMs = 175_000L,
            lastUpdateElapsedMs = 1_000L,
            playbackSpeed = 1.0f,
            isPlaying = true,
            durationMs = 180_000L,
            nowElapsedMs = 20_000L
        )
        assertEquals(180_000L, clampedPos)
    }

    @Test
    fun `quick access enforces 4 slots prevents duplicates removes and resets`() {
        assertEquals(QuickAccessLogic.DEFAULT_SLOTS, QuickAccessLogic.parseSlots(null))

        val assignedApp = QuickAccessLogic.assignSlot(
            QuickAccessLogic.DEFAULT_SLOTS,
            slotIndex = 1,
            targetId = "app:com.spotify.music"
        )
        assertEquals(
            listOf(
                BuiltInShortcut.OBD2.id,
                "app:com.spotify.music",
                BuiltInShortcut.CONTROLS.id,
                BuiltInShortcut.DIAGNOSTICS.id
            ),
            assignedApp
        )

        // Assigning an already-assigned app to another slot must be rejected to prevent duplicates
        val duplicateAttempt = QuickAccessLogic.assignSlot(
            assignedApp,
            slotIndex = 3,
            targetId = "app:com.spotify.music"
        )
        assertEquals(assignedApp, duplicateAttempt)

        // Assigning to the same slot keeps it idempotent
        val sameSlotAttempt = QuickAccessLogic.assignSlot(
            assignedApp,
            slotIndex = 1,
            targetId = "app:com.spotify.music"
        )
        assertEquals(assignedApp, sameSlotAttempt)

        // Removing clears only that slot and roundtrips through serialization cleanly
        val removed = QuickAccessLogic.removeSlot(assignedApp, slotIndex = 2)
        assertEquals("", removed[2])
        val serialized = QuickAccessLogic.serializeSlots(removed)
        assertEquals(removed, QuickAccessLogic.parseSlots(serialized))

        // Reset restores original 4 built-in shortcuts
        assertEquals(QuickAccessLogic.DEFAULT_SLOTS, QuickAccessLogic.resetDefaults())
    }

    @Test
    fun `media session scoring detects bluetooth packages and prioritizes playing session`() {
        assertTrue(MediaSessionBridge.isBluetoothPackage("com.android.bluetooth"))
        assertTrue(MediaSessionBridge.isBluetoothPackage("com.google.android.bluetooth"))
        assertTrue(MediaSessionBridge.isBluetoothPackage("com.syu.bt"))
        assertFalse(MediaSessionBridge.isBluetoothPackage("com.spotify.music"))

        val playingBtScore = MediaSessionBridge.scoreControllerCandidate(
            playbackState = PlaybackState.STATE_PLAYING,
            hasMetadata = true,
            isBluetoothSource = true
        )
        val pausedAppScore = MediaSessionBridge.scoreControllerCandidate(
            playbackState = PlaybackState.STATE_PAUSED,
            hasMetadata = true,
            isBluetoothSource = false
        )
        val playingAppScore = MediaSessionBridge.scoreControllerCandidate(
            playbackState = PlaybackState.STATE_PLAYING,
            hasMetadata = true,
            isBluetoothSource = false
        )
        val pausedBtScore = MediaSessionBridge.scoreControllerCandidate(
            playbackState = PlaybackState.STATE_PAUSED,
            hasMetadata = true,
            isBluetoothSource = true
        )
        val deadBtScore = MediaSessionBridge.scoreControllerCandidate(
            playbackState = PlaybackState.STATE_NONE,
            hasMetadata = false,
            isBluetoothSource = true
        )

        assertTrue(playingBtScore > pausedAppScore)
        assertTrue(playingAppScore > pausedBtScore)
        assertTrue(pausedBtScore > pausedAppScore)
        assertEquals(0, deadBtScore)
    }

    @Test
    fun `home instrument display defaults to classic circular and computes scale ticks`() {
        val defaults = DriveOsSettings()
        assertEquals(HomeInstrumentStyle.CLASSIC_CIRCULAR, defaults.homeInstrumentStyle)
        assertEquals(
            listOf(
                HomeInstrumentStyle.MINIMAL,
                HomeInstrumentStyle.CLASSIC_CIRCULAR,
                HomeInstrumentStyle.SPORT_BAR
            ),
            HomeInstrumentStyle.entries
        )

        assertEquals(0f, computeSpeedGaugeProgress(80f, 240f, isUnavailable = true), 0.001f)
        assertEquals(0.5f, computeSpeedGaugeProgress(120f, 240f, isUnavailable = false), 0.001f)
        assertEquals(1f, computeSpeedGaugeProgress(300f, 240f, isUnavailable = false), 0.001f)

        assertEquals(listOf(0, 40, 80, 120, 160, 200, 240), sportBarMajorTicks(240f))
        assertEquals(listOf(0, 20, 40, 60, 80, 100, 120, 140, 160), sportBarMajorTicks(160f))
    }

    @Test
    fun `vehicle heading filter validates compass mount gps bearing threshold angle wrap and provider priority`() {
        // Horizontal/dash-flat vs upright headunit mount checks
        assertTrue(VehicleHeadingFilter.isCompassMountSuitable(pitchDeg = -15f, rollDeg = 10f))
        assertFalse(VehicleHeadingFilter.isCompassMountSuitable(pitchDeg = -75f, rollDeg = 0f))
        assertFalse(VehicleHeadingFilter.isCompassMountSuitable(pitchDeg = 0f, rollDeg = 60f))

        // Stationary or inaccurate bearing rejected; moving valid bearing accepted
        assertFalse(VehicleHeadingFilter.isGpsBearingReliable(speedKmh = 2.0, hasBearing = true, bearingAccuracyDeg = 5f, horizontalAccuracyMeters = 8f))
        assertFalse(VehicleHeadingFilter.isGpsBearingReliable(speedKmh = 45.0, hasBearing = false, bearingAccuracyDeg = 5f, horizontalAccuracyMeters = 8f))
        assertFalse(VehicleHeadingFilter.isGpsBearingReliable(speedKmh = 45.0, hasBearing = true, bearingAccuracyDeg = 65f, horizontalAccuracyMeters = 8f))
        assertFalse(VehicleHeadingFilter.isGpsBearingReliable(speedKmh = 45.0, hasBearing = true, bearingAccuracyDeg = 10f, horizontalAccuracyMeters = 90f))
        assertTrue(VehicleHeadingFilter.isGpsBearingReliable(speedKmh = 18.0, hasBearing = true, bearingAccuracyDeg = 12f, horizontalAccuracyMeters = 10f))

        // Shortest-arc 0/360 smoothing
        val wrappedForward = VehicleHeadingFilter.smoothAngle(currentDeg = 350f, targetDeg = 10f, alpha = 0.5f)
        assertEquals(0f, wrappedForward, 0.01f)
        val wrappedBackward = VehicleHeadingFilter.smoothAngle(currentDeg = 10f, targetDeg = 350f, alpha = 0.5f)
        assertEquals(0f, wrappedBackward, 0.01f)

        // Coarse network/passive fix must not overwrite recent precise GPS fix
        assertFalse(
            VehicleHeadingFilter.shouldAcceptFixOverPrevious(
                newProvider = LocationProviderSource.NETWORK,
                newAccuracyMeters = 120f,
                prevProvider = LocationProviderSource.GPS,
                prevAccuracyMeters = 8f,
                msSincePrevFix = 1_500L
            )
        )
        // After timeout, network fallback is allowed
        assertTrue(
            VehicleHeadingFilter.shouldAcceptFixOverPrevious(
                newProvider = LocationProviderSource.NETWORK,
                newAccuracyMeters = 120f,
                prevProvider = LocationProviderSource.GPS,
                prevAccuracyMeters = 8f,
                msSincePrevFix = 8_000L
            )
        )
    }

    @Test
    fun `home widget storage persists orders resizes and removes cleanly without duplicates`() {
        val defaults = DriveOsSettings()
        assertTrue(defaults.homeWidgets.isEmpty())

        var widgets = HomeWidgetStorage.addOrUpdatePlacement(
            emptyList(),
            HomeWidgetPlacement(101, "com.spotify.music", "SpotifyWidget", colSpan = 3, rowSpan = 2)
        )
        widgets = HomeWidgetStorage.addOrUpdatePlacement(
            widgets,
            HomeWidgetPlacement(102, "com.google.android.deskclock", "ClockWidget", colSpan = 2, rowSpan = 2)
        )
        widgets = HomeWidgetStorage.addOrUpdatePlacement(
            widgets,
            HomeWidgetPlacement(103, "com.google.android.calendar", "AgendaWidget", colSpan = 2, rowSpan = 2)
        )
        assertEquals(listOf(101, 102, 103), widgets.map { it.appWidgetId })
        assertEquals(listOf(0, 1, 2), widgets.map { it.orderIndex })

        // Move widget 103 earlier to index 1
        widgets = HomeWidgetStorage.movePlacement(widgets, appWidgetId = 103, delta = -1)
        assertEquals(listOf(101, 103, 102), widgets.map { it.appWidgetId })

        // Resize widget 101
        widgets = HomeWidgetStorage.resizePlacement(widgets, appWidgetId = 101, newColSpan = 4, newRowSpan = 1)
        assertEquals(4, widgets.first { it.appWidgetId == 101 }.colSpan)
        assertEquals(1, widgets.first { it.appWidgetId == 101 }.rowSpan)

        // Serialization roundtrip preserves order and sizes
        val serialized = HomeWidgetStorage.serializePlacements(widgets)
        val parsed = HomeWidgetStorage.parsePlacements(serialized)
        assertEquals(widgets, parsed)

        // Removal cleans target ID and re-indexes remaining widgets
        val afterRemove = HomeWidgetStorage.removePlacement(parsed, appWidgetId = 103)
        assertEquals(listOf(101, 102), afterRemove.map { it.appWidgetId })
        assertEquals(listOf(0, 1), afterRemove.map { it.orderIndex })

        // Pruning drops unbound/stale widget IDs and re-indexes survivors deterministically
        val withStale = parsed + HomeWidgetPlacement(2, "pkg.missing", "DeadWidget", orderIndex = 99)
        val pruned = HomeWidgetStorage.pruneInvalidPlacements(withStale) { it.appWidgetId != 2 && it.appWidgetId != 103 }
        assertEquals(listOf(101, 102), pruned.map { it.appWidgetId })
        assertEquals(listOf(0, 1), pruned.map { it.orderIndex })

        // Direct drag-to-index reordering moves across multiple slots and clamps out-of-range targets
        val reorderedBack = HomeWidgetStorage.movePlacementToIndex(parsed, appWidgetId = 102, targetIndex = 0)
        assertEquals(listOf(102, 101, 103), reorderedBack.map { it.appWidgetId })
        assertEquals(listOf(0, 1, 2), reorderedBack.map { it.orderIndex })

        val reorderedForward = HomeWidgetStorage.movePlacementToIndex(reorderedBack, appWidgetId = 102, targetIndex = 99)
        assertEquals(listOf(101, 103, 102), reorderedForward.map { it.appWidgetId })
        assertEquals(listOf(0, 1, 2), reorderedForward.map { it.orderIndex })
    }

    @Test
    fun `widget grid layout engine scales across screen sizes prevents overlaps and paginates`() {
        val phoneGrid = WidgetGridLayoutEngine.computeGridSpec(320f, 176f)
        val headunit7Grid = WidgetGridLayoutEngine.computeGridSpec(270f, 360f)
        val tablet10Grid = WidgetGridLayoutEngine.computeGridSpec(480f, 560f)

        assertTrue(phoneGrid.columns >= 2 && phoneGrid.rows >= 2)
        assertTrue(headunit7Grid.rows > phoneGrid.rows)
        assertTrue(tablet10Grid.columns >= 4 && tablet10Grid.rows >= 5)

        val constraints = mapOf(
            1 to WidgetSizeConstraints(minWidthDp = 180, minHeightDp = 70, canResizeHorizontal = true, canResizeVertical = true),
            2 to WidgetSizeConstraints(minWidthDp = 180, minHeightDp = 140, canResizeHorizontal = true, canResizeVertical = true),
            3 to WidgetSizeConstraints(minWidthDp = 180, minHeightDp = 140, canResizeHorizontal = false, canResizeVertical = false)
        )
        val placements = listOf(
            HomeWidgetPlacement(1, "pkg.a", "ClsA", colSpan = 2, rowSpan = 1, orderIndex = 0),
            HomeWidgetPlacement(2, "pkg.b", "ClsB", colSpan = 2, rowSpan = 2, orderIndex = 1),
            HomeWidgetPlacement(3, "pkg.c", "ClsC", colSpan = 2, rowSpan = 2, orderIndex = 2)
        )

        // Compact phone container packs into multiple swipeable pages without clipping or overlap
        val phonePlan = WidgetGridLayoutEngine.packWidgetsIntoPages(
            placements = placements,
            availableWidthDp = 300f,
            availableHeightDp = 176f,
            constraintsByWidgetId = constraints
        )
        assertTrue(phonePlan.pages.size >= 2)
        for (page in phonePlan.pages) {
            for (item in page.items) {
                assertTrue(item.offsetXdp + item.widthDp <= 300.5f)
                assertTrue(item.offsetYdp + item.heightDp <= 176.5f)
            }
            // Verify zero cell overlap within each page
            for (i in page.items.indices) {
                for (j in i + 1 until page.items.size) {
                    val a = page.items[i]
                    val b = page.items[j]
                    val overlaps = a.col < b.col + b.colSpan &&
                        b.col < a.col + a.colSpan &&
                        a.row < b.row + b.rowSpan &&
                        b.row < a.row + a.rowSpan
                    assertFalse(overlaps)
                }
            }
        }

        // Reflow on 10"+ landscape tablet places all 3 widgets together onto Page 0 cleanly
        val tabletPlan = WidgetGridLayoutEngine.packWidgetsIntoPages(
            placements = placements,
            availableWidthDp = 480f,
            availableHeightDp = 560f,
            constraintsByWidgetId = constraints
        )
        assertEquals(1, tabletPlan.pages.size)
        assertEquals(3, tabletPlan.pages.first().items.size)
    }

    @Test
    fun `google maps uri builder and diagnostics diagnose independent permission and services states`() {
        assertEquals(
            "geo:37.774900,-122.419400?z=16",
            AppRepository.buildMapsUri(query = null, latitude = 37.7749, longitude = -122.4194, zoomLevel = 16f)
        )
        assertEquals(
            "geo:37.774900,-122.419400?q=Gas+station",
            AppRepository.buildMapsUri(query = "Gas station", latitude = 37.7749, longitude = -122.4194, zoomLevel = 16f)
        )
        assertNull(AppRepository.buildMapsUri(query = "   ", latitude = null, longitude = null, zoomLevel = 16f))

        fun snapshot(
            installed: Boolean = true,
            servicesOn: Boolean = true,
            gmapsState: GoogleMapsLocationState = GoogleMapsLocationState.PRECISE_GRANTED,
            playServices: Boolean = true,
            gpsOrNet: Boolean = true
        ) = DeviceCapabilitiesSnapshot(
            hasGpsHardware = true,
            hasLocationPermission = true,
            hasFineLocationPermission = true,
            hasCoarseLocationPermission = true,
            isLocationServicesEnabled = servicesOn,
            isGpsProviderEnabled = gpsOrNet,
            isNetworkProviderEnabled = gpsOrNet,
            isPlayServicesAvailable = playServices,
            isGoogleMapsInstalled = installed,
            googleMapsLocationState = gmapsState,
            hasCompassSensors = false,
            hasBluetoothHardware = true,
            isBluetoothEnabled = true,
            isDefaultHomeLauncher = false,
            currentDefaultLauncherPackage = null,
            isMediaListenerEnabled = true,
            androidVersion = "13",
            sdkInt = 33,
            manufacturer = "FYT",
            model = "UIS7862",
            deviceBoard = "uis7862",
            hardwareAbi = "arm64-v8a",
            screenWidthPx = 1280,
            screenHeightPx = 720,
            densityDpi = 160,
            totalRamMb = 4096,
            availableRamMb = 2048,
            totalStorageGb = 64.0,
            availableStorageGb = 32.0,
            batteryPercent = null,
            isCharging = null,
            appVersionName = "1.0"
        )

        assertTrue(LocationDiagnosticsHelper.diagnoseGoogleMapsReason(snapshot(installed = false)).contains("not installed"))
        assertTrue(LocationDiagnosticsHelper.diagnoseGoogleMapsReason(snapshot(servicesOn = false)).contains("Location Services are disabled"))
        assertTrue(LocationDiagnosticsHelper.diagnoseGoogleMapsReason(snapshot(gmapsState = GoogleMapsLocationState.DENIED_OR_UNAVAILABLE)).contains("own Android location permission"))
        assertTrue(LocationDiagnosticsHelper.diagnoseGoogleMapsReason(snapshot(gmapsState = GoogleMapsLocationState.APPROXIMATE_ONLY)).contains("Approximate"))
        assertTrue(LocationDiagnosticsHelper.diagnoseGoogleMapsReason(snapshot(playServices = false)).contains("Play Services"))
        assertTrue(LocationDiagnosticsHelper.diagnoseGoogleMapsReason(snapshot()).contains("Precise location permission"))
    }

    @Test
    fun `launcher override defaults connectivity capability fields and tablet breakpoints work accurately`() {
        val defaults = DriveOsSettings()
        assertFalse(defaults.overrideCurrentLauncher)

        val enabledOverride = defaults.copy(overrideCurrentLauncher = true)
        assertTrue(enabledOverride.overrideCurrentLauncher)

        val connectivitySnapshot = DeviceCapabilitiesSnapshot(
            hasGpsHardware = true,
            hasLocationPermission = true,
            isGpsProviderEnabled = true,
            hasCompassSensors = true,
            hasBluetoothHardware = true,
            isBluetoothEnabled = true,
            hasBluetoothConnectPermission = true,
            hasWifiHardware = true,
            isWifiEnabled = true,
            isWifiConnected = true,
            wifiSsidLabel = "CarHotspot5G",
            wifiLinkSpeedMbps = 433,
            isDefaultHomeLauncher = true,
            currentDefaultLauncherPackage = "com.samev1ultra.driveos",
            currentDefaultLauncherLabel = "DriveOS",
            isMediaListenerEnabled = true,
            androidVersion = "13",
            sdkInt = 33,
            manufacturer = "FYT",
            model = "UIS7862",
            deviceBoard = "uis7862",
            hardwareAbi = "arm64-v8a",
            screenWidthPx = 2000,
            screenHeightPx = 1200,
            densityDpi = 240,
            totalRamMb = 8192,
            availableRamMb = 4096,
            totalStorageGb = 128.0,
            availableStorageGb = 64.0,
            batteryPercent = null,
            isCharging = null,
            appVersionName = "1.0"
        )
        assertTrue(connectivitySnapshot.hasWifiHardware)
        assertTrue(connectivitySnapshot.isWifiEnabled)
        assertTrue(connectivitySnapshot.isWifiConnected)
        assertEquals("CarHotspot5G", connectivitySnapshot.wifiSsidLabel)
        assertEquals(433, connectivitySnapshot.wifiLinkSpeedMbps)
        assertTrue(connectivitySnapshot.hasBluetoothConnectPermission)
        assertEquals("DriveOS", connectivitySnapshot.currentDefaultLauncherLabel)

        // Phone portrait uses bottom bar, not nav rail
        assertFalse(DriveOsWindowBreakpoints.shouldUseNavRail(390f))
        assertFalse(DriveOsWindowBreakpoints.isLargeTablet(390f))
        assertFalse(DriveOsWindowBreakpoints.isLandscapeCockpit(390f, 844f))
        assertFalse(DriveOsWindowBreakpoints.isPortraitTabletCockpit(390f, 844f))

        // Portrait tablet (e.g., 768x1024 or Tesla vertical headunit) uses nav rail + 2-column portrait cockpit
        assertTrue(DriveOsWindowBreakpoints.shouldUseNavRail(768f))
        assertFalse(DriveOsWindowBreakpoints.isLargeTablet(768f))
        assertFalse(DriveOsWindowBreakpoints.isLandscapeCockpit(768f, 1024f))
        assertTrue(DriveOsWindowBreakpoints.isPortraitTabletCockpit(768f, 1024f))

        // Standard 1024x600 / 1280x720 landscape headunit uses nav rail + landscape cockpit
        assertTrue(DriveOsWindowBreakpoints.shouldUseNavRail(853f))
        assertTrue(DriveOsWindowBreakpoints.isLandscapeCockpit(853f, 480f))
        assertFalse(DriveOsWindowBreakpoints.isPortraitTabletCockpit(853f, 480f))

        // Large 10"+ 2000x1200 headunit tablet uses large tablet scaling
        assertTrue(DriveOsWindowBreakpoints.shouldUseNavRail(1280f))
        assertTrue(DriveOsWindowBreakpoints.isLargeTablet(1280f))
        assertTrue(DriveOsWindowBreakpoints.isLandscapeCockpit(1280f, 750f))
    }

    @Test
    fun `display mode options resolve light dark night and automatic with car and fallback signals`() {
        assertEquals(
            listOf(
                AppearanceMode.LIGHT,
                AppearanceMode.DARK,
                AppearanceMode.NIGHT,
                AppearanceMode.AUTOMATIC
            ),
            AppearanceMode.entries
        )

        // Explicit Light, Dark, and Night modes override external signals
        assertEquals(
            EffectiveDisplayMode.LIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.LIGHT,
                isCarModeActive = true,
                systemNightSignal = true,
                systemInDarkTheme = true,
                isNightHour = true
            )
        )
        assertEquals(
            EffectiveDisplayMode.DARK,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.DARK,
                isCarModeActive = true,
                systemNightSignal = false,
                systemInDarkTheme = false,
                isNightHour = false
            )
        )
        assertEquals(
            EffectiveDisplayMode.NIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.NIGHT,
                isCarModeActive = false,
                systemNightSignal = false,
                systemInDarkTheme = false,
                isNightHour = false
            )
        )

        // Automatic: vehicle/car mode night signal ON -> NIGHT, OFF -> LIGHT
        assertEquals(
            EffectiveDisplayMode.NIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = true,
                systemNightSignal = true,
                systemInDarkTheme = false,
                isNightHour = false
            )
        )
        assertEquals(
            EffectiveDisplayMode.LIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = true,
                systemNightSignal = false,
                systemInDarkTheme = true,
                isNightHour = true
            )
        )

        // Automatic: non-car system night ON chooses NIGHT at night hours, DARK in daytime
        assertEquals(
            EffectiveDisplayMode.DARK,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = false,
                systemNightSignal = true,
                systemInDarkTheme = true,
                isNightHour = false
            )
        )
        assertEquals(
            EffectiveDisplayMode.NIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = false,
                systemNightSignal = true,
                systemInDarkTheme = true,
                isNightHour = true
            )
        )

        // Automatic: unsupported vehicle signal (null) falls back gracefully to time-of-day / system theme
        assertEquals(
            EffectiveDisplayMode.NIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = false,
                systemNightSignal = null,
                systemInDarkTheme = false,
                isNightHour = true
            )
        )
        assertEquals(
            EffectiveDisplayMode.DARK,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = false,
                systemNightSignal = null,
                systemInDarkTheme = true,
                isNightHour = false
            )
        )
        assertEquals(
            EffectiveDisplayMode.LIGHT,
            resolveEffectiveDisplayMode(
                selectedMode = AppearanceMode.AUTOMATIC,
                isCarModeActive = false,
                systemNightSignal = null,
                systemInDarkTheme = false,
                isNightHour = false
            )
        )
    }

    @Test
    fun `visual style presets and accent overrides resolve tokens across light dark and night`() {
        assertEquals(
            listOf(
                DriveOsVisualTheme.SPORT,
                DriveOsVisualTheme.LUXURY,
                DriveOsVisualTheme.CLASSIC,
                DriveOsVisualTheme.MODERN
            ),
            DriveOsVisualTheme.entries
        )
        assertEquals(
            listOf(
                AmbientColor.ICE_BLUE,
                AmbientColor.ELECTRIC_BLUE,
                AmbientColor.EMERALD,
                AmbientColor.CHAMPAGNE,
                AmbientColor.RED,
                AmbientColor.VIOLET
            ),
            AmbientColor.entries
        )

        // Preset default accents match specification
        assertEquals(AmbientColor.ELECTRIC_BLUE, DriveOsVisualTheme.SPORT.defaultAccent)
        assertEquals(AmbientColor.CHAMPAGNE, DriveOsVisualTheme.LUXURY.defaultAccent)
        assertEquals(AmbientColor.ICE_BLUE, DriveOsVisualTheme.CLASSIC.defaultAccent)
        assertEquals(AmbientColor.ICE_BLUE, DriveOsVisualTheme.MODERN.defaultAccent)

        // Settings accentOverride null falls back to preset default; non-null overrides cleanly
        val defaultLuxury = DriveOsSettings(visualTheme = DriveOsVisualTheme.LUXURY, accentOverride = null)
        assertEquals(AmbientColor.CHAMPAGNE, defaultLuxury.effectiveAccent)
        val overriddenLuxury = defaultLuxury.copy(accentOverride = AmbientColor.EMERALD)
        assertEquals(AmbientColor.EMERALD, overriddenLuxury.effectiveAccent)
        val resetLuxury = overriddenLuxury.copy(accentOverride = null)
        assertEquals(AmbientColor.CHAMPAGNE, resetLuxury.effectiveAccent)

        // Verify all 4x3 style x mode combinations maintain proper dark/night flags, corner tokens, and reduced Night luminance
        for (style in DriveOsVisualTheme.entries) {
            val light = buildDriveOsTokens(style, EffectiveDisplayMode.LIGHT)
            val dark = buildDriveOsTokens(style, EffectiveDisplayMode.DARK)
            val night = buildDriveOsTokens(style, EffectiveDisplayMode.NIGHT)

            assertFalse(light.isDark)
            assertFalse(light.isNightMode)
            assertTrue(dark.isDark)
            assertFalse(dark.isNightMode)
            assertTrue(night.isDark)
            assertTrue(night.isNightMode)

            // Night mode must be dimmer/lower glare than Dark mode, and Light brighter than Dark
            assertTrue(night.bgObsidian.red <= dark.bgObsidian.red)
            assertTrue(night.textPrimary.red < dark.textPrimary.red)
            assertTrue(light.bgObsidian.red > dark.bgObsidian.red)
            assertTrue(light.textPrimary.red < light.bgObsidian.red)

            // Accent override consistently alters the active accent across all modes
            val emeraldOverride = buildDriveOsTokens(style, EffectiveDisplayMode.DARK, AmbientColor.EMERALD)
            assertEquals(AmbientColor.EMERALD.accentFor(EffectiveDisplayMode.DARK), emeraldOverride.accent)
            assertEquals(AmbientColor.EMERALD.onAccentFor(EffectiveDisplayMode.DARK), emeraldOverride.onAccent)
        }

        // Verify Sport and Luxury have distinct geometry & dial aesthetics
        val sportTokens = buildDriveOsTokens(DriveOsVisualTheme.SPORT, EffectiveDisplayMode.DARK)
        val luxuryTokens = buildDriveOsTokens(DriveOsVisualTheme.LUXURY, EffectiveDisplayMode.DARK)
        assertTrue(sportTokens.cardCornerRadius < luxuryTokens.cardCornerRadius)
        assertTrue(sportTokens.accent != luxuryTokens.accent)
        assertTrue(sportTokens.dialBezelHighlight != luxuryTokens.dialBezelHighlight)
    }

    @Test
    fun `stored appearance preference migration maps legacy enum names safely`() {
        assertEquals(DriveOsVisualTheme.SPORT, DriveOsVisualTheme.fromStored("PERFORMANCE_SPORT"))
        assertEquals(DriveOsVisualTheme.LUXURY, DriveOsVisualTheme.fromStored("LUXURY_OEM"))
        assertEquals(DriveOsVisualTheme.CLASSIC, DriveOsVisualTheme.fromStored("EXECUTIVE_LOUNGE"))
        assertEquals(DriveOsVisualTheme.MODERN, DriveOsVisualTheme.fromStored("MINIMAL_DARK"))
        assertEquals(DriveOsVisualTheme.CLASSIC, DriveOsVisualTheme.fromStored("UNKNOWN_STYLE"))

        assertEquals(AppearanceMode.AUTOMATIC, AppearanceMode.fromStored("AUTO"))
        assertEquals(AppearanceMode.NIGHT, AppearanceMode.fromStored("NIGHT"))
        assertEquals(AppearanceMode.DARK, AppearanceMode.fromStored("BOGUS"))

        assertNull(AmbientColor.fromStoredOverride(null))
        assertNull(AmbientColor.fromStoredOverride(AmbientColor.PRESET_DEFAULT_TOKEN))
        assertEquals(AmbientColor.ELECTRIC_BLUE, AmbientColor.fromStoredOverride("DEEP_BLUE"))
        assertEquals(AmbientColor.CHAMPAGNE, AmbientColor.fromStoredOverride("WARM_GOLD"))
        assertEquals(AmbientColor.RED, AmbientColor.fromStoredOverride("ROSE"))
        assertEquals(AmbientColor.VIOLET, AmbientColor.fromStoredOverride("VIOLET"))
    }

    @Test
    fun `cockpit cluster deck and auxiliary slot customization prevent duplicates and empty decks`() {
        val defaultCfg = CockpitConfig()
        assertEquals(GaugeStyle.entries, defaultCfg.enabledClusters)
        assertEquals(CockpitConfigLogic.DEFAULT_AUXILIARY_SLOTS, defaultCfg.auxiliarySlots)

        // Toggling clusters preserves at least 1 cluster in the cockpit deck
        var deck = CockpitConfigLogic.toggleClusterInDeck(GaugeStyle.entries, GaugeStyle.MINIMAL, GaugeStyle.LUXURY)
        assertEquals(listOf(GaugeStyle.LUXURY, GaugeStyle.SPORT, GaugeStyle.EXECUTIVE), deck)
        deck = CockpitConfigLogic.toggleClusterInDeck(deck, GaugeStyle.SPORT, GaugeStyle.LUXURY)
        deck = CockpitConfigLogic.toggleClusterInDeck(deck, GaugeStyle.EXECUTIVE, GaugeStyle.LUXURY)
        assertEquals(listOf(GaugeStyle.LUXURY), deck)
        val blockedLastRemoval = CockpitConfigLogic.toggleClusterInDeck(deck, GaugeStyle.LUXURY, GaugeStyle.LUXURY)
        assertEquals(listOf(GaugeStyle.LUXURY), blockedLastRemoval)

        // Serialization roundtrip
        val serializedDeck = CockpitConfigLogic.serializeEnabledClusters(listOf(GaugeStyle.SPORT, GaugeStyle.MINIMAL))
        assertEquals(listOf(GaugeStyle.SPORT, GaugeStyle.MINIMAL), CockpitConfigLogic.parseEnabledClusters(serializedDeck))
        assertEquals(GaugeStyle.entries, CockpitConfigLogic.parseEnabledClusters(null))

        // Auxiliary slots swap instead of duplicating when assigning an already-present metric
        val swapped = CockpitConfigLogic.assignAuxiliarySlot(
            current = CockpitConfigLogic.DEFAULT_AUXILIARY_SLOTS,
            slotIndex = 0,
            metric = CockpitGaugeMetric.BATTERY_VOLTAGE
        )
        assertEquals(
            listOf(
                CockpitGaugeMetric.BATTERY_VOLTAGE,
                CockpitGaugeMetric.THROTTLE,
                CockpitGaugeMetric.COOLANT_TEMP,
                CockpitGaugeMetric.ENGINE_LOAD
            ),
            swapped
        )
        assertEquals(4, swapped.distinct().size)

        // Move slot swaps adjacently and roundtrips
        val moved = CockpitConfigLogic.moveAuxiliarySlot(swapped, slotIndex = 1, delta = -1)
        assertEquals(CockpitGaugeMetric.THROTTLE, moved[0])
        assertEquals(CockpitGaugeMetric.BATTERY_VOLTAGE, moved[1])
        val serializedSlots = CockpitConfigLogic.serializeAuxiliarySlots(moved)
        assertEquals(moved, CockpitConfigLogic.parseAuxiliarySlots(serializedSlots))
    }

    @Test
    fun `cockpit telemetry formatter uses real sensor values respects units and never fabricates data`() {
        val emptyTelemetry = DrivingTelemetryState()
        val emptyObd = ObdTelemetryState()
        val metricSettings = DriveOsSettings(speedUnit = SpeedUnit.KMH, tempUnit = TempUnit.CELSIUS)

        // Unavailable OBD2 and GPS fields return dash instead of fabricated 0s
        val missingRpm = CockpitConfigLogic.formatMetricReadout(CockpitGaugeMetric.RPM, metricSettings, emptyTelemetry, emptyObd)
        assertFalse(missingRpm.isAvailable)
        assertEquals("—", missingRpm.valueText)

        val missingCoolant = CockpitConfigLogic.formatMetricReadout(CockpitGaugeMetric.COOLANT_TEMP, metricSettings, emptyTelemetry, emptyObd)
        assertFalse(missingCoolant.isAvailable)
        assertEquals("—", missingCoolant.valueText)

        // Real OBD2 + GPS telemetry formats accurately in both Celsius and Fahrenheit
        val liveObd = ObdTelemetryState(
            rpm = 6700,
            coolantTempC = 100,
            engineLoadPct = 72,
            batteryVoltage = 14.1
        )
        val liveTelemetry = DrivingTelemetryState(
            hasGpsFix = true,
            headingDegrees = 90f,
            cardinalDirection = "E",
            hasReliableHeading = true,
            altitudeMeters = 100.0
        )

        val rpmReadout = CockpitConfigLogic.formatMetricReadout(CockpitGaugeMetric.RPM, metricSettings, liveTelemetry, liveObd)
        assertTrue(rpmReadout.isAvailable)
        assertTrue(rpmReadout.isAlert) // 6700 >= default 6500 redline
        assertEquals("6,700", rpmReadout.valueText)

        val coolantC = CockpitConfigLogic.formatMetricReadout(CockpitGaugeMetric.COOLANT_TEMP, metricSettings, liveTelemetry, liveObd)
        assertEquals("100 °C", coolantC.valueText)

        val imperialSettings = metricSettings.copy(speedUnit = SpeedUnit.MPH, tempUnit = TempUnit.FAHRENHEIT)
        val coolantF = CockpitConfigLogic.formatMetricReadout(CockpitGaugeMetric.COOLANT_TEMP, imperialSettings, liveTelemetry, liveObd)
        assertEquals("212 °F", coolantF.valueText)

        val altFt = CockpitConfigLogic.formatMetricReadout(CockpitGaugeMetric.ALTITUDE, imperialSettings, liveTelemetry, liveObd)
        assertEquals("328 ft", altFt.valueText)

        assertEquals(240f, CockpitConfigLogic.speedScaleMax(SpeedUnit.KMH, highSpeedScale = false), 0.01f)
        assertEquals(300f, CockpitConfigLogic.speedScaleMax(SpeedUnit.KMH, highSpeedScale = true), 0.01f)
        assertEquals(160f, CockpitConfigLogic.speedScaleMax(SpeedUnit.MPH, highSpeedScale = false), 0.01f)
        assertEquals(200f, CockpitConfigLogic.speedScaleMax(SpeedUnit.MPH, highSpeedScale = true), 0.01f)
        assertEquals(30, CockpitConfigLogic.speedTickStep(SpeedUnit.KMH, highSpeedScale = true))
        assertEquals(20, CockpitConfigLogic.speedTickStep(SpeedUnit.MPH, highSpeedScale = true))
    }
}

package com.samev1ultra.driveos.features.media

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DriveOsNotificationListenerService : NotificationListenerService()

data class ActiveMediaState(
    val hasPermission: Boolean = false,
    val hasActiveSession: Boolean = false,
    val sourceAppPackage: String = "",
    val sourceAppName: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArt: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val canSeek: Boolean = false,
    val isBluetoothAudioSource: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val bluetoothDeviceName: String = "",
    val vendorBluetoothAppPackage: String = ""
)

class MediaSessionBridge(private val context: Context) {

    private val _mediaState = MutableStateFlow(ActiveMediaState())
    val mediaState: StateFlow<ActiveMediaState> = _mediaState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressTickerJob: Job? = null
    private var delayedBtRefreshJob: Job? = null
    private var artDecodeJob: Job? = null

    private var basePositionMs: Long = 0L
    private var baseUpdateElapsedMs: Long = 0L
    private var basePlaybackSpeed: Float = 1.0f

    private var currentArtUri: String? = null
    private var cachedArtUri: String? = null
    private var cachedUriArtBitmap: ImageBitmap? = null

    private var sessionManager: MediaSessionManager? = null
    private var activeControllers: List<MediaController> = emptyList()
    private val registeredCallbacks = mutableListOf<Pair<MediaController, MediaController.Callback>>()
    private var chosenController: MediaController? = null

    private var isBtConnectedState: Boolean = false
    private var connectedBtName: String = ""
    private var receiverRegistered: Boolean = false

    private val listenerComponent = ComponentName(context, DriveOsNotificationListenerService::class.java)

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindControllers(controllers.orEmpty())
        }

    private val bluetoothAndAudioReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (btState == BluetoothAdapter.STATE_OFF || btState == BluetoothAdapter.STATE_TURNING_OFF) {
                        isBtConnectedState = false
                        connectedBtName = ""
                        refreshSessions()
                    } else if (btState == BluetoothAdapter.STATE_ON) {
                        scheduleDelayedSessionRefresh()
                    }
                }
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED -> {
                    val connState = intent.getIntExtra(
                        BluetoothProfile.EXTRA_STATE,
                        intent.getIntExtra(BluetoothAdapter.EXTRA_CONNECTION_STATE, -1)
                    )
                    val device = extractBluetoothDevice(intent)
                    when (connState) {
                        BluetoothProfile.STATE_CONNECTED -> {
                            isBtConnectedState = true
                            val devName = safeDeviceName(device)
                            if (devName.isNotBlank()) connectedBtName = devName
                            refreshSessions()
                            scheduleDelayedSessionRefresh()
                        }
                        BluetoothProfile.STATE_DISCONNECTED -> {
                            isBtConnectedState = inspectBluetoothProfileConnected()
                            if (!isBtConnectedState) connectedBtName = ""
                            refreshSessions()
                        }
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val devName = safeDeviceName(extractBluetoothDevice(intent))
                    if (devName.isNotBlank()) connectedBtName = devName
                    isBtConnectedState = inspectBluetoothProfileConnected() || isBtConnectedState
                    scheduleDelayedSessionRefresh()
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    isBtConnectedState = inspectBluetoothProfileConnected()
                    if (!isBtConnectedState) connectedBtName = ""
                    refreshSessions()
                }
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    refreshFromChosenController()
                }
            }
        }
    }

    fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(listenerComponent.flattenToString()) ||
            enabled.contains(listenerComponent.flattenToShortString())
    }

    fun startObserving() {
        registerBluetoothAudioReceiverIfNeeded()
        updateBluetoothStatusSnapshot()

        val permitted = hasNotificationAccess()
        if (!permitted) {
            stopTicker()
            unregisterAllControllerCallbacks()
            chosenController = null
            _mediaState.value = idleState(hasPermission = false)
            return
        }

        runCatching {
            val mgr = sessionManager ?: (context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)
                ?.also { sessionManager = it }
            mgr?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            mgr?.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
            val controllers = mgr?.getActiveSessions(listenerComponent).orEmpty()
            bindControllers(controllers)
        }.onFailure {
            stopTicker()
            _mediaState.value = idleState(hasPermission = false)
        }
    }

    fun stopObserving() {
        stopTicker()
        delayedBtRefreshJob?.cancel()
        artDecodeJob?.cancel()
        unregisterBluetoothAudioReceiver()
        unregisterAllControllerCallbacks()
        runCatching {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        activeControllers = emptyList()
        chosenController = null
    }

    fun refreshSessions() {
        startObserving()
    }

    private fun scheduleDelayedSessionRefresh() {
        delayedBtRefreshJob?.cancel()
        delayedBtRefreshJob = scope.launch {
            delay(900L)
            updateBluetoothStatusSnapshot()
            if (hasNotificationAccess()) {
                runCatching {
                    val controllers = sessionManager?.getActiveSessions(listenerComponent).orEmpty()
                    bindControllers(controllers)
                }
            } else {
                refreshFromChosenController()
            }
        }
    }

    private fun registerBluetoothAudioReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(bluetoothAndAudioReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(bluetoothAndAudioReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    private fun unregisterBluetoothAudioReceiver() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(bluetoothAndAudioReceiver) }
        receiverRegistered = false
    }

    private fun bindControllers(controllers: List<MediaController>) {
        unregisterAllControllerCallbacks()
        activeControllers = controllers

        controllers.forEach { controller ->
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    selectBestAndRefresh()
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    selectBestAndRefresh()
                }

                override fun onSessionDestroyed() {
                    refreshSessions()
                }
            }
            runCatching {
                controller.registerCallback(cb)
                registeredCallbacks.add(controller to cb)
            }
        }

        selectBestAndRefresh()
    }

    private fun unregisterAllControllerCallbacks() {
        registeredCallbacks.forEach { (controller, cb) ->
            runCatching { controller.unregisterCallback(cb) }
        }
        registeredCallbacks.clear()
    }

    private fun selectBestAndRefresh() {
        updateBluetoothStatusSnapshot()
        chosenController = activeControllers.maxByOrNull { controller ->
            val metadata = controller.metadata
            val hasMetadata = !extractTitle(metadata).isNullOrBlank() ||
                !extractArtist(metadata).isNullOrBlank()
            val pkg = controller.packageName.orEmpty()
            scoreControllerCandidate(
                playbackState = controller.playbackState?.state,
                hasMetadata = hasMetadata,
                isBluetoothSource = isBluetoothPackage(pkg)
            )
        }
        refreshFromChosenController()
    }

    private fun refreshFromChosenController() {
        val controller = chosenController
        val permitted = hasNotificationAccess()
        if (controller == null) {
            stopTicker()
            currentArtUri = null
            _mediaState.value = idleState(hasPermission = permitted)
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val pkg = controller.packageName.orEmpty()
        val isBtSource = isBluetoothPackage(pkg)

        // If a Bluetooth controller sits completely idle/stopped with no metadata after BT disconnected, drop to idle
        val pbState = playback?.state
        val title = extractTitle(metadata).orEmpty()
        val artist = extractArtist(metadata).orEmpty()
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        if (isBtSource && !isBtConnectedState && pbState != PlaybackState.STATE_PLAYING && title.isBlank()) {
            stopTicker()
            currentArtUri = null
            _mediaState.value = idleState(hasPermission = permitted)
            return
        }

        val duration = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val inlineArtBitmap: Bitmap? = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val artUriString = extractArtUri(metadata)
        val resolvedArt: ImageBitmap? = when {
            inlineArtBitmap != null -> {
                currentArtUri = null
                inlineArtBitmap.asImageBitmap()
            }
            !artUriString.isNullOrBlank() -> {
                currentArtUri = artUriString
                if (artUriString == cachedArtUri && cachedUriArtBitmap != null) {
                    cachedUriArtBitmap
                } else {
                    loadArtUriAsync(artUriString)
                    null
                }
            }
            else -> {
                currentArtUri = null
                null
            }
        }

        val appLabel = when {
            isBtSource && connectedBtName.isNotBlank() -> "Bluetooth · $connectedBtName"
            isBtSource -> "Bluetooth Audio"
            else -> runCatching {
                val ai = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)
        }

        val playing = pbState == PlaybackState.STATE_PLAYING
        val canSeek = duration > 0L && ((playback?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L
        basePositionMs = (playback?.position ?: 0L).coerceAtLeast(0L)
        baseUpdateElapsedMs = playback?.lastPositionUpdateTime ?: 0L
        basePlaybackSpeed = playback?.playbackSpeed ?: 1.0f

        val currentPos = computeLivePositionMs(
            basePositionMs = basePositionMs,
            lastUpdateElapsedMs = baseUpdateElapsedMs,
            playbackSpeed = basePlaybackSpeed,
            isPlaying = playing,
            durationMs = duration,
            nowElapsedMs = SystemClock.elapsedRealtime()
        )

        _mediaState.value = ActiveMediaState(
            hasPermission = permitted,
            hasActiveSession = true,
            sourceAppPackage = pkg,
            sourceAppName = appLabel,
            title = title,
            artist = artist,
            album = album,
            albumArt = resolvedArt,
            isPlaying = playing,
            positionMs = currentPos,
            durationMs = duration,
            canSeek = canSeek,
            isBluetoothAudioSource = isBtSource,
            isBluetoothConnected = isBtConnectedState || isBtSource,
            bluetoothDeviceName = connectedBtName,
            vendorBluetoothAppPackage = findInstalledVendorBluetoothApp()
        )

        updateTicker(isPlaying = playing, durationMs = duration)
    }

    private fun loadArtUriAsync(uriString: String) {
        artDecodeJob?.cancel()
        artDecodeJob = scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(uriString)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 384) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    }?.asImageBitmap()
                }.getOrNull()
            }
            if (decoded != null && currentArtUri == uriString) {
                cachedArtUri = uriString
                cachedUriArtBitmap = decoded
                _mediaState.value = _mediaState.value.copy(albumArt = decoded)
            }
        }
    }

    private fun idleState(hasPermission: Boolean): ActiveMediaState {
        return ActiveMediaState(
            hasPermission = hasPermission,
            hasActiveSession = false,
            isBluetoothConnected = isBtConnectedState,
            bluetoothDeviceName = connectedBtName,
            vendorBluetoothAppPackage = findInstalledVendorBluetoothApp()
        )
    }

    private fun updateTicker(isPlaying: Boolean, durationMs: Long) {
        if (!isPlaying || durationMs <= 0L) {
            stopTicker()
            return
        }
        if (progressTickerJob?.isActive == true) return
        progressTickerJob = scope.launch {
            while (isActive) {
                delay(500L)
                val state = _mediaState.value
                if (!state.hasActiveSession || !state.isPlaying || state.durationMs <= 0L) {
                    break
                }
                val livePos = computeLivePositionMs(
                    basePositionMs = basePositionMs,
                    lastUpdateElapsedMs = baseUpdateElapsedMs,
                    playbackSpeed = basePlaybackSpeed,
                    isPlaying = true,
                    durationMs = state.durationMs,
                    nowElapsedMs = SystemClock.elapsedRealtime()
                )
                if (livePos != state.positionMs) {
                    _mediaState.value = state.copy(positionMs = livePos)
                }
            }
        }
    }

    private fun stopTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = null
    }

    fun playPause() {
        val controller = chosenController
        if (controller != null) {
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) controller.transportControls.pause() else controller.transportControls.play()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun next() {
        val controller = chosenController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun previous() {
        val controller = chosenController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = chosenController ?: return
        val current = _mediaState.value
        val clamped = if (current.durationMs > 0L) {
            positionMs.coerceIn(0L, current.durationMs)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        runCatching {
            controller.transportControls.seekTo(clamped)
        }
        basePositionMs = clamped
        baseUpdateElapsedMs = SystemClock.elapsedRealtime()
        _mediaState.value = current.copy(positionMs = clamped)
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun launchActiveMediaApp() {
        val state = _mediaState.value
        val pkg = state.sourceAppPackage.takeIf { it.isNotBlank() }
            ?: state.vendorBluetoothAppPackage.takeIf { state.isBluetoothConnected && it.isNotBlank() }
            ?: return
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return
        runCatching { context.startActivity(intent) }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun updateBluetoothStatusSnapshot() {
        isBtConnectedState = inspectBluetoothProfileConnected()
        if (!isBtConnectedState) {
            connectedBtName = ""
        }
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    private fun inspectBluetoothProfileConnected(): Boolean {
        if (!hasBluetoothConnectPermission()) return false
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return false
        val adapter = btManager.adapter ?: return false
        if (!adapter.isEnabled) return false
        return runCatching {
            val a2dpState = adapter.getProfileConnectionState(BluetoothProfile.A2DP)
            val a2dpSinkState = adapter.getProfileConnectionState(PROFILE_A2DP_SINK)
            a2dpState == BluetoothProfile.STATE_CONNECTED ||
                a2dpSinkState == BluetoothProfile.STATE_CONNECTED
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice?): String {
        if (device == null || !hasBluetoothConnectPermission()) return ""
        return runCatching { device.name.orEmpty() }.getOrDefault("")
    }

    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun findInstalledVendorBluetoothApp(): String {
        val pm = context.packageManager
        for (pkg in vendorBtPlayerPackages) {
            if (runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)) {
                return pkg
            }
        }
        return ""
    }

    private fun extractTitle(metadata: MediaMetadata?): String? {
        return metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    }

    private fun extractArtist(metadata: MediaMetadata?): String? {
        return metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
    }

    private fun extractArtUri(metadata: MediaMetadata?): String? {
        return metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
    }

    companion object {
        private const val PROFILE_A2DP_SINK = 11
        private const val ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED =
            "android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED"

        private val bluetoothAudioPackages = setOf(
            "com.android.bluetooth",
            "com.google.android.bluetooth",
            "com.syu.bt",
            "com.syu.music",
            "com.tw.bt",
            "com.ts.bt",
            "com.xyauto.bt",
            "com.qf.bt",
            "com.goodocom.gocsdk",
            "com.autochips.bluetooth"
        )

        private val vendorBtPlayerPackages = listOf(
            "com.syu.bt",
            "com.syu.music",
            "com.tw.bt",
            "com.ts.bt",
            "com.xyauto.bt",
            "com.qf.bt"
        )

        fun isBluetoothPackage(packageName: String): Boolean {
            if (packageName.isBlank()) return false
            val lower = packageName.lowercase()
            return lower in bluetoothAudioPackages ||
                lower.contains("bluetooth") ||
                lower.endsWith(".bt")
        }

        fun scoreControllerCandidate(
            playbackState: Int?,
            hasMetadata: Boolean,
            isBluetoothSource: Boolean
        ): Int {
            val base = when (playbackState) {
                PlaybackState.STATE_PLAYING -> 100
                PlaybackState.STATE_BUFFERING,
                PlaybackState.STATE_FAST_FORWARDING,
                PlaybackState.STATE_REWINDING,
                PlaybackState.STATE_SKIPPING_TO_NEXT,
                PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
                PlaybackState.STATE_CONNECTING -> 70
                PlaybackState.STATE_PAUSED -> if (hasMetadata) 50 else 40
                PlaybackState.STATE_STOPPED,
                PlaybackState.STATE_NONE,
                PlaybackState.STATE_ERROR,
                null -> if (hasMetadata) 25 else 0
                else -> if (hasMetadata) 25 else 10
            }
            val btBonus = if (isBluetoothSource && (base > 0 || hasMetadata)) 5 else 0
            return base + btBonus
        }

        fun computeLivePositionMs(
            basePositionMs: Long,
            lastUpdateElapsedMs: Long,
            playbackSpeed: Float,
            isPlaying: Boolean,
            durationMs: Long,
            nowElapsedMs: Long
        ): Long {
            val safeBase = basePositionMs.coerceAtLeast(0L)
            if (durationMs <= 0L) return safeBase
            val raw = if (isPlaying && lastUpdateElapsedMs > 0L && nowElapsedMs > lastUpdateElapsedMs) {
                val delta = ((nowElapsedMs - lastUpdateElapsedMs) * playbackSpeed.coerceAtLeast(0f)).toLong()
                safeBase + delta
            } else {
                safeBase
            }
            return raw.coerceIn(0L, durationMs)
        }
    }
}

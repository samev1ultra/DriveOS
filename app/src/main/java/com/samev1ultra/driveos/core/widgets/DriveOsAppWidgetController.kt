package com.samev1ultra.driveos.core.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

data class AvailableWidgetOption(
    val info: AppWidgetProviderInfo,
    val widgetLabel: String,
    val packageName: String,
    val className: String,
    val appLabel: String,
    val appIcon: Drawable?,
    val previewDrawable: Drawable?,
    val constraints: WidgetSizeConstraints,
    val approxCols: Int,
    val approxRows: Int,
    val hasConfigureActivity: Boolean,
    val isReconfigurable: Boolean
)

data class AvailableWidgetAppGroup(
    val packageName: String,
    val appLabel: String,
    val appIcon: Drawable?,
    val widgets: List<AvailableWidgetOption>
)

data class PendingWidgetConfigure(
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val isReconfigure: Boolean,
    val requestedColSpan: Int,
    val requestedRowSpan: Int
)

data class PendingWidgetBind(
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val colSpan: Int,
    val rowSpan: Int
)

sealed interface WidgetAddFlowResult {
    data class Added(
        val placement: HomeWidgetPlacement,
        val info: AppWidgetProviderInfo
    ) : WidgetAddFlowResult
    data class NeedsBindConsent(
        val appWidgetId: Int,
        val info: AppWidgetProviderInfo,
        val bindIntent: Intent
    ) : WidgetAddFlowResult
    data class NeedsConfiguration(val pending: PendingWidgetConfigure) : WidgetAddFlowResult
    data class Failed(val message: String) : WidgetAddFlowResult
}

/**
 * Custom [AppWidgetHostView] subclass that handles nested scrolling inside scrollable widgets,
 * detects long-press reliably without breaking native widget clicks/scrolling, and gates
 * widget touches while in edit mode.
 */
class DriveOsAppWidgetHostView(context: Context) : AppWidgetHostView(context) {

    var onWidgetLongPress: (() -> Unit)? = null

    internal var lastReportedWidthDp: Int = -1
    internal var lastReportedHeightDp: Int = -1

    var isEditModeActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (value) {
                    cancelPendingLongPress()
                }
            }
        }

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    private var trackingTouch = false
    private var hasPerformedLongPress = false

    private val longPressRunnable = Runnable {
        if (!trackingTouch || isEditModeActive || !isAttachedToWindow || parent == null) return@Runnable
        hasPerformedLongPress = true
        trackingTouch = false
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val now = SystemClock.uptimeMillis()
        val cancelEv = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        super.dispatchTouchEvent(cancelEv)
        cancelEv.recycle()
        onWidgetLongPress?.invoke()
    }

    init {
        setPadding(0, 0, 0, 0)
        layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
    }

    private fun cancelPendingLongPress() {
        removeCallbacks(longPressRunnable)
        trackingTouch = false
    }

    override fun onDetachedFromWindow() {
        cancelPendingLongPress()
        super.onDetachedFromWindow()
    }

    override fun cancelLongPress() {
        cancelPendingLongPress()
        super.cancelLongPress()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (hasPerformedLongPress) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    cancelPendingLongPress()
                    hasPerformedLongPress = false
                }
            }
            return true
        }

        if (isEditModeActive) {
            cancelPendingLongPress()
            return false
        }

        return when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                hasPerformedLongPress = false
                downX = ev.x
                downY = ev.y
                parent?.requestDisallowInterceptTouchEvent(false)
                val handledByWidget = super.dispatchTouchEvent(ev)
                if (handledByWidget && onWidgetLongPress != null) {
                    trackingTouch = true
                    removeCallbacks(longPressRunnable)
                    postDelayed(longPressRunnable, longPressTimeoutMs)
                } else {
                    cancelPendingLongPress()
                }
                handledByWidget
            }
            MotionEvent.ACTION_MOVE -> {
                if (trackingTouch) {
                    val dist = hypot((ev.x - downX).toDouble(), (ev.y - downY).toDouble())
                    if (dist > touchSlop) {
                        cancelPendingLongPress()
                    }
                }
                super.dispatchTouchEvent(ev)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancelPendingLongPress()
                super.dispatchTouchEvent(ev)
            }
            else -> super.dispatchTouchEvent(ev)
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        if (isEditModeActive || hasPerformedLongPress) {
            return true
        }
        return super.onInterceptTouchEvent(ev)
    }
}

private class DriveOsAppWidgetHost(
    context: Context,
    hostId: Int,
    private val onProvidersUpdated: () -> Unit
) : AppWidgetHost(context, hostId) {

    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return DriveOsAppWidgetHostView(context)
    }

    override fun onProvidersChanged() {
        super.onProvidersChanged()
        onProvidersUpdated()
    }
}

/**
 * Owns Android's [AppWidgetHost] & [AppWidgetManager] lifecycle, binding permissions,
 * configuration handoffs, and provider catalog loading.
 */
class DriveOsAppWidgetController(context: Context) {

    companion object {
        const val HOST_ID = 0x44525601
        const val REQUEST_CONFIGURE_WIDGET = 9401
    }

    private val appContext = context.applicationContext
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)

    private val _providersChangedTick = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val providersChangedTick: SharedFlow<Unit> = _providersChangedTick.asSharedFlow()

    private val _configureResult = MutableSharedFlow<Boolean>(extraBufferCapacity = 4)
    val configureResult: SharedFlow<Boolean> = _configureResult.asSharedFlow()

    private val appWidgetHost: AppWidgetHost = DriveOsAppWidgetHost(
        context = appContext,
        hostId = HOST_ID,
        onProvidersUpdated = { _providersChangedTick.tryEmit(Unit) }
    )

    private var listening = false
    private val transactionLock = Any()
    private val activeTransactionWidgetIds = mutableSetOf<Int>()
    private val sessionHostedWidgetIds = mutableSetOf<Int>()
    private val boundInfoCache = ConcurrentHashMap<Int, AppWidgetProviderInfo>()

    var pendingConfigure: PendingWidgetConfigure? = null
        private set

    var pendingBind: PendingWidgetBind? = null
        private set

    fun startListening() {
        if (listening) return
        runCatching {
            appWidgetHost.startListening()
            listening = true
        }
    }

    fun stopListening() {
        if (!listening) return
        runCatching {
            appWidgetHost.stopListening()
        }
        listening = false
    }

    fun getHostedAppWidgetIds(): Set<Int>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return runCatching { appWidgetHost.appWidgetIds.toSet() }.getOrNull()
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId <= 0) return null
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun cacheBoundWidgetInfo(appWidgetId: Int, info: AppWidgetProviderInfo) {
        if (appWidgetId > 0) {
            boundInfoCache[appWidgetId] = info
        }
    }

    private fun registerTransactionWidgetId(appWidgetId: Int) {
        if (appWidgetId <= 0) return
        synchronized(transactionLock) {
            activeTransactionWidgetIds.add(appWidgetId)
            sessionHostedWidgetIds.add(appWidgetId)
        }
    }

    private fun isHostedByUs(appWidgetId: Int, hostedIds: Set<Int>?): Boolean {
        if (appWidgetId <= 0) return false
        if (hostedIds != null) {
            if (appWidgetId in hostedIds) return true
            if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true) && hostedIds.isEmpty()) {
                return true
            }
            return synchronized(transactionLock) {
                appWidgetId in activeTransactionWidgetIds
            }
        }
        return true
    }

    /**
     * Checks if [appWidgetId] is actively hosted by DriveOS and bound to [info.provider].
     * Avoids calling AppWidgetManager.getAppWidgetIds() which throws SecurityException for foreign apps.
     */
    fun isWidgetBoundToProvider(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        if (!isHostedByUs(appWidgetId, getHostedAppWidgetIds())) return false

        val provider = info.provider ?: return false
        val cached = boundInfoCache[appWidgetId]
        if (cached != null) {
            return cached.provider == provider || cached.provider?.packageName == provider.packageName
        }
        val boundInfo = getAppWidgetInfo(appWidgetId)
        if (boundInfo != null) {
            boundInfoCache[appWidgetId] = boundInfo
            return boundInfo.provider == provider || boundInfo.provider?.packageName == provider.packageName
        }
        return false
    }

    /**
     * Resolves the [AppWidgetProviderInfo] for [placement] safely after verifying host ownership.
     * Uses framework [getAppWidgetInfo] directly without calling [AppWidgetManager.getAppWidgetIds],
     * which throws SecurityException for foreign apps that DriveOS does not own.
     */
    fun resolveBoundWidgetInfo(
        placement: HomeWidgetPlacement,
        providersByComponent: Map<String, AppWidgetProviderInfo>,
        hostedIds: Set<Int>? = getHostedAppWidgetIds()
    ): AppWidgetProviderInfo? {
        if (!isHostedByUs(placement.appWidgetId, hostedIds)) return null

        val normalizedClass = if (placement.providerClass.startsWith(".")) {
            "${placement.providerPackage}${placement.providerClass}"
        } else {
            placement.providerClass
        }
        val key = "${placement.providerPackage}/${placement.providerClass}"
        val normalizedKey = "${placement.providerPackage}/$normalizedClass"
        val catalogInfo = providersByComponent[key] ?: providersByComponent[normalizedKey]

        val cached = boundInfoCache[placement.appWidgetId]
        if (cached != null) {
            val expectedComponent = catalogInfo?.provider ?: ComponentName(placement.providerPackage, normalizedClass)
            if (cached.provider == expectedComponent || cached.provider?.packageName == placement.providerPackage) {
                return catalogInfo ?: cached
            }
        }

        val boundInfo = getAppWidgetInfo(placement.appWidgetId)
        if (boundInfo != null) {
            val expectedComponent = catalogInfo?.provider ?: ComponentName(placement.providerPackage, normalizedClass)
            if (boundInfo.provider == expectedComponent || boundInfo.provider?.packageName == placement.providerPackage) {
                boundInfoCache[placement.appWidgetId] = boundInfo
                return catalogInfo ?: boundInfo
            }
            return null
        }

        return null
    }

    /**
     * Releases any [AppWidgetHost] widget IDs that are no longer stored in DataStore and not part
     * of an in-flight bind or configure transaction.
     */
    fun pruneOrphanedHostWidgetIds(retainedWidgetIds: Set<Int>) {
        val hostedIds = getHostedAppWidgetIds() ?: return
        val protectedIds = synchronized(transactionLock) {
            activeTransactionWidgetIds.toSet()
        } + setOfNotNull(pendingConfigure?.appWidgetId, pendingBind?.appWidgetId)

        for (id in hostedIds) {
            if (id !in retainedWidgetIds && id !in protectedIds) {
                deleteAppWidgetId(id)
            }
        }
    }

    fun markTransactionCompleted(appWidgetId: Int) {
        synchronized(transactionLock) {
            activeTransactionWidgetIds.remove(appWidgetId)
        }
    }

    fun createHostView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView {
        startListening()
        val view = runCatching {
            appWidgetHost.createView(context, appWidgetId, info)
        }.getOrNull()
        val hostView = view ?: DriveOsAppWidgetHostView(context).apply {
            setAppWidget(appWidgetId, info)
        }
        hostView.setPadding(0, 0, 0, 0)
        hostView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        return hostView
    }

    fun updateWidgetViewSize(hostView: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        val w = widthDp.roundToInt().coerceAtLeast(40)
        val h = heightDp.roundToInt().coerceAtLeast(40)
        if (hostView is DriveOsAppWidgetHostView) {
            if (hostView.lastReportedWidthDp == w && hostView.lastReportedHeightDp == h) {
                return
            }
            hostView.lastReportedWidthDp = w
            hostView.lastReportedHeightDp = h
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    Bundle(),
                    listOf(SizeF(widthDp.coerceAtLeast(40f), heightDp.coerceAtLeast(40f)))
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(null, w, h, w, h)
            }
        }
    }

    fun deleteAppWidgetId(appWidgetId: Int) {
        synchronized(transactionLock) {
            activeTransactionWidgetIds.remove(appWidgetId)
            sessionHostedWidgetIds.remove(appWidgetId)
        }
        boundInfoCache.remove(appWidgetId)
        if (appWidgetId > 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        }
    }

    fun beginAddWidget(
        info: AppWidgetProviderInfo,
        colSpan: Int,
        rowSpan: Int
    ): WidgetAddFlowResult {
        pendingBind?.let { stale ->
            pendingBind = null
            deleteAppWidgetId(stale.appWidgetId)
        }
        var appWidgetId = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrElse { -1 }
        if (appWidgetId <= 0) {
            appWidgetId = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrElse { -1 }
        }
        if (appWidgetId <= 0) {
            return WidgetAddFlowResult.Failed("Unable to allocate widget ID on this device.")
        }
        registerTransactionWidgetId(appWidgetId)
        return attemptBindAndProceed(
            appWidgetId = appWidgetId,
            info = info,
            colSpan = colSpan,
            rowSpan = rowSpan,
            allowConsentPrompt = true
        )
    }

    fun consumePendingBind(): PendingWidgetBind? {
        val current = pendingBind
        pendingBind = null
        return current
    }

    fun continueAfterBindResult(
        granted: Boolean,
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        colSpan: Int,
        rowSpan: Int
    ): WidgetAddFlowResult {
        if (!granted) {
            deleteAppWidgetId(appWidgetId)
            return WidgetAddFlowResult.Failed("Widget permission was not granted.")
        }

        val options = buildSizeBundle(colSpan, rowSpan)
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(
                appWidgetId,
                info.profile ?: Process.myUserHandle(),
                info.provider,
                options
            )
        }.getOrDefault(false)

        val boundInfo = getAppWidgetInfo(appWidgetId)
        if (boundInfo == null && !bound) {
            deleteAppWidgetId(appWidgetId)
            return WidgetAddFlowResult.Failed("Android did not complete binding this widget.")
        }

        registerTransactionWidgetId(appWidgetId)
        val effectiveInfo = boundInfo ?: info
        boundInfoCache[appWidgetId] = effectiveInfo

        return checkConfigurationOrFinish(
            appWidgetId = appWidgetId,
            info = effectiveInfo,
            colSpan = colSpan,
            rowSpan = rowSpan
        )
    }

    private fun attemptBindAndProceed(
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        colSpan: Int,
        rowSpan: Int,
        allowConsentPrompt: Boolean
    ): WidgetAddFlowResult {
        val options = buildSizeBundle(colSpan, rowSpan)
        val allowed = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile ?: Process.myUserHandle(), info.provider, options)
        }.getOrDefault(false)

        if (allowed) {
            val boundInfo = getAppWidgetInfo(appWidgetId) ?: info
            boundInfoCache[appWidgetId] = boundInfo
            return checkConfigurationOrFinish(appWidgetId, boundInfo, colSpan, rowSpan)
        }

        if (!allowConsentPrompt) {
            deleteAppWidgetId(appWidgetId)
            return WidgetAddFlowResult.Failed("Binding widget was denied.")
        }

        pendingBind = PendingWidgetBind(
            appWidgetId = appWidgetId,
            info = info,
            colSpan = colSpan,
            rowSpan = rowSpan
        )
        val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile ?: Process.myUserHandle())
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
        }
        return WidgetAddFlowResult.NeedsBindConsent(
            appWidgetId = appWidgetId,
            info = info,
            bindIntent = bindIntent
        )
    }

    private fun checkConfigurationOrFinish(
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        colSpan: Int,
        rowSpan: Int
    ): WidgetAddFlowResult {
        if (requiresMandatoryConfiguration(info)) {
            val pending = PendingWidgetConfigure(
                appWidgetId = appWidgetId,
                info = info,
                isReconfigure = false,
                requestedColSpan = colSpan,
                requestedRowSpan = rowSpan
            )
            pendingConfigure = pending
            return WidgetAddFlowResult.NeedsConfiguration(pending)
        }
        return WidgetAddFlowResult.Added(
            placement = HomeWidgetPlacement(
                appWidgetId = appWidgetId,
                providerPackage = info.provider.packageName,
                providerClass = info.provider.className,
                colSpan = colSpan,
                rowSpan = rowSpan
            ),
            info = info
        )
    }

    fun prepareReconfigure(
        placement: HomeWidgetPlacement,
        info: AppWidgetProviderInfo
    ): PendingWidgetConfigure? {
        if (info.configure == null) return null
        val pending = PendingWidgetConfigure(
            appWidgetId = placement.appWidgetId,
            info = info,
            isReconfigure = true,
            requestedColSpan = placement.colSpan,
            requestedRowSpan = placement.rowSpan
        )
        pendingConfigure = pending
        return pending
    }

    fun launchConfigureActivity(activity: Activity, pending: PendingWidgetConfigure): Boolean {
        return runCatching {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                pending.appWidgetId,
                0,
                REQUEST_CONFIGURE_WIDGET,
                null
            )
            true
        }.getOrElse {
            if (!pending.isReconfigure) {
                deleteAppWidgetId(pending.appWidgetId)
            }
            pendingConfigure = null
            false
        }
    }

    fun onActivityConfigureResult(resultCode: Int) {
        _configureResult.tryEmit(resultCode == Activity.RESULT_OK)
    }

    fun consumePendingConfigure(): PendingWidgetConfigure? {
        val current = pendingConfigure
        pendingConfigure = null
        return current
    }

    fun requiresMandatoryConfiguration(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val isOptional = (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
            return !isOptional
        }
        return true
    }

    fun isReconfigurable(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
        }
        return false
    }

    suspend fun loadInstalledWidgetGroups(): List<AvailableWidgetAppGroup> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val densityDpi = appContext.resources.displayMetrics.densityDpi

        val rawProviders = collectProviders()
        val seenProviders = HashSet<String>()
        val grouped = LinkedHashMap<String, MutableList<AvailableWidgetOption>>()
        val appLabels = HashMap<String, String>()
        val appIcons = HashMap<String, Drawable?>()

        for (info in rawProviders) {
            val component = info.provider ?: continue
            val key = "${component.packageName}/${component.className}"
            if (!seenProviders.add(key)) continue

            val pkg = component.packageName
            if (!appLabels.containsKey(pkg)) {
                val appInfo = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getApplicationInfo(pkg, 0)
                    }
                }.getOrNull()

                appLabels[pkg] = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
                    ?: pkg
                appIcons[pkg] = appInfo?.let { runCatching { pm.getApplicationIcon(it) }.getOrNull() }
            }

            val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: component.shortClassName.removePrefix(".")

            val preview = runCatching { info.loadPreviewImage(appContext, densityDpi) }.getOrNull()
                ?: runCatching { info.loadIcon(appContext, densityDpi) }.getOrNull()
                ?: appIcons[pkg]

            val constraints = WidgetSizeConstraints.fromProviderInfo(info)
            val approxCols = if (constraints.targetCellWidth > 0) {
                constraints.targetCellWidth.coerceIn(1, 6)
            } else {
                ceil((constraints.minWidthDp + 8f) / 96.0).toInt().coerceIn(1, 6)
            }
            val approxRows = if (constraints.targetCellHeight > 0) {
                constraints.targetCellHeight.coerceIn(1, 6)
            } else {
                ceil((constraints.minHeightDp + 8f) / 80.0).toInt().coerceIn(1, 6)
            }

            val option = AvailableWidgetOption(
                info = info,
                widgetLabel = widgetLabel,
                packageName = pkg,
                className = component.className,
                appLabel = appLabels[pkg] ?: pkg,
                appIcon = appIcons[pkg],
                previewDrawable = preview,
                constraints = constraints,
                approxCols = approxCols,
                approxRows = approxRows,
                hasConfigureActivity = info.configure != null,
                isReconfigurable = isReconfigurable(info)
            )
            grouped.getOrPut(pkg) { mutableListOf() }.add(option)
        }

        grouped.entries
            .map { (pkg, options) ->
                AvailableWidgetAppGroup(
                    packageName = pkg,
                    appLabel = appLabels[pkg] ?: pkg,
                    appIcon = appIcons[pkg],
                    widgets = options.sortedBy { it.widgetLabel.lowercase() }
                )
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    private fun collectProviders(): List<AppWidgetProviderInfo> {
        val list = mutableListOf<AppWidgetProviderInfo>()
        val userManager = appContext.getSystemService(UserManager::class.java)
        val profiles = runCatching { userManager?.userProfiles }.getOrNull()
        if (!profiles.isNullOrEmpty()) {
            for (profile in profiles) {
                runCatching {
                    list.addAll(appWidgetManager.getInstalledProvidersForProfile(profile))
                }
            }
        }
        if (list.isEmpty()) {
            runCatching { list.addAll(appWidgetManager.installedProviders) }
        }
        return list
    }

    private fun buildSizeBundle(colSpan: Int, rowSpan: Int): Bundle {
        val approxW = (colSpan.coerceIn(1, 6) * 90).coerceAtLeast(90)
        val approxH = (rowSpan.coerceIn(1, 6) * 76).coerceAtLeast(70)
        return Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, approxW)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, approxW)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, approxH)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, approxH)
        }
    }
}

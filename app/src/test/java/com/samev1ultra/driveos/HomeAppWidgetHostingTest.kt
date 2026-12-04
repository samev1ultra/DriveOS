package com.samev1ultra.driveos

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.samev1ultra.driveos.core.theme.DriveOsTheme
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.EffectiveDisplayMode
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetHostView
import com.samev1ultra.driveos.core.widgets.HomeWidgetPlacement
import com.samev1ultra.driveos.core.widgets.WidgetAddFlowResult
import com.samev1ultra.driveos.ui.DriveOsMainViewModel
import com.samev1ultra.driveos.ui.components.HomeAppWidgetsArea
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.util.ReflectionHelpers

class TestMediaAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
                setTextViewText(android.R.id.text1, "DriveOS Media Widget")
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

class TestWeatherAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
                setTextViewText(android.R.id.text1, "Weather Widget 22°C")
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

class TestConfigClockAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
                setTextViewText(android.R.id.text1, "Trip Clock Configured")
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

@Implements(AppWidgetManager::class)
class TestAppWidgetManagerShadow {
    private val boundById = linkedMapOf<Int, AppWidgetProviderInfo>()
    private var globallyAllowed = true
    private val installedProvidersList = mutableListOf<AppWidgetProviderInfo>()

    @Implementation
    fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        user: android.os.UserHandle,
        provider: ComponentName,
        options: Bundle?
    ): Boolean {
        if (!globallyAllowed) return false
        val info = installedProvidersList.firstOrNull { it.provider == provider }
            ?: AppWidgetProviderInfo().apply { this.provider = provider }
        boundById[appWidgetId] = info
        return true
    }

    @Implementation
    fun getInstalledProvidersForProfile(user: android.os.UserHandle): List<AppWidgetProviderInfo> {
        return installedProvidersList
    }

    @Implementation
    fun getInstalledProviders(): List<AppWidgetProviderInfo> {
        return installedProvidersList
    }

    fun addInstalledProvidersForProfile(user: android.os.UserHandle, info: AppWidgetProviderInfo) {
        if (info !in installedProvidersList) {
            installedProvidersList.add(info)
        }
    }

    @Implementation
    fun getAppWidgetIds(provider: ComponentName): IntArray {
        return boundById.entries
            .filter { it.value.provider == provider }
            .map { it.key }
            .toIntArray()
    }

    @Implementation
    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return boundById[appWidgetId]
    }

    fun setTestAllowed(allowed: Boolean) {
        globallyAllowed = allowed
    }
}

@Implements(android.appwidget.AppWidgetHost::class)
class TestAppWidgetHostShadow {
    private var nextId = 1
    private val hostedIds = mutableSetOf<Int>()

    @Implementation
    protected fun allocateAppWidgetId(): Int {
        val id = nextId++
        hostedIds.add(id)
        return id
    }

    @Implementation
    protected fun deleteAppWidgetId(appWidgetId: Int) {
        hostedIds.remove(appWidgetId)
    }

    @Implementation
    protected fun getAppWidgetIds(): IntArray {
        return hostedIds.toIntArray()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    shadows = [TestAppWidgetManagerShadow::class, TestAppWidgetHostShadow::class]
)
class HomeAppWidgetHostingTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun buildProviderInfo(
        context: Context,
        providerClass: Class<out AppWidgetProvider>,
        minWidthDp: Int = 180,
        minHeightDp: Int = 90,
        resizeMode: Int = AppWidgetProviderInfo.RESIZE_BOTH,
        configureClass: ComponentName? = null
    ): AppWidgetProviderInfo {
        val component = ComponentName(context.packageName, providerClass.name)
        val activityInfo = ActivityInfo().apply {
            packageName = context.packageName
            name = providerClass.name
            applicationInfo = context.applicationInfo
            labelRes = 0
            nonLocalizedLabel = providerClass.simpleName
        }
        shadowOf(context.packageManager).addOrUpdateReceiver(activityInfo)
        return AppWidgetProviderInfo().apply {
            provider = component
            ReflectionHelpers.setField(this, "providerInfo", activityInfo)
            minWidth = minWidthDp
            minHeight = minHeightDp
            minResizeWidth = 110
            minResizeHeight = 60
            this.resizeMode = resizeMode
            configure = configureClass
            initialLayout = android.R.layout.simple_list_item_1
        }
    }

    private fun collectHostViews(root: View): List<DriveOsAppWidgetHostView> {
        val result = mutableListOf<DriveOsAppWidgetHostView>()
        if (root is DriveOsAppWidgetHostView) {
            result.add(root)
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                result.addAll(collectHostViews(root.getChildAt(i)))
            }
        }
        return result
    }

    private fun collectTexts(root: View): List<String> {
        val texts = mutableListOf<String>()
        if (root is TextView) {
            val txt = root.text?.toString().orEmpty()
            if (txt.isNotBlank()) texts.add(txt)
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                texts.addAll(collectTexts(root.getChildAt(i)))
            }
        }
        return texts
    }

    @Test
    fun `widgets render immediately with real RemoteViews across direct bind consent configure navigation and restart`() {
        val context = ApplicationProvider.getApplicationContext<DriveOsApplication>()
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val managerShadow = Shadow.extract<TestAppWidgetManagerShadow>(appWidgetManager)

        val controller = context.container.appWidgetController

        val mediaInfo = buildProviderInfo(
            context = context,
            providerClass = TestMediaAppWidgetProvider::class.java,
            minWidthDp = 180,
            minHeightDp = 90
        )
        val weatherInfo = buildProviderInfo(
            context = context,
            providerClass = TestWeatherAppWidgetProvider::class.java,
            minWidthDp = 180,
            minHeightDp = 90
        )
        val clockConfigInfo = buildProviderInfo(
            context = context,
            providerClass = TestConfigClockAppWidgetProvider::class.java,
            minWidthDp = 160,
            minHeightDp = 80,
            configureClass = ComponentName(context.packageName, "com.driveos.test.ClockConfigureActivity")
        )
        managerShadow.addInstalledProvidersForProfile(android.os.Process.myUserHandle(), mediaInfo)
        managerShadow.addInstalledProvidersForProfile(android.os.Process.myUserHandle(), weatherInfo)
        managerShadow.addInstalledProvidersForProfile(android.os.Process.myUserHandle(), clockConfigInfo)
        managerShadow.setTestAllowed(true)

        val viewModel = DriveOsMainViewModel(context, context.container)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            shadowOf(Looper.getMainLooper()).idle()
            viewModel.widgetCatalogLoaded.value
        }

        val toasts = mutableListOf<String>()
        val toastJob = CoroutineScope(Dispatchers.Unconfined).launch {
            viewModel.toastMessage.collect { toasts.add(it) }
        }

        var showHomeWidgets by mutableStateOf(true)

        try {
            composeRule.setContent {
                val settings by viewModel.settings.collectAsState()
                val availableGroups by viewModel.availableWidgetGroups.collectAsState()
                val resolvedInfos by viewModel.resolvedWidgetInfos.collectAsState()
                val catalogLoaded by viewModel.widgetCatalogLoaded.collectAsState()
                val loadingWidgets by viewModel.loadingWidgets.collectAsState()

                DriveOsTheme(
                    visualTheme = DriveOsVisualTheme.CLASSIC,
                    accentOverride = null,
                    effectiveDisplayMode = EffectiveDisplayMode.DARK
                ) {
                    if (showHomeWidgets) {
                        Box(modifier = Modifier.size(width = 960.dp, height = 600.dp)) {
                            HomeAppWidgetsArea(
                                settings = settings,
                                appWidgetController = viewModel.appWidgetController,
                                availableWidgetGroups = availableGroups,
                                resolvedWidgetInfos = resolvedInfos,
                                widgetCatalogLoaded = catalogLoaded,
                                isLoadingWidgets = loadingWidgets,
                                onRefreshAvailableWidgets = viewModel::refreshInstalledWidgets,
                                onAddWidgetPlacement = viewModel::addHomeWidgetPlacement,
                                onRemoveWidget = viewModel::removeHomeWidget,
                                onMoveWidget = viewModel::moveHomeWidget,
                                onReorderWidget = viewModel::reorderHomeWidget,
                                onResizeWidget = viewModel::resizeHomeWidget,
                                onShowMessage = viewModel::showWidgetToast
                            )
                        }
                    }
                }
            }

            // Starts empty with gesture-based long-press empty area
            composeRule.onNodeWithTag("empty_widgets_long_press_area").assertIsDisplayed()

            // 1. Direct bind + concurrent onForegroundResumed() race
            val mediaAdd = controller.beginAddWidget(mediaInfo, colSpan = 2, rowSpan = 2)
            assertTrue("Expected Added result, got $mediaAdd", mediaAdd is WidgetAddFlowResult.Added)
            val mediaPlacement = (mediaAdd as WidgetAddFlowResult.Added).placement

            viewModel.onForegroundResumed()
            viewModel.addHomeWidgetPlacement(mediaPlacement, mediaAdd.info)

            composeRule.waitUntil(timeoutMillis = 5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                viewModel.resolvedWidgetInfos.value.containsKey(mediaPlacement.appWidgetId) &&
                    toasts.contains("Widget added to Home")
            }
            TestMediaAppWidgetProvider().onUpdate(context, appWidgetManager, intArrayOf(mediaPlacement.appWidgetId))
            shadowOf(Looper.getMainLooper()).idle()

            composeRule.onNodeWithTag("hosted_widget_${mediaPlacement.appWidgetId}").assertIsDisplayed()
            val rootView = composeRule.activity.window.decorView
            composeRule.runOnIdle {
                shadowOf(Looper.getMainLooper()).idle()
                val hostViews = collectHostViews(rootView)
                assertEquals(1, hostViews.size)
                val hv = hostViews.first()
                assertTrue("HostView must be attached", hv.isAttachedToWindow)
                assertEquals(View.VISIBLE, hv.visibility)
                assertTrue("HostView width=${hv.width}, height=${hv.height}", hv.width > 0 && hv.height > 0)
            }

            // 2. Bind consent flow
            managerShadow.setTestAllowed(false)
            val weatherBind = controller.beginAddWidget(weatherInfo, colSpan = 2, rowSpan = 2)
            assertTrue("Expected NeedsBindConsent, got $weatherBind", weatherBind is WidgetAddFlowResult.NeedsBindConsent)
            val pendingBind = controller.consumePendingBind()
            assertNotNull(pendingBind)

            managerShadow.setTestAllowed(true)
            viewModel.onForegroundResumed()
            val afterBind = controller.continueAfterBindResult(
                granted = true,
                appWidgetId = pendingBind!!.appWidgetId,
                info = pendingBind.info,
                colSpan = pendingBind.colSpan,
                rowSpan = pendingBind.rowSpan
            )
            assertTrue("Expected Added after consent, got $afterBind", afterBind is WidgetAddFlowResult.Added)
            val weatherPlacement = (afterBind as WidgetAddFlowResult.Added).placement
            TestWeatherAppWidgetProvider().onUpdate(context, appWidgetManager, intArrayOf(weatherPlacement.appWidgetId))
            viewModel.addHomeWidgetPlacement(weatherPlacement, afterBind.info)

            composeRule.waitUntil(timeoutMillis = 5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                viewModel.resolvedWidgetInfos.value.containsKey(weatherPlacement.appWidgetId)
            }

            // 3. Mandatory configuration flow
            val configFlow = controller.beginAddWidget(clockConfigInfo, colSpan = 2, rowSpan = 2)
            assertTrue("Expected NeedsConfiguration, got $configFlow", configFlow is WidgetAddFlowResult.NeedsConfiguration)
            val configWidgetId = (configFlow as WidgetAddFlowResult.NeedsConfiguration).pending.appWidgetId
            TestConfigClockAppWidgetProvider().onUpdate(context, appWidgetManager, intArrayOf(configWidgetId))

            viewModel.onForegroundResumed()
            controller.onActivityConfigureResult(Activity.RESULT_OK)
            shadowOf(Looper.getMainLooper()).idle()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                viewModel.resolvedWidgetInfos.value.containsKey(configWidgetId)
            }
            composeRule.waitForIdle()
            shadowOf(Looper.getMainLooper()).idle()

            composeRule.onNodeWithTag("hosted_widget_${mediaPlacement.appWidgetId}").assertExists()
            composeRule.onNodeWithTag("hosted_widget_${weatherPlacement.appWidgetId}").assertExists()
            composeRule.onNodeWithTag("hosted_widget_$configWidgetId").assertExists()
            composeRule.onNodeWithTag("hosted_widget_$configWidgetId").assertIsDisplayed()

            composeRule.runOnIdle {
                shadowOf(Looper.getMainLooper()).idle()
                val hostViews = collectHostViews(rootView)
                assertEquals("Expected 3 live DriveOsAppWidgetHostViews", 3, hostViews.size)
                hostViews.forEach { hv ->
                    assertTrue(hv.isAttachedToWindow)
                    assertEquals(View.VISIBLE, hv.visibility)
                    assertTrue("Expected measured size > 0, got ${hv.width}x${hv.height}", hv.width > 0 && hv.height > 0)
                }
            }

            // 4. Navigation away and back
            showHomeWidgets = false
            composeRule.waitForIdle()
            assertEquals(0, collectHostViews(rootView).size)

            showHomeWidgets = true
            composeRule.waitForIdle()
            composeRule.runOnIdle {
                shadowOf(Looper.getMainLooper()).idle()
                val hostViews = collectHostViews(rootView)
                assertEquals("Expected all 3 widgets re-attached on return to Home", 3, hostViews.size)
            }

            // 5. Restart simulation
            val restartedVm = DriveOsMainViewModel(context, context.container)
            val restartSettingsJob = CoroutineScope(Dispatchers.Unconfined).launch {
                restartedVm.settings.collect {}
            }
            val restartWidgetInfosJob = CoroutineScope(Dispatchers.Unconfined).launch {
                restartedVm.resolvedWidgetInfos.collect {}
            }
            try {
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    shadowOf(Looper.getMainLooper()).idle()
                    restartedVm.widgetCatalogLoaded.value &&
                        restartedVm.resolvedWidgetInfos.value.size == 3
                }
                assertTrue(restartedVm.resolvedWidgetInfos.value.containsKey(mediaPlacement.appWidgetId))
                assertTrue(restartedVm.resolvedWidgetInfos.value.containsKey(weatherPlacement.appWidgetId))
                assertTrue(restartedVm.resolvedWidgetInfos.value.containsKey(configWidgetId))
            } finally {
                restartSettingsJob.cancel()
                restartWidgetInfosJob.cancel()
            }

            // Cleanup
            viewModel.removeHomeWidget(mediaPlacement.appWidgetId)
            viewModel.removeHomeWidget(weatherPlacement.appWidgetId)
            viewModel.removeHomeWidget(configWidgetId)
            composeRule.waitUntil(timeoutMillis = 5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                viewModel.settings.value.homeWidgets.isEmpty()
            }
        } finally {
            toastJob.cancel()
        }
    }

    @Test
    fun `unbound widget placement is pruned and host id released by reconcileStoredWidgets`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<DriveOsApplication>()
        val preferences = context.container.preferences

        val orphanPlacement = HomeWidgetPlacement(
            appWidgetId = 7,
            providerPackage = context.packageName,
            providerClass = "com.driveos.test.NonExistentWidgetProvider"
        )
        preferences.addHomeWidget(orphanPlacement)
        assertTrue(preferences.settingsFlow.first().homeWidgets.any { it.appWidgetId == 7 })

        val viewModel = DriveOsMainViewModel(context, context.container)
        val settingsJob = launch { viewModel.settings.collect {} }
        val infosJob = launch { viewModel.resolvedWidgetInfos.collect {} }

        try {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                viewModel.widgetCatalogLoaded.value &&
                    !viewModel.settings.value.homeWidgets.any { it.appWidgetId == 7 }
            }
            assertFalse(
                "Unbound widget ID 7 must be pruned from settings",
                viewModel.settings.value.homeWidgets.any { it.appWidgetId == 7 }
            )
            assertNull(
                "Unbound widget ID 7 must not be in resolved infos",
                viewModel.resolvedWidgetInfos.value[7]
            )
        } finally {
            settingsJob.cancel()
            infosJob.cancel()
            preferences.removeHomeWidget(7)
        }
    }
}

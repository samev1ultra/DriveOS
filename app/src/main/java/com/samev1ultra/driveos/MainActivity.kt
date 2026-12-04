package com.samev1ultra.driveos

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetController
import com.samev1ultra.driveos.ui.DriveOsApp
import com.samev1ultra.driveos.ui.DriveOsMainViewModel

class MainActivity : ComponentActivity() {

    private val mainViewModel: DriveOsMainViewModel by viewModels {
        val app = application as DriveOsApplication
        DriveOsMainViewModel.Factory(this, app.container)
    }

    private var isLauncherIntentSession by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        isLauncherIntentSession = intent?.hasCategory(Intent.CATEGORY_HOME) == true

        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val capabilities by mainViewModel.capabilities.collectAsStateWithLifecycle()
            val isLauncherMode = isLauncherIntentSession ||
                capabilities.isDefaultHomeLauncher ||
                settings.overrideCurrentLauncher

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(isLauncherMode) {
                applySystemBarMode(isLauncherMode)
            }

            DriveOsApp(
                mainViewModel = mainViewModel,
                isLauncherIntentSession = isLauncherIntentSession,
                onExitCompanionToStockLauncher = { moveTaskToBack(true) }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isLauncherIntentSession = intent.hasCategory(Intent.CATEGORY_HOME)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val isLauncher = isLauncherIntentSession ||
                mainViewModel.capabilities.value.isDefaultHomeLauncher ||
                mainViewModel.settings.value.overrideCurrentLauncher
            applySystemBarMode(isLauncher)
        }
    }

    private fun applySystemBarMode(isLauncherMode: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isLauncherMode) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onStart() {
        super.onStart()
        (application as DriveOsApplication).container.appWidgetController.startListening()
    }

    override fun onResume() {
        super.onResume()
        mainViewModel.onForegroundResumed()
    }

    override fun onPause() {
        super.onPause()
        mainViewModel.onBackgroundPaused()
    }

    override fun onStop() {
        super.onStop()
        (application as DriveOsApplication).container.appWidgetController.stopListening()
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult callback")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == DriveOsAppWidgetController.REQUEST_CONFIGURE_WIDGET) {
            (application as DriveOsApplication).container.appWidgetController
                .onActivityConfigureResult(resultCode)
        }
    }
}

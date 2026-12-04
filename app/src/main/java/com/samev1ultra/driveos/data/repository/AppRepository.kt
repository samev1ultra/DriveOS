package com.samev1ultra.driveos.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.samev1ultra.driveos.core.device.LocationDiagnosticsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class InstalledApp(
    val packageName: String,
    val label: String,
    val activityName: String,
    val isNavigationApp: Boolean = false
)

class AppRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private val knownNavigationPackages = setOf(
        LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE,
        "com.waze",
        "net.osmand",
        "net.osmand.plus",
        "com.sygic.aura",
        "com.here.app.maps",
        "com.tomtom.gplay.navapp",
        "com.tomtom.speedcams.android.map",
        "com.autonavi.minimap",
        "com.baidu.BaiduMap"
    )

    suspend fun loadLaunchableApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=test"))
        val geoPackages = runCatching {
            pm.queryIntentActivities(geoIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())

        val resolved = runCatching {
            pm.queryIntentActivities(launcherIntent, 0)
        }.getOrDefault(emptyList())

        val seenPackages = HashSet<String>()
        val launchable = resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName || !seenPackages.add(pkg)) return@mapNotNull null
                if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    activityName = info.activityInfo.name,
                    isNavigationApp = pkg in knownNavigationPackages || pkg in geoPackages
                )
            }
            .sortedBy { it.label.lowercase() }

        val validPackages = launchable.mapTo(HashSet()) { it.packageName }
        iconCache.keys.retainAll(validPackages)
        launchable
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache[packageName]?.let { return@withContext it }
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawableToBitmap(drawable)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache[packageName] = imageBitmap
            imageBitmap
        }.getOrNull()
    }

    fun isPackageLaunchable(packageName: String): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }

    fun launchApp(packageName: String): Result<Unit> {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: error("Application cannot be launched or is unavailable")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchGoogleMaps(
        query: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        zoomLevel: Float = 16f
    ): Result<Unit> {
        return runCatching {
            val gmapsPkg = LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE
            val pm = context.packageManager
            val uriString = buildMapsUri(query, latitude, longitude, zoomLevel)
            if (uriString != null) {
                val gmapsUriIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                    setPackage(gmapsPkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (gmapsUriIntent.resolveActivity(pm) != null) {
                    context.startActivity(gmapsUriIntent)
                    return@runCatching
                }
            }

            val directLaunch = pm.getLaunchIntentForPackage(gmapsPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (directLaunch != null) {
                context.startActivity(directLaunch)
                return@runCatching
            }

            if (uriString != null) {
                val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (genericIntent.resolveActivity(pm) != null) {
                    context.startActivity(genericIntent)
                    return@runCatching
                }
            }

            error("Google Maps is not installed on this headunit.")
        }
    }

    fun launchNavigationGeoUri(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<Unit> {
        return runCatching {
            val uriString = buildMapsUri(query, latitude, longitude, 16f)
                ?: "geo:0,0?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                error("No compatible navigation app installed")
            }
        }
    }

    fun openAppDetailsSettings(packageName: String): Result<Unit> {
        return runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.coerceIn(48, 192)
        val height = drawable.intrinsicHeight.coerceIn(48, 192)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        fun buildMapsUri(
            query: String?,
            latitude: Double?,
            longitude: Double?,
            zoomLevel: Float = 16f
        ): String? {
            val trimmedQuery = query?.trim().orEmpty()
            if (trimmedQuery.isNotEmpty()) {
                val baseLat = latitude ?: 0.0
                val baseLon = longitude ?: 0.0
                return String.format(
                    Locale.US,
                    "geo:%.6f,%.6f?q=%s",
                    baseLat,
                    baseLon,
                    java.net.URLEncoder.encode(trimmedQuery, "UTF-8")
                )
            }
            if (latitude != null && longitude != null) {
                return String.format(
                    Locale.US,
                    "geo:%.6f,%.6f?z=%d",
                    latitude,
                    longitude,
                    zoomLevel.roundToInt().coerceIn(3, 20)
                )
            }
            return null
        }
    }
}

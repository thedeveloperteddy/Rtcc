package com.example.data

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.TVAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CastDeckController(private val context: Context) {

    private val displayManager: DisplayManager? =
        context.getSystemService(DisplayManager::class.java)
    private val activityManager: ActivityManager? =
        context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val packageManager: PackageManager = context.packageManager

    fun registerDisplayListener(listener: DisplayManager.DisplayListener) {
        displayManager?.registerDisplayListener(listener, null)
    }

    fun unregisterDisplayListener(listener: DisplayManager.DisplayListener) {
        displayManager?.unregisterDisplayListener(listener)
    }

    fun getDisplays(): List<ExternalDisplayInfo> {
        val dm = displayManager ?: return emptyList()
        val presentationIds = dm
            .getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            .map { it.displayId }
            .toSet()

        return dm.displays
            .map { display ->
                val (width, height) = resolveDisplaySize(display)
                ExternalDisplayInfo(
                    displayId = display.displayId,
                    name = display.name?.takeIf { it.isNotBlank() }
                        ?: if (display.displayId == Display.DEFAULT_DISPLAY) "Phone Screen" else "Display ${display.displayId}",
                    width = width,
                    height = height,
                    refreshRate = display.refreshRate,
                    rotation = display.rotation,
                    isPresentation = display.displayId in presentationIds ||
                        display.displayId != Display.DEFAULT_DISPLAY
                )
            }
            .sortedBy { if (it.isDefaultDisplay) 1 else 0 }
    }

    @Suppress("DEPRECATION")
    private fun resolveDisplaySize(display: Display): Pair<Int, Int> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val displayContext = context.createDisplayContext(display)
                val wm = displayContext.getSystemService(WindowManager::class.java)
                val bounds = wm?.maximumWindowMetrics?.bounds
                if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                    bounds.width() to bounds.height()
                } else {
                    1920 to 1080
                }
            } else {
                val metrics = DisplayMetrics()
                display.getRealMetrics(metrics)
                if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
                    metrics.widthPixels to metrics.heightPixels
                } else {
                    1920 to 1080
                }
            }
        } catch (_: Exception) {
            1920 to 1080
        }
    }

    fun getPermissionStatus(): PermissionStatus {
        val enabled = TVAccessibilityService.isServiceEnabled(context)
        val connected = TVAccessibilityService.getInstance() != null
        val overlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
        return PermissionStatus(
            accessibilityEnabled = enabled,
            accessibilityConnected = connected,
            overlayGranted = overlay
        )
    }

    fun getMemoryStats(): MemoryStats {
        val am = activityManager ?: return MemoryStats()
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val mb = 1024L * 1024L
        return MemoryStats(
            totalMb = info.totalMem / mb,
            availableMb = info.availMem / mb,
            isLowMemory = info.lowMemory
        )
    }

    suspend fun loadInstalledApps(): List<LaunchableApp> = withContext(Dispatchers.IO) {
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launchIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launchIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val selfPackage = context.packageName
        resolved
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null

                val appInfo = activityInfo.applicationInfo
                val isSystem = appInfo != null &&
                    ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) &&
                    ((appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0)

                val label = try {
                    info.loadLabel(packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                } catch (_: Exception) {
                    pkg
                }

                val iconBitmap = try {
                    drawableToBitmap(info.loadIcon(packageManager), 112)
                } catch (_: Exception) {
                    null
                }

                LaunchableApp(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = label,
                    iconBitmap = iconBitmap,
                    isSystemApp = isSystem
                )
            }
            .distinctBy { "${it.packageName}/${it.activityName}" }
            .sortedWith(compareBy({ it.isSystemApp }, { it.label.lowercase() }))
    }

    private fun drawableToBitmap(drawable: Drawable?, sizePx: Int): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        return try {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    suspend fun cleanBackgroundApps(excludePackages: Set<String> = emptySet()): CleanupResult =
        withContext(Dispatchers.IO) {
            val am = activityManager ?: return@withContext CleanupResult(0, 0L)
            val before = getMemoryStats().availableMb
            val selfPackage = context.packageName
            val skip = excludePackages + selfPackage + setOf(
                "com.android.systemui",
                "com.android.settings",
                "android"
            )

            val candidates = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getInstalledApplications(0)
                }
            } catch (_: Exception) {
                emptyList()
            }

            var targeted = 0
            for (app in candidates) {
                val pkg = app.packageName ?: continue
                if (pkg in skip) continue
                val isPersistent = (app.flags and ApplicationInfo.FLAG_PERSISTENT) != 0
                if (isPersistent) continue
                try {
                    am.killBackgroundProcesses(pkg)
                    targeted++
                } catch (_: Exception) {
                    // Skip protected packages silently
                }
            }

            val after = getMemoryStats().availableMb
            val freed = (after - before).coerceAtLeast(0L)
            CleanupResult(packagesTargeted = targeted, freedMb = freed)
        }

    fun launchAppOnDisplay(app: LaunchableApp, displayId: Int): Result<String> {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (displayId != Display.DEFAULT_DISPLAY) {
                    addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && displayId != Display.DEFAULT_DISPLAY) {
                val options = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
                context.startActivity(intent, options.toBundle())
                Result.success("Launched ${app.label} on Display #$displayId")
            } else {
                context.startActivity(intent)
                Result.success("Launched ${app.label}")
            }
        } catch (e: Exception) {
            Result.failure(Exception("Could not launch ${app.label}: ${e.localizedMessage ?: "restricted"}"))
        }
    }

    fun openMiracastSettings(): Boolean {
        val candidates = listOf(
            Intent("android.settings.CAST_SETTINGS"),
            Intent("android.settings.WIFI_DISPLAY_SETTINGS"),
            Intent().setComponent(
                ComponentName(
                    "com.android.settings",
                    "com.android.settings.Settings\$WifiDisplaySettingsActivity"
                )
            ),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(packageManager) != null) {
                    context.startActivity(intent)
                    return true
                }
            } catch (_: Exception) {
                // Try next fallback
            }
        }
        return false
    }

    fun openAccessibilitySettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openOverlaySettings(): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    // Trackpad & Accessibility Service dispatches
    fun dispatchClick(displayId: Int, x: Float, y: Float): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.performClickOnDisplay(displayId, x, y)
    }

    fun dispatchSwipe(
        displayId: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 220L
    ): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.performSwipeOnDisplay(displayId, startX, startY, endX, endY, durationMs)
    }

    fun dispatchLongPressDrag(
        displayId: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.performLongPressDragOnDisplay(
            displayId,
            startX,
            startY,
            endX,
            endY,
            400L,
            350L
        )
    }

    fun sendText(displayId: Int, text: String): Boolean {
        val service = TVAccessibilityService.getInstance()
        if (service == null) {
            copyToClipboard(text)
            return false
        }
        return service.injectTextToFocusedNode(displayId, text)
    }

    fun sendBackspace(displayId: Int): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.sendBackspaceOnDisplay(displayId)
    }

    fun sendEnter(displayId: Int): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.sendEnterOnDisplay(displayId)
    }

    fun sendBack(): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.performBackAction()
    }

    fun sendHome(): Boolean {
        val service = TVAccessibilityService.getInstance() ?: return false
        return service.performHomeAction()
    }

    private fun copyToClipboard(text: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("CastDeck Input", text))
        } catch (_: Exception) {
        }
    }
}

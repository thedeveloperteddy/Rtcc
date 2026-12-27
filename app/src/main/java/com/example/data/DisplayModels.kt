package com.example.data

import android.graphics.Bitmap
import android.view.Display

enum class CastDeckTab {
    DECK,
    APPS,
    TRACKPAD
}

enum class TrackpadMode {
    CURSOR,
    SCROLL,
    DRAG
}

data class ExternalDisplayInfo(
    val displayId: Int,
    val name: String,
    val width: Int,
    val height: Int,
    val refreshRate: Float,
    val rotation: Int,
    val isPresentation: Boolean
) {
    val isDefaultDisplay: Boolean
        get() = displayId == Display.DEFAULT_DISPLAY

    val resolutionLabel: String
        get() = "$width × $height"

    val refreshLabel: String
        get() = "${refreshRate.toInt()} Hz"
}

data class LaunchableApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val iconBitmap: Bitmap?,
    val isSystemApp: Boolean
)

data class PermissionStatus(
    val accessibilityEnabled: Boolean = false,
    val accessibilityConnected: Boolean = false,
    val overlayGranted: Boolean = false
)

data class MemoryStats(
    val totalMb: Long = 0L,
    val availableMb: Long = 0L,
    val isLowMemory: Boolean = false
) {
    val usedMb: Long
        get() = (totalMb - availableMb).coerceAtLeast(0L)

    val usedFraction: Float
        get() = if (totalMb > 0L) (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f) else 0f
}

data class CleanupResult(
    val packagesTargeted: Int,
    val freedMb: Long
)

data class CastDeckUiState(
    val selectedTab: CastDeckTab = CastDeckTab.DECK,
    val displays: List<ExternalDisplayInfo> = emptyList(),
    val selectedDisplayId: Int? = null,
    val permissions: PermissionStatus = PermissionStatus(),
    val memoryStats: MemoryStats = MemoryStats(),
    val lastCleanup: CleanupResult? = null,
    val isCleaning: Boolean = false,
    val apps: List<LaunchableApp> = emptyList(),
    val isLoadingApps: Boolean = false,
    val appSearchQuery: String = "",
    val showSystemApps: Boolean = false,
    val cleanBeforeLaunch: Boolean = true,
    val trackpadMode: TrackpadMode = TrackpadMode.CURSOR,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val sensitivity: Float = 1.35f,
    val isTrackpadFullscreen: Boolean = false,
    val isKeyboardPanelOpen: Boolean = false,
    val typedText: String = "",
    val statusMessage: String? = null
) {
    val externalDisplays: List<ExternalDisplayInfo>
        get() = displays.filter { !it.isDefaultDisplay }

    val hasExternalDisplay: Boolean
        get() = externalDisplays.isNotEmpty()

    val activeTargetDisplay: ExternalDisplayInfo?
        get() = displays.firstOrNull { it.displayId == selectedDisplayId }
            ?: externalDisplays.firstOrNull()
            ?: displays.firstOrNull()

    val filteredApps: List<LaunchableApp>
        get() {
            val query = appSearchQuery.trim()
            return apps.filter { app ->
                val matchesType = showSystemApps || !app.isSystemApp
                val matchesQuery = query.isEmpty() ||
                    app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
                matchesType && matchesQuery
            }
        }
}

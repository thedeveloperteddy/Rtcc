package com.example.ui

import android.app.Application
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TVAccessibilityService
import com.example.data.CastDeckController
import com.example.data.CastDeckTab
import com.example.data.CastDeckUiState
import com.example.data.LaunchableApp
import com.example.data.TrackpadMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CastDeckViewModel(application: Application) : AndroidViewModel(application) {

    private val controller = CastDeckController(application.applicationContext)

    private val _uiState = MutableStateFlow(CastDeckUiState())
    val uiState: StateFlow<CastDeckUiState> = _uiState.asStateFlow()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshEnvironment(autoSelectDisplay = displayId)
        override fun onDisplayRemoved(displayId: Int) = refreshEnvironment()
        override fun onDisplayChanged(displayId: Int) = refreshEnvironment()
    }

    private val serviceStateListener = TVAccessibilityService.ServiceStateListener {
        refreshPermissions()
    }

    init {
        controller.registerDisplayListener(displayListener)
        TVAccessibilityService.setStateListener(serviceStateListener)
        refreshEnvironment()
        loadApps()
    }

    override fun onCleared() {
        super.onCleared()
        controller.unregisterDisplayListener(displayListener)
        TVAccessibilityService.setStateListener(null)
    }

    fun selectTab(tab: CastDeckTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                isTrackpadFullscreen = if (tab != CastDeckTab.TRACKPAD) false else it.isTrackpadFullscreen
            )
        }
    }

    fun refreshAll() {
        refreshEnvironment()
        loadApps()
    }

    fun refreshEnvironment(autoSelectDisplay: Int? = null) {
        val displays = controller.getDisplays()
        val permissions = controller.getPermissionStatus()
        val memory = controller.getMemoryStats()

        _uiState.update { state ->
            val preferredId = when {
                autoSelectDisplay != null && autoSelectDisplay != Display.DEFAULT_DISPLAY &&
                    displays.any { it.displayId == autoSelectDisplay } -> autoSelectDisplay
                state.selectedDisplayId != null && displays.any { it.displayId == state.selectedDisplayId } ->
                    state.selectedDisplayId
                else -> displays.firstOrNull { !it.isDefaultDisplay }?.displayId
                    ?: displays.firstOrNull()?.displayId
            }
            state.copy(
                displays = displays,
                selectedDisplayId = preferredId,
                permissions = permissions,
                memoryStats = memory
            )
        }
    }

    fun refreshPermissions() {
        val permissions = controller.getPermissionStatus()
        _uiState.update { it.copy(permissions = permissions) }
    }

    fun selectDisplay(displayId: Int) {
        _uiState.update { it.copy(selectedDisplayId = displayId) }
    }

    fun loadApps() {
        if (_uiState.value.isLoadingApps) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val loaded = controller.loadInstalledApps()
            _uiState.update { it.copy(apps = loaded, isLoadingApps = false) }
        }
    }

    fun updateAppSearchQuery(query: String) {
        _uiState.update { it.copy(appSearchQuery = query) }
    }

    fun toggleShowSystemApps(showSystem: Boolean) {
        _uiState.update { it.copy(showSystemApps = showSystem) }
    }

    fun toggleCleanBeforeLaunch(enabled: Boolean) {
        _uiState.update { it.copy(cleanBeforeLaunch = enabled) }
    }

    fun openMiracastSettings() {
        val opened = controller.openMiracastSettings()
        if (!opened) {
            emitStatus("Unable to open wireless display settings on this device")
        }
    }

    fun openAccessibilitySettings() {
        val opened = controller.openAccessibilitySettings()
        if (!opened) {
            emitStatus("Unable to open Accessibility settings")
        }
    }

    fun openOverlaySettings() {
        val opened = controller.openOverlaySettings()
        if (!opened) {
            emitStatus("Unable to open Overlay permission settings")
        }
    }

    fun cleanBackgroundApps() {
        if (_uiState.value.isCleaning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCleaning = true) }
            val result = controller.cleanBackgroundApps()
            val memory = controller.getMemoryStats()
            _uiState.update {
                it.copy(
                    isCleaning = false,
                    lastCleanup = result,
                    memoryStats = memory,
                    statusMessage = if (result.freedMb > 0L) {
                        "Cleared ${result.packagesTargeted} background apps · Freed ${result.freedMb} MB"
                    } else {
                        "Signaled ${result.packagesTargeted} background apps to stop"
                    }
                )
            }
        }
    }

    fun launchApp(app: LaunchableApp) {
        viewModelScope.launch {
            val targetId = _uiState.value.activeTargetDisplay?.displayId ?: Display.DEFAULT_DISPLAY
            if (_uiState.value.cleanBeforeLaunch) {
                _uiState.update { it.copy(isCleaning = true) }
                val cleanup = controller.cleanBackgroundApps(excludePackages = setOf(app.packageName))
                _uiState.update {
                    it.copy(
                        isCleaning = false,
                        lastCleanup = cleanup,
                        memoryStats = controller.getMemoryStats()
                    )
                }
            }

            val result = controller.launchAppOnDisplay(app, targetId)
            result.onSuccess { msg ->
                emitStatus(msg)
                if (targetId != Display.DEFAULT_DISPLAY) {
                    _uiState.update { it.copy(selectedTab = CastDeckTab.TRACKPAD) }
                }
            }.onFailure { err ->
                emitStatus(err.message ?: "Failed to launch ${app.label}")
            }
        }
    }

    // Trackpad Controls
    fun setTrackpadMode(mode: TrackpadMode) {
        _uiState.update { it.copy(trackpadMode = mode) }
    }

    fun setSensitivity(value: Float) {
        _uiState.update { it.copy(sensitivity = value.coerceIn(0.5f, 2.5f)) }
    }

    fun setTrackpadFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isTrackpadFullscreen = fullscreen) }
    }

    fun setKeyboardPanelOpen(open: Boolean) {
        _uiState.update { it.copy(isKeyboardPanelOpen = open) }
    }

    fun updateTypedText(text: String) {
        _uiState.update { it.copy(typedText = text) }
    }

    fun moveCursorBy(dxFraction: Float, dyFraction: Float) {
        _uiState.update { state ->
            val factor = state.sensitivity
            state.copy(
                cursorX = (state.cursorX + dxFraction * factor).coerceIn(0.01f, 0.99f),
                cursorY = (state.cursorY + dyFraction * factor).coerceIn(0.01f, 0.99f)
            )
        }
    }

    private fun targetDisplayAndCoords(): Triple<Int, Float, Float> {
        val display = _uiState.value.activeTargetDisplay
        val id = display?.displayId ?: Display.DEFAULT_DISPLAY
        val width = (display?.width ?: 1920).coerceAtLeast(1)
        val height = (display?.height ?: 1080).coerceAtLeast(1)
        val x = _uiState.value.cursorX * width
        val y = _uiState.value.cursorY * height
        return Triple(id, x, y)
    }

    fun performTap() {
        val (displayId, x, y) = targetDisplayAndCoords()
        val ok = controller.dispatchClick(displayId, x, y)
        if (!ok) {
            emitStatus("Enable CastDeck Accessibility Service to tap the display")
        }
    }

    fun performScrollDelta(dxFraction: Float, dyFraction: Float) {
        val display = _uiState.value.activeTargetDisplay
        val displayId = display?.displayId ?: Display.DEFAULT_DISPLAY
        val width = (display?.width ?: 1920).toFloat()
        val height = (display?.height ?: 1080).toFloat()

        val startX = (_uiState.value.cursorX * width).coerceIn(40f, (width - 40f).coerceAtLeast(40f))
        val startY = (_uiState.value.cursorY * height).coerceIn(40f, (height - 40f).coerceAtLeast(40f))
        val scale = _uiState.value.sensitivity
        val endX = (startX + dxFraction * width * scale).coerceIn(20f, (width - 20f).coerceAtLeast(20f))
        val endY = (startY + dyFraction * height * scale).coerceIn(20f, (height - 20f).coerceAtLeast(20f))

        controller.dispatchSwipe(displayId, startX, startY, endX, endY, 160L)
    }

    fun performDirectionalScroll(scrollUp: Boolean) {
        val display = _uiState.value.activeTargetDisplay
        val displayId = display?.displayId ?: Display.DEFAULT_DISPLAY
        val width = (display?.width ?: 1920).toFloat()
        val height = (display?.height ?: 1080).toFloat()
        val cx = width * 0.5f
        val startY = if (scrollUp) height * 0.32f else height * 0.68f
        val endY = if (scrollUp) height * 0.68f else height * 0.32f
        val ok = controller.dispatchSwipe(displayId, cx, startY, cx, endY, 260L)
        if (!ok) {
            emitStatus("Enable CastDeck Accessibility Service to scroll")
        }
    }

    fun performDrag(startNormX: Float, startNormY: Float, endNormX: Float, endNormY: Float) {
        val display = _uiState.value.activeTargetDisplay
        val displayId = display?.displayId ?: Display.DEFAULT_DISPLAY
        val width = (display?.width ?: 1920).toFloat()
        val height = (display?.height ?: 1080).toFloat()
        val ok = controller.dispatchLongPressDrag(
            displayId = displayId,
            startX = startNormX * width,
            startY = startNormY * height,
            endX = endNormX * width,
            endY = endNormY * height
        )
        if (!ok) {
            emitStatus("Enable CastDeck Accessibility Service to drag")
        }
    }

    fun performHoldAtCursor() {
        val (displayId, x, y) = targetDisplayAndCoords()
        val ok = controller.dispatchLongPressDrag(displayId, x, y, x + 2f, y + 2f)
        if (!ok) {
            emitStatus("Enable CastDeck Accessibility Service for long-press")
        }
    }

    fun sendTypedText() {
        val text = _uiState.value.typedText
        if (text.isEmpty()) return
        val displayId = _uiState.value.activeTargetDisplay?.displayId ?: Display.DEFAULT_DISPLAY
        val ok = controller.sendText(displayId, text)
        if (ok) {
            emitStatus("Sent text to Display #$displayId")
            _uiState.update { it.copy(typedText = "") }
        } else {
            emitStatus("Text copied to clipboard (enable Accessibility or focus an input field)")
        }
    }

    fun sendBackspace() {
        val displayId = _uiState.value.activeTargetDisplay?.displayId ?: Display.DEFAULT_DISPLAY
        val ok = controller.sendBackspace(displayId)
        if (!ok) {
            emitStatus("No active text input or Accessibility Service disabled")
        }
    }

    fun sendEnter() {
        val displayId = _uiState.value.activeTargetDisplay?.displayId ?: Display.DEFAULT_DISPLAY
        val ok = controller.sendEnter(displayId)
        if (!ok) {
            emitStatus("No active text input or Accessibility Service disabled")
        }
    }

    fun sendBack() {
        val ok = controller.sendBack()
        if (!ok) {
            emitStatus("Enable CastDeck Accessibility Service to send Back")
        }
    }

    fun sendHome() {
        val ok = controller.sendHome()
        if (!ok) {
            emitStatus("Enable CastDeck Accessibility Service to send Home")
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun emitStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }
}

package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CastDeckTab
import com.example.ui.theme.DeckSurfaceBorder
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalCyanContainer

@Composable
fun CastDeckApp(viewModel: CastDeckViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp
        val showChrome = !uiState.isTrackpadFullscreen

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            bottomBar = {
                if (!useRail && showChrome) {
                    CastDeckNavigationBar(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && showChrome) {
                    CastDeckNavigationRail(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                    Spacer(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(DeckSurfaceBorder)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (uiState.selectedTab) {
                        CastDeckTab.DECK -> DeckScreen(
                            uiState = uiState,
                            onConnectMiracast = viewModel::openMiracastSettings,
                            onEnableAccessibility = viewModel::openAccessibilitySettings,
                            onGrantOverlay = viewModel::openOverlaySettings,
                            onCleanBackground = viewModel::cleanBackgroundApps,
                            onSelectDisplay = viewModel::selectDisplay,
                            onOpenApps = { viewModel.selectTab(CastDeckTab.APPS) },
                            onOpenTrackpad = { viewModel.selectTab(CastDeckTab.TRACKPAD) },
                            onRefresh = viewModel::refreshAll
                        )

                        CastDeckTab.APPS -> AppsLauncherScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateAppSearchQuery,
                            onToggleShowSystem = viewModel::toggleShowSystemApps,
                            onToggleCleanBeforeLaunch = viewModel::toggleCleanBeforeLaunch,
                            onSelectDisplay = viewModel::selectDisplay,
                            onLaunchApp = viewModel::launchApp
                        )

                        CastDeckTab.TRACKPAD -> TrackpadScreen(
                            uiState = uiState,
                            onModeChange = viewModel::setTrackpadMode,
                            onSensitivityChange = viewModel::setSensitivity,
                            onToggleFullscreen = viewModel::setTrackpadFullscreen,
                            onToggleKeyboard = viewModel::setKeyboardPanelOpen,
                            onMoveCursor = viewModel::moveCursorBy,
                            onTap = viewModel::performTap,
                            onScrollDelta = viewModel::performScrollDelta,
                            onDirectionalScroll = viewModel::performDirectionalScroll,
                            onDragGesture = viewModel::performDrag,
                            onHoldAtCursor = viewModel::performHoldAtCursor,
                            onTypedTextChange = viewModel::updateTypedText,
                            onSendText = viewModel::sendTypedText,
                            onBackspace = viewModel::sendBackspace,
                            onEnter = viewModel::sendEnter,
                            onBack = viewModel::sendBack,
                            onHome = viewModel::sendHome,
                            onEnableAccessibility = viewModel::openAccessibilitySettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CastDeckNavigationBar(
    selectedTab: CastDeckTab,
    onSelectTab: (CastDeckTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        CastDeckTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val label = stringResource(tabLabelRes(tab))
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tabSelectedIcon(tab) else tabUnselectedIcon(tab),
                        contentDescription = label
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SignalCyan,
                    selectedTextColor = SignalCyan,
                    indicatorColor = SignalCyanContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun CastDeckNavigationRail(
    selectedTab: CastDeckTab,
    onSelectTab: (CastDeckTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        CastDeckTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val label = stringResource(tabLabelRes(tab))
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tabSelectedIcon(tab) else tabUnselectedIcon(tab),
                        contentDescription = label
                    )
                },
                label = { Text(text = label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = SignalCyan,
                    selectedTextColor = SignalCyan,
                    indicatorColor = SignalCyanContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
            )
        }
    }
}

private fun tabLabelRes(tab: CastDeckTab): Int = when (tab) {
    CastDeckTab.DECK -> R.string.nav_deck
    CastDeckTab.APPS -> R.string.nav_apps
    CastDeckTab.TRACKPAD -> R.string.nav_trackpad
}

private fun tabSelectedIcon(tab: CastDeckTab) = when (tab) {
    CastDeckTab.DECK -> Icons.Rounded.CastConnected
    CastDeckTab.APPS -> Icons.Rounded.Apps
    CastDeckTab.TRACKPAD -> Icons.Rounded.TouchApp
}

private fun tabUnselectedIcon(tab: CastDeckTab) = when (tab) {
    CastDeckTab.DECK -> Icons.Outlined.Cast
    CastDeckTab.APPS -> Icons.Outlined.Apps
    CastDeckTab.TRACKPAD -> Icons.Outlined.TouchApp
}

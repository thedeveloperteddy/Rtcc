package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CastDeckUiState
import com.example.data.TrackpadMode
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.DeckSurfaceBorder
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalCyanContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlin.math.hypot

@Composable
fun TrackpadScreen(
    uiState: CastDeckUiState,
    onModeChange: (TrackpadMode) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleKeyboard: (Boolean) -> Unit,
    onMoveCursor: (Float, Float) -> Unit,
    onTap: () -> Unit,
    onScrollDelta: (Float, Float) -> Unit,
    onDirectionalScroll: (Boolean) -> Unit,
    onDragGesture: (Float, Float, Float, Float) -> Unit,
    onHoldAtCursor: () -> Unit,
    onTypedTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onEnableAccessibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showSensitivitySlider by remember { mutableStateOf(false) }

    if (uiState.isTrackpadFullscreen) {
        BackHandler { onToggleFullscreen(false) }
    }

    val activeDisplay = uiState.activeTargetDisplay
    val displayWidth = (activeDisplay?.width ?: 1920).coerceAtLeast(1)
    val displayHeight = (activeDisplay?.height ?: 1080).coerceAtLeast(1)
    val pxX = (uiState.cursorX * displayWidth).toInt()
    val pxY = (uiState.cursorY * displayHeight).toInt()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = if (uiState.isTrackpadFullscreen) 8.dp else 14.dp,
                vertical = if (uiState.isTrackpadFullscreen) 6.dp else 10.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top control strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, DeckSurfaceBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (activeDisplay != null && !activeDisplay.isDefaultDisplay) ConnectedEmerald else SignalCyan,
                                CircleShape
                            )
                    )
                    Text(
                        text = activeDisplay?.let { "${it.name} · #${it.displayId}" } ?: "Display Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$pxX,$pxY",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalCyan
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showSensitivitySlider) SignalCyanContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (showSensitivitySlider) SignalCyan else DeckSurfaceBorder)
            ) {
                IconButton(
                    onClick = { showSensitivitySlider = !showSensitivitySlider },
                    modifier = Modifier.testTag("trackpad_sensitivity_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.trackpad_sensitivity),
                        tint = if (showSensitivitySlider) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (uiState.isTrackpadFullscreen) SignalCyanContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (uiState.isTrackpadFullscreen) SignalCyan else DeckSurfaceBorder)
            ) {
                IconButton(
                    onClick = { onToggleFullscreen(!uiState.isTrackpadFullscreen) },
                    modifier = Modifier.testTag("trackpad_fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isTrackpadFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(
                            if (uiState.isTrackpadFullscreen) R.string.trackpad_fullscreen_exit else R.string.trackpad_fullscreen_enter
                        ),
                        tint = if (uiState.isTrackpadFullscreen) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Accessibility warning banner if service is not enabled
        AnimatedVisibility(
            visible = !uiState.permissions.accessibilityEnabled && !uiState.isTrackpadFullscreen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarningAmberContainer,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.trackpad_service_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    TextButton(
                        onClick = onEnableAccessibility,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("trackpad_enable_service_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_enable),
                            color = WarningAmber
                        )
                    }
                }
            }
        }

        // Sensitivity slider dropdown
        AnimatedVisibility(
            visible = showSensitivitySlider,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, DeckSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.trackpad_sensitivity),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = uiState.sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = SignalCyan,
                            activeTrackColor = SignalCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trackpad_sensitivity_slider")
                    )
                    Text(
                        text = String.format("%.1fx", uiState.sensitivity),
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalCyan
                    )
                }
            }
        }

        // Precision Trackpad Surface
        TrackpadSurface(
            mode = uiState.trackpadMode,
            cursorX = uiState.cursorX,
            cursorY = uiState.cursorY,
            onMoveCursor = onMoveCursor,
            onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTap()
            },
            onScrollDelta = onScrollDelta,
            onDragGesture = { sx, sy, ex, ey ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDragGesture(sx, sy, ex, ey)
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("trackpad_touch_surface")
        )

        // Mode & quick mouse action bar (hidden only if keyboard expanded in fullscreen)
        if (!uiState.isTrackpadFullscreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModePillButton(
                    label = stringResource(R.string.trackpad_mode_cursor),
                    icon = Icons.Rounded.Mouse,
                    selected = uiState.trackpadMode == TrackpadMode.CURSOR,
                    onClick = { onModeChange(TrackpadMode.CURSOR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_mode_cursor")
                )
                ModePillButton(
                    label = stringResource(R.string.trackpad_mode_scroll),
                    icon = Icons.Rounded.SwipeVertical,
                    selected = uiState.trackpadMode == TrackpadMode.SCROLL,
                    onClick = { onModeChange(TrackpadMode.SCROLL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_mode_scroll")
                )
                ModePillButton(
                    label = stringResource(R.string.trackpad_mode_drag),
                    icon = Icons.Rounded.PanTool,
                    selected = uiState.trackpadMode == TrackpadMode.DRAG,
                    onClick = { onModeChange(TrackpadMode.DRAG) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_mode_drag")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickRemoteKey(
                    label = stringResource(R.string.trackpad_click),
                    icon = Icons.Rounded.TouchApp,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTap()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_left_click_button")
                )
                QuickRemoteKey(
                    label = stringResource(R.string.trackpad_hold_drag),
                    icon = Icons.Rounded.PanTool,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onHoldAtCursor()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_hold_button")
                )
                QuickRemoteKey(
                    label = stringResource(R.string.trackpad_scroll_up),
                    icon = Icons.Rounded.ArrowUpward,
                    onClick = { onDirectionalScroll(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_scroll_up_button")
                )
                QuickRemoteKey(
                    label = stringResource(R.string.trackpad_scroll_down),
                    icon = Icons.Rounded.ArrowDownward,
                    onClick = { onDirectionalScroll(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_scroll_down_button")
                )
            }
        }

        // Collapsible Keyboard Text Sender Panel
        AnimatedVisibility(
            visible = uiState.isKeyboardPanelOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.typedText,
                            onValueChange = onTypedTextChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.trackpad_input_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSendText() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SignalCyan,
                                unfocusedBorderColor = DeckSurfaceBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trackpad_text_input")
                        )

                        Button(
                            onClick = onSendText,
                            enabled = uiState.typedText.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalCyan,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("trackpad_send_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.trackpad_send),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickRemoteKey(
                            label = stringResource(R.string.trackpad_backspace),
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            onClick = onBackspace,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trackpad_backspace_button")
                        )
                        QuickRemoteKey(
                            label = stringResource(R.string.trackpad_enter),
                            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            onClick = onEnter,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trackpad_keyboard_enter_button")
                        )
                    }
                }
            }
        }

        // Bottom hardware navigation strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, DeckSurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavStripButton(
                    label = stringResource(R.string.trackpad_back),
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    active = false,
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_nav_back")
                )
                NavStripButton(
                    label = stringResource(R.string.trackpad_home),
                    icon = Icons.Rounded.Home,
                    active = false,
                    onClick = onHome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_nav_home")
                )
                NavStripButton(
                    label = stringResource(R.string.trackpad_keyboard),
                    icon = Icons.Rounded.Keyboard,
                    active = uiState.isKeyboardPanelOpen,
                    onClick = { onToggleKeyboard(!uiState.isKeyboardPanelOpen) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_nav_keyboard")
                )
                NavStripButton(
                    label = stringResource(R.string.trackpad_enter),
                    icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    active = false,
                    onClick = onEnter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trackpad_nav_enter")
                )
            }
        }
    }
}

@Composable
private fun TrackpadSurface(
    mode: TrackpadMode,
    cursorX: Float,
    cursorY: Float,
    onMoveCursor: (Float, Float) -> Unit,
    onTap: () -> Unit,
    onScrollDelta: (Float, Float) -> Unit,
    onDragGesture: (Float, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMode by rememberUpdatedState(mode)
    val currentCursorX by rememberUpdatedState(cursorX)
    val currentCursorY by rememberUpdatedState(cursorY)
    val currentOnMove by rememberUpdatedState(onMoveCursor)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnScroll by rememberUpdatedState(onScrollDelta)
    val currentOnDrag by rememberUpdatedState(onDragGesture)

    var isTouching by remember { mutableStateOf(false) }
    var dragStartNorm by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentNorm by remember { mutableStateOf<Offset?>(null) }
    var accumScrollX by remember { mutableFloatStateOf(0f) }
    var accumScrollY by remember { mutableFloatStateOf(0f) }

    val accentColor = when (mode) {
        TrackpadMode.CURSOR -> SignalCyan
        TrackpadMode.SCROLL -> ConnectedEmerald
        TrackpadMode.DRAG -> WarningAmber
    }

    val hintText = stringResource(
        when (mode) {
            TrackpadMode.CURSOR -> R.string.trackpad_surface_hint
            TrackpadMode.SCROLL -> R.string.trackpad_scroll_hint
            TrackpadMode.DRAG -> R.string.trackpad_drag_hint
        }
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isTouching) 1.8.dp else 1.dp,
            color = if (isTouching) accentColor.copy(alpha = 0.7f) else DeckSurfaceBorder
        ),
        modifier = modifier.clip(RoundedCornerShape(24.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0E1826),
                            Color(0xFF09111B)
                        )
                    )
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isTouching = true
                        var totalMoved = 0f
                        val startCursor = Offset(currentCursorX, currentCursorY)
                        if (currentMode == TrackpadMode.DRAG) {
                            dragStartNorm = startCursor
                            dragCurrentNorm = startCursor
                        }
                        accumScrollX = 0f
                        accumScrollY = 0f

                        val widthF = size.width.toFloat().coerceAtLeast(1f)
                        val heightF = size.height.toFloat().coerceAtLeast(1f)

                        do {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.count { it.pressed }
                            val primaryChange = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()

                            if (primaryChange != null && primaryChange.pressed) {
                                val delta = primaryChange.positionChange()
                                totalMoved += hypot(delta.x, delta.y)
                                val dxNorm = delta.x / widthF
                                val dyNorm = delta.y / heightF

                                when {
                                    activePointers >= 2 || currentMode == TrackpadMode.SCROLL -> {
                                        accumScrollX += dxNorm
                                        accumScrollY += dyNorm
                                        if (hypot(accumScrollX, accumScrollY) >= 0.08f) {
                                            currentOnScroll(accumScrollX, accumScrollY)
                                            accumScrollX = 0f
                                            accumScrollY = 0f
                                        }
                                    }

                                    currentMode == TrackpadMode.DRAG -> {
                                        currentOnMove(dxNorm, dyNorm)
                                        val prev = dragCurrentNorm ?: startCursor
                                        dragCurrentNorm = Offset(
                                            (prev.x + dxNorm).coerceIn(0.01f, 0.99f),
                                            (prev.y + dyNorm).coerceIn(0.01f, 0.99f)
                                        )
                                    }

                                    else -> {
                                        currentOnMove(dxNorm, dyNorm)
                                    }
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })

                        if (totalMoved < 14f) {
                            currentOnTap()
                        } else if (currentMode == TrackpadMode.DRAG) {
                            val start = dragStartNorm
                            val end = dragCurrentNorm
                            if (start != null && end != null) {
                                currentOnDrag(start.x, start.y, end.x, end.y)
                            }
                        }

                        dragStartNorm = null
                        dragCurrentNorm = null
                        isTouching = false
                    }
                }
        ) {
            // Precision dot grid + cursor crosshair + drag trail
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 28.dp.toPx()
                val dotColor = Color(0xFF1F324B)
                var gx = step
                while (gx < size.width) {
                    var gy = step
                    while (gy < size.height) {
                        drawCircle(
                            color = dotColor,
                            radius = 1.4.dp.toPx(),
                            center = Offset(gx, gy)
                        )
                        gy += step
                    }
                    gx += step
                }

                // Soft guide crosshair at cursor
                val cx = cursorX * size.width
                val cy = cursorY * size.height
                drawLine(
                    color = accentColor.copy(alpha = if (isTouching) 0.24f else 0.10f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = accentColor.copy(alpha = if (isTouching) 0.24f else 0.10f),
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 1.dp.toPx()
                )

                // Active drag trail
                val ds = dragStartNorm
                val de = dragCurrentNorm
                if (ds != null && de != null) {
                    val s = Offset(ds.x * size.width, ds.y * size.height)
                    val e = Offset(de.x * size.width, de.y * size.height)
                    drawLine(
                        color = WarningAmber.copy(alpha = 0.8f),
                        start = s,
                        end = e,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = WarningAmber.copy(alpha = 0.5f),
                        radius = 8.dp.toPx(),
                        center = s,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Virtual cursor glowing reticle
                drawCircle(
                    color = accentColor.copy(alpha = if (isTouching) 0.28f else 0.16f),
                    radius = if (isTouching) 26.dp.toPx() else 18.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = accentColor,
                    radius = 7.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            // Subtle corner hint pill
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SignalCyanContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) SignalCyan else DeckSurfaceBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickRemoteKey(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, DeckSurfaceBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NavStripButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) SignalCyanContainer else Color.Transparent,
        modifier = modifier.heightIn(min = 52.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) SignalCyan else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

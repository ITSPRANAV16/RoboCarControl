package com.mythical.robocarcontrol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.mythical.robocarcontrol.domain.controller.SpeedMapper
import com.mythical.robocarcontrol.domain.model.MovementDirection
import kotlin.math.hypot

@Composable
fun AnalogJoystick(
    activeDirection: MovementDirection,
    enabled: Boolean,
    hapticEnabled: Boolean,
    onDirectionChanged: (MovementDirection) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val padSize = 240.dp
    val maxRadiusPx = with(density) { 80.dp.toPx() }
    val knobRadiusPx = with(density) { 30.dp.toPx() }

    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var lastEmitted by remember { mutableStateOf(MovementDirection.STOP) }

    val latestOnDirection by rememberUpdatedState(onDirectionChanged)
    val latestOnRelease by rememberUpdatedState(onRelease)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestHaptic by rememberUpdatedState(hapticEnabled)

    val outerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val deadzoneColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeAccent = MaterialTheme.colorScheme.primary
    val knobColor = if (enabled) {
        if (activeDirection != MovementDirection.STOP) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val knobStroke = if (activeDirection != MovementDirection.STOP) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(padSize)
                .semantics {
                    contentDescription = "Analog directional joystick"
                    stateDescription = activeDirection.displayName
                }
        ) {
            Canvas(
                modifier = Modifier
                    .size(padSize)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                if (!latestEnabled) return@detectDragGestures
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val delta = startOffset - center
                                val distance = hypot(delta.x, delta.y)
                                val clamped = if (distance > maxRadiusPx) {
                                    delta * (maxRadiusPx / distance)
                                } else {
                                    delta
                                }
                                knobOffset = clamped
                                val nx = clamped.x / maxRadiusPx
                                val ny = -clamped.y / maxRadiusPx
                                val direction = SpeedMapper.joystickToDirection(nx, ny)
                                if (direction != lastEmitted) {
                                    lastEmitted = direction
                                    if (latestHaptic) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    latestOnDirection(direction)
                                }
                            },
                            onDrag = { change, _ ->
                                if (!latestEnabled) return@detectDragGestures
                                change.consume()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val delta = change.position - center
                                val distance = hypot(delta.x, delta.y)
                                val clamped = if (distance > maxRadiusPx) {
                                    delta * (maxRadiusPx / distance)
                                } else {
                                    delta
                                }
                                knobOffset = clamped
                                val nx = clamped.x / maxRadiusPx
                                val ny = -clamped.y / maxRadiusPx
                                val direction = SpeedMapper.joystickToDirection(nx, ny)
                                if (direction != lastEmitted) {
                                    lastEmitted = direction
                                    if (latestHaptic) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    latestOnDirection(direction)
                                }
                            },
                            onDragEnd = {
                                knobOffset = Offset.Zero
                                lastEmitted = MovementDirection.STOP
                                latestOnRelease()
                            },
                            onDragCancel = {
                                knobOffset = Offset.Zero
                                lastEmitted = MovementDirection.STOP
                                latestOnRelease()
                            }
                        )
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension / 2f - 6.dp.toPx()

                // Outer housing
                drawCircle(
                    color = outerColor,
                    radius = baseRadius,
                    center = center
                )
                drawCircle(
                    color = if (activeDirection != MovementDirection.STOP && enabled) activeAccent else ringColor,
                    radius = baseRadius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Inner crosshair guides
                drawLine(
                    color = ringColor,
                    start = Offset(center.x - baseRadius * 0.72f, center.y),
                    end = Offset(center.x + baseRadius * 0.72f, center.y),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = ringColor,
                    start = Offset(center.x, center.y - baseRadius * 0.72f),
                    end = Offset(center.x, center.y + baseRadius * 0.72f),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Deadzone ring
                drawCircle(
                    color = deadzoneColor,
                    radius = maxRadiusPx * 0.24f,
                    center = center
                )

                // Stick vector line
                if (knobOffset != Offset.Zero) {
                    drawLine(
                        color = activeAccent.copy(alpha = 0.6f),
                        start = center,
                        end = center + knobOffset,
                        strokeWidth = 6.dp.toPx()
                    )
                }

                // Thumb knob
                drawCircle(
                    color = knobColor,
                    radius = knobRadiusPx,
                    center = center + knobOffset
                )
                drawCircle(
                    color = knobStroke.copy(alpha = 0.7f),
                    radius = knobRadiusPx * 0.45f,
                    center = center + knobOffset,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        Text(
            text = if (enabled) {
                "Drag to drive • Release to stop"
            } else {
                "Connect to ESP32 to drive"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

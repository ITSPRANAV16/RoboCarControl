package com.mythical.robocarcontrol.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mythical.robocarcontrol.domain.model.CarControlUiState
import com.mythical.robocarcontrol.domain.model.ControlMode
import com.mythical.robocarcontrol.domain.model.MovementDirection
import com.mythical.robocarcontrol.ui.components.AnalogJoystick
import com.mythical.robocarcontrol.ui.components.DirectionalPad
import kotlin.math.roundToInt

/**
 * Landscape-optimized full-screen drive cockpit.
 * Automatically rotates the screen to landscape on enter, restores on exit,
 * and shows one focused control at a time (D-Pad OR Joystick).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FullScreenControlScreen(
    uiState: CarControlUiState,
    onExit: () -> Unit,
    onSpeedChanged: (Int) -> Unit,
    onMovementPressed: (MovementDirection) -> Unit,
    onMovementReleased: () -> Unit,
    onStopClick: () -> Unit,
    onEmergencyStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var controlMode by remember { mutableStateOf(uiState.settings.controlMode) }

    // Auto-rotate to landscape on enter; restore orientation and stop motors on exit.
    DisposableEffect(Unit) {
        val activity = context as? Activity
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            onStopClick()
            activity?.requestedOrientation = previousOrientation
        }
    }

    val statusDotColor by animateColorAsState(
        targetValue = if (uiState.isConnected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.error
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "fullScreenStatusDot"
    )

    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        onStopClick()
                        onExit()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = "Exit full screen"
                    )
                }

                // Live status pill
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = statusDotColor,
                            modifier = Modifier.size(10.dp)
                        ) {}
                        Text(
                            text = if (uiState.isConnected) uiState.activeDeviceName else "Disconnected",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${uiState.currentDirection.displayName} • ${uiState.speedPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Single-control switcher: D-Pad OR Joystick
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ControlMode.entries.forEachIndexed { index, mode ->
                        ToggleButton(
                            checked = controlMode == mode,
                            onCheckedChange = {
                                onStopClick()
                                controlMode = mode
                            },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                ControlMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                        ) {
                            Icon(
                                imageVector = if (mode == ControlMode.DPAD) {
                                    Icons.Rounded.GridView
                                } else {
                                    Icons.Rounded.Gamepad
                                },
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(end = 2.dp)
                            )
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Landscape Cockpit: Left control panel (Speed + E-STOP) | Right maximized control
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left side panel: Speed & Emergency Stop
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Speed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${uiState.speedPercent}%",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = uiState.speedPercent.toFloat(),
                                onValueChange = { onSpeedChanged(it.roundToInt()) },
                                valueRange = 0f..100f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Button(
                        onClick = onEmergencyStop,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Emergency,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "  STOP ALL",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Right maximized single control area
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    AnimatedContent(
                        targetState = controlMode,
                        transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                        label = "fullScreenSingleControl",
                        modifier = Modifier.fillMaxSize()
                    ) { mode ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 14.dp)
                        ) {
                            when (mode) {
                                ControlMode.DPAD -> {
                                    DirectionalPad(
                                        activeDirection = uiState.currentDirection,
                                        enabled = uiState.isConnected,
                                        hapticEnabled = uiState.settings.hapticFeedback,
                                        keyHeight = 76.dp,
                                        onPressDirection = onMovementPressed,
                                        onRelease = onMovementReleased,
                                        onStopClick = onStopClick
                                    )
                                }
                                ControlMode.JOYSTICK -> {
                                    AnalogJoystick(
                                        activeDirection = uiState.currentDirection,
                                        enabled = uiState.isConnected,
                                        hapticEnabled = uiState.settings.hapticFeedback,
                                        onDirectionChanged = { dir ->
                                            if (dir == MovementDirection.STOP) {
                                                onStopClick()
                                            } else {
                                                onMovementPressed(dir)
                                            }
                                        },
                                        onRelease = onMovementReleased
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

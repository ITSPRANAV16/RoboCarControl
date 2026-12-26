package com.mythical.robocarcontrol.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mythical.robocarcontrol.domain.model.CarControlUiState
import com.mythical.robocarcontrol.domain.model.ControlMode
import com.mythical.robocarcontrol.domain.model.MovementDirection
import com.mythical.robocarcontrol.ui.components.AnalogJoystick
import com.mythical.robocarcontrol.ui.components.BatteryAndMovementRow
import com.mythical.robocarcontrol.ui.components.ConnectionStatusCard
import com.mythical.robocarcontrol.ui.components.DirectionalPad
import com.mythical.robocarcontrol.ui.components.EmergencyStopButton
import com.mythical.robocarcontrol.ui.components.ExpressiveTopBar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DashboardScreen(
    uiState: CarControlUiState,
    contentPadding: PaddingValues,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onOpenDevicesTab: () -> Unit,
    onSpeedChanged: (Int) -> Unit,
    onControlModeSelected: (ControlMode) -> Unit,
    onMovementPressed: (MovementDirection) -> Unit,
    onMovementReleased: () -> Unit,
    onStopClick: () -> Unit,
    onEmergencyStop: () -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = "Robo Car Control",
                subtitle = "Car: ${uiState.activeDeviceName}",
                navigationIcon = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .padding(start = 12.dp, end = 6.dp)
                            .size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                },
                actions = {
                    FilledTonalIconButton(
                        onClick = onOpenFullScreen,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Open full screen controller"
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bluetooth Connection Status Card
            ConnectionStatusCard(
                connectionState = uiState.connectionState,
                deviceName = uiState.activeDeviceName,
                onConnectClick = {
                    if (uiState.hasBluetoothPermissions && uiState.pairedDevices.isNotEmpty()) {
                        onConnectClick()
                    } else {
                        onOpenDevicesTab()
                    }
                },
                onDisconnectClick = onDisconnectClick
            )

            // Disconnected safety warning banner
            if (!uiState.isConnected) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Connect to ${uiState.settings.targetDeviceName} to drive.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Battery & Live Status Row
            BatteryAndMovementRow(
                batteryStatus = uiState.batteryStatus,
                speedPercent = uiState.speedPercent,
                effectivePwm = uiState.effectivePwm,
                movementDirection = uiState.currentDirection,
                lastCommand = uiState.lastCommandSent
            )

            // Speed Control Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${uiState.speedPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Slider(
                        value = uiState.speedPercent.toFloat(),
                        onValueChange = { onSpeedChanged(it.roundToInt()) },
                        valueRange = 0f..100f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Stop",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Range: ${uiState.settings.minSpeedPercent}% – ${uiState.settings.maxSpeedPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Control Pad Card with Expressive Mode Toggle
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            ControlMode.entries.forEachIndexed { index, mode ->
                                ToggleButton(
                                    checked = uiState.settings.controlMode == mode,
                                    onCheckedChange = { onControlModeSelected(mode) },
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

                    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    AnimatedContent(
                        targetState = uiState.settings.controlMode,
                        transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                        label = "controlModeAnim"
                    ) { mode ->
                        when (mode) {
                            ControlMode.DPAD -> {
                                DirectionalPad(
                                    activeDirection = uiState.currentDirection,
                                    enabled = uiState.isConnected,
                                    hapticEnabled = uiState.settings.hapticFeedback,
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

            EmergencyStopButton(onEmergencyStop = onEmergencyStop)

            Text(
                text = "© TEAM ALPHA",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp, bottom = 4.dp)
            )
        }
    }
}

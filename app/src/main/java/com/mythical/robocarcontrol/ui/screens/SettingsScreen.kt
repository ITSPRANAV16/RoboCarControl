package com.mythical.robocarcontrol.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.mythical.robocarcontrol.domain.model.AppSettings
import com.mythical.robocarcontrol.domain.model.CommandProtocol
import com.mythical.robocarcontrol.domain.model.ControlMode
import com.mythical.robocarcontrol.domain.model.ThemeMode
import com.mythical.robocarcontrol.ui.components.ExpressiveTopBar
import com.mythical.robocarcontrol.ui.components.SegmentedListGroup
import com.mythical.robocarcontrol.ui.components.SegmentedListSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    contentPadding: PaddingValues,
    onSaveSettings: (AppSettings) -> Unit,
    onResetProtocol: () -> Unit,
    onOpenFirmwareCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var deviceName by remember(settings.targetDeviceName) { mutableStateOf(settings.targetDeviceName) }
    var timeoutSeconds by remember(settings.connectionTimeoutMs) {
        mutableFloatStateOf((settings.connectionTimeoutMs / 1000f).coerceIn(3f, 30f))
    }
    var minSpeed by remember(settings.minSpeedPercent) { mutableFloatStateOf(settings.minSpeedPercent.toFloat()) }
    var maxSpeed by remember(settings.maxSpeedPercent) { mutableFloatStateOf(settings.maxSpeedPercent.toFloat()) }
    var themeMode by remember(settings.themeMode) { mutableStateOf(settings.themeMode) }
    var dynamicColor by remember(settings.dynamicColor) { mutableStateOf(settings.dynamicColor) }
    var controlMode by remember(settings.controlMode) { mutableStateOf(settings.controlMode) }
    var releaseToStop by remember(settings.releaseToStop) { mutableStateOf(settings.releaseToStop) }
    var hapticFeedback by remember(settings.hapticFeedback) { mutableStateOf(settings.hapticFeedback) }
    var sendSpeedCommands by remember(settings.sendSpeedCommands) { mutableStateOf(settings.sendSpeedCommands) }
    var appendNewline by remember(settings.appendNewline) { mutableStateOf(settings.appendNewline) }
    var protocol by remember(settings.protocol) { mutableStateOf(settings.protocol) }

    LaunchedEffect(settings.protocol) {
        protocol = settings.protocol
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val scrollState = rememberScrollState()

    val saveCurrent: () -> Unit = {
        onSaveSettings(
            buildSettings(
                deviceName, timeoutSeconds, minSpeed, maxSpeed,
                themeMode, dynamicColor, controlMode, releaseToStop,
                hapticFeedback, sendSpeedCommands, appendNewline, protocol
            )
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = "Settings",
                subtitle = "Bluetooth, Controls & Car Code",
                scrollBehavior = scrollBehavior
            )
        }
    ) { topBarPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime)
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topBarPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Bluetooth Segmented List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Bluetooth")
                SegmentedListGroup {
                    SegmentedListSurface(index = 0, count = 2) {
                        OutlinedTextField(
                            value = deviceName,
                            onValueChange = { deviceName = it },
                            label = { Text("Car Bluetooth Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        )
                    }
                    SegmentedListSurface(index = 1, count = 2) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Connection Timeout", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${timeoutSeconds.roundToInt()} s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = timeoutSeconds,
                                onValueChange = { timeoutSeconds = it },
                                valueRange = 3f..30f
                            )
                        }
                    }
                }
            }

            // 2. Speed Limits Segmented List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Speed Limits")
                SegmentedListGroup {
                    SegmentedListSurface(index = 0, count = 2) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Slowest Speed", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${minSpeed.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = minSpeed,
                                onValueChange = {
                                    minSpeed = it.coerceAtMost(maxSpeed - 5f).coerceIn(0f, 90f)
                                },
                                valueRange = 0f..90f
                            )
                        }
                    }
                    SegmentedListSurface(index = 1, count = 2) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Top Speed", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${maxSpeed.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = maxSpeed,
                                onValueChange = {
                                    maxSpeed = it.coerceAtLeast(minSpeed + 5f).coerceIn(10f, 100f)
                                },
                                valueRange = 10f..100f
                            )
                        }
                    }
                }
            }

            // 3. Appearance Segmented List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Appearance")
                SegmentedListGroup {
                    SegmentedListSurface(index = 0, count = 2) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Theme Mode", style = MaterialTheme.typography.bodyLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                ThemeMode.entries.forEachIndexed { index, mode ->
                                    ToggleButton(
                                        checked = themeMode == mode,
                                        onCheckedChange = {
                                            themeMode = mode
                                            onSaveSettings(
                                                buildSettings(
                                                    deviceName, timeoutSeconds, minSpeed, maxSpeed,
                                                    mode, dynamicColor, controlMode, releaseToStop,
                                                    hapticFeedback, sendSpeedCommands, appendNewline, protocol
                                                )
                                            )
                                        },
                                        shapes = when (index) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(mode.label)
                                    }
                                }
                            }
                        }
                    }
                    SegmentedListSurface(index = 1, count = 2) {
                        SettingsSwitchRow(
                            title = "Match Wallpaper Colors",
                            subtitle = "Use colors from your Android 12+ wallpaper",
                            checked = dynamicColor,
                            onCheckedChange = {
                                dynamicColor = it
                                onSaveSettings(
                                    buildSettings(
                                        deviceName, timeoutSeconds, minSpeed, maxSpeed,
                                        themeMode, it, controlMode, releaseToStop,
                                        hapticFeedback, sendSpeedCommands, appendNewline, protocol
                                    )
                                )
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // 4. Motor Control Preferences Segmented List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Driving & Safety")
                SegmentedListGroup {
                    SegmentedListSurface(index = 0, count = 5) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Default Controls", style = MaterialTheme.typography.bodyLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                ControlMode.entries.forEachIndexed { index, mode ->
                                    ToggleButton(
                                        checked = controlMode == mode,
                                        onCheckedChange = { controlMode = mode },
                                        shapes = when (index) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            ControlMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(mode.label)
                                    }
                                }
                            }
                        }
                    }
                    SegmentedListSurface(index = 1, count = 5) {
                        SettingsSwitchRow(
                            title = "Stop When Released",
                            subtitle = "Stops the car as soon as you lift your finger",
                            checked = releaseToStop,
                            onCheckedChange = { releaseToStop = it },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    SegmentedListSurface(index = 2, count = 5) {
                        SettingsSwitchRow(
                            title = "Vibration",
                            subtitle = "Feel a gentle tap when you press a button",
                            checked = hapticFeedback,
                            onCheckedChange = { hapticFeedback = it },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    SegmentedListSurface(index = 3, count = 5) {
                        SettingsSwitchRow(
                            title = "Speed Slider Commands",
                            subtitle = "Turn off if your car code doesn't support speed control",
                            checked = sendSpeedCommands,
                            onCheckedChange = { sendSpeedCommands = it },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    SegmentedListSurface(index = 4, count = 5) {
                        SettingsSwitchRow(
                            title = "Add Line Break to Commands",
                            subtitle = "Keep off for Yash_3641 cars",
                            checked = appendNewline,
                            onCheckedChange = { appendNewline = it },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // 5. Command Protocol Segmented List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Button Commands")
                SegmentedListGroup {
                    SegmentedListSurface(index = 0, count = 2) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProtocolRow("Forward", protocol.forward, "Backward", protocol.backward,
                                onFirst = { protocol = protocol.copy(forward = it) },
                                onSecond = { protocol = protocol.copy(backward = it) })
                            ProtocolRow("Left", protocol.left, "Right", protocol.right,
                                onFirst = { protocol = protocol.copy(left = it) },
                                onSecond = { protocol = protocol.copy(right = it) })
                            ProtocolRow("Fwd Left", protocol.forwardLeft, "Fwd Right", protocol.forwardRight,
                                onFirst = { protocol = protocol.copy(forwardLeft = it) },
                                onSecond = { protocol = protocol.copy(forwardRight = it) })
                            ProtocolRow("Bwd Left", protocol.backwardLeft, "Bwd Right", protocol.backwardRight,
                                onFirst = { protocol = protocol.copy(backwardLeft = it) },
                                onSecond = { protocol = protocol.copy(backwardRight = it) })
                            ProtocolRow("Stop", protocol.stop, "Speed Prefix", protocol.speedPrefix,
                                onFirst = { protocol = protocol.copy(stop = it) },
                                onSecond = { protocol = protocol.copy(speedPrefix = it) })
                        }
                    }
                    SegmentedListSurface(index = 1, count = 2) {
                        OutlinedButton(
                            onClick = onResetProtocol,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                            Text("  Reset to Defaults")
                        }
                    }
                }
            }

            // Primary Save button
            Button(
                onClick = saveCurrent,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Text("  Save Settings")
            }

            // 6. Firmware Compatibility Segmented List
            val firmwareRows = listOf(
                "Connection" to "Bluetooth Classic",
                "Board" to "ESP32-WROOM-32",
                "Car Name" to AppSettings.DEFAULT_DEVICE_NAME,
                "Firmware Version" to "v${AppSettings.SUPPORTED_FIRMWARE_VERSION}",
                "Speed Range" to "0 – 255",
                "Battery Info" to "Optional (needs sensor)"
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Car Setup & Code")
                SegmentedListGroup {
                    val total = firmwareRows.size + 1
                    firmwareRows.forEachIndexed { index, (label, value) ->
                        SegmentedListSurface(index = index, count = total) {
                            InfoLine(
                                label = label,
                                value = value,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                    SegmentedListSurface(
                        index = total - 1,
                        count = total,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        onClick = onOpenFirmwareCode
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "  View & Copy Car Code",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Prominent Team Alpha Copyright Banner
            SegmentedListSurface(
                index = 0,
                count = 1,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "© TEAM ALPHA",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Robo Car Control • All Rights Reserved",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun buildSettings(
    deviceName: String,
    timeoutSeconds: Float,
    minSpeed: Float,
    maxSpeed: Float,
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    controlMode: ControlMode,
    releaseToStop: Boolean,
    hapticFeedback: Boolean,
    sendSpeedCommands: Boolean,
    appendNewline: Boolean,
    protocol: CommandProtocol
): AppSettings = AppSettings(
    targetDeviceName = deviceName,
    connectionTimeoutMs = (timeoutSeconds.roundToInt() * 1000L),
    minSpeedPercent = minSpeed.roundToInt(),
    maxSpeedPercent = maxSpeed.roundToInt(),
    themeMode = themeMode,
    dynamicColor = dynamicColor,
    controlMode = controlMode,
    releaseToStop = releaseToStop,
    hapticFeedback = hapticFeedback,
    sendSpeedCommands = sendSpeedCommands,
    appendNewline = appendNewline,
    protocol = protocol.sanitized()
)

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ProtocolRow(
    firstLabel: String,
    firstValue: String,
    secondLabel: String,
    secondValue: String,
    onFirst: (String) -> Unit,
    onSecond: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = firstValue,
            onValueChange = { if (it.length <= 4) onFirst(it) },
            label = { Text(firstLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = secondValue,
            onValueChange = { if (it.length <= 4) onSecond(it) },
            label = { Text(secondLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

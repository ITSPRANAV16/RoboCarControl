package com.mythical.robocarcontrol.domain.model

/**
 * Movement directions supported by both the Android controller and the ESP32 firmware.
 */
enum class MovementDirection(val displayName: String, val shortLabel: String) {
    FORWARD("Forward", "FWD"),
    BACKWARD("Backward", "REV"),
    LEFT("Left", "LEFT"),
    RIGHT("Right", "RIGHT"),
    FORWARD_LEFT("Forward Left", "F-L"),
    FORWARD_RIGHT("Forward Right", "F-R"),
    BACKWARD_LEFT("Backward Left", "B-L"),
    BACKWARD_RIGHT("Backward Right", "B-R"),
    STOP("Stopped", "STOP")
}

/**
 * Configurable Bluetooth serial protocol matching the ESP32 firmware defaults.
 */
data class CommandProtocol(
    val forward: String = "F",
    val backward: String = "B",
    val left: String = "L",
    val right: String = "R",
    val stop: String = "S",
    val forwardLeft: String = "G",
    val forwardRight: String = "I",
    val backwardLeft: String = "H",
    val backwardRight: String = "J",
    val speedPrefix: String = "V"
) {
    fun commandFor(direction: MovementDirection): String = when (direction) {
        MovementDirection.FORWARD -> forward
        MovementDirection.BACKWARD -> backward
        MovementDirection.LEFT -> left
        MovementDirection.RIGHT -> right
        MovementDirection.FORWARD_LEFT -> forwardLeft
        MovementDirection.FORWARD_RIGHT -> forwardRight
        MovementDirection.BACKWARD_LEFT -> backwardLeft
        MovementDirection.BACKWARD_RIGHT -> backwardRight
        MovementDirection.STOP -> stop
    }

    fun speedCommand(pwmValue: Int): String = "$speedPrefix${pwmValue.coerceIn(0, 255)}"

    fun sanitized(): CommandProtocol = CommandProtocol(
        forward = forward.trim().ifEmpty { "F" },
        backward = backward.trim().ifEmpty { "B" },
        left = left.trim().ifEmpty { "L" },
        right = right.trim().ifEmpty { "R" },
        stop = stop.trim().ifEmpty { "S" },
        forwardLeft = forwardLeft.trim().ifEmpty { "G" },
        forwardRight = forwardRight.trim().ifEmpty { "I" },
        backwardLeft = backwardLeft.trim().ifEmpty { "H" },
        backwardRight = backwardRight.trim().ifEmpty { "J" },
        speedPrefix = speedPrefix.trim().ifEmpty { "V" }
    )

    companion object {
        val DEFAULT = CommandProtocol()
    }
}

enum class ControlMode(val label: String) {
    DPAD("D-Pad"),
    JOYSTICK("Joystick")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isTargetDevice: Boolean = false
)

sealed interface BluetoothConnectionState {
    data object Disconnected : BluetoothConnectionState
    data class Connecting(val deviceName: String, val address: String) : BluetoothConnectionState
    data class Connected(val deviceName: String, val address: String) : BluetoothConnectionState
    data class Error(val message: String, val lastDeviceAddress: String? = null) : BluetoothConnectionState
}

/**
 * Represents real battery telemetry from the ESP32.
 * Never fabricated: defaults to [Unavailable] unless a real telemetry packet is received.
 */
sealed interface BatteryStatus {
    data object Unavailable : BatteryStatus
    data class Available(val voltageVolts: Float, val percentage: Int) : BatteryStatus
}

data class AppSettings(
    val targetDeviceName: String = DEFAULT_DEVICE_NAME,
    val connectionTimeoutMs: Long = DEFAULT_TIMEOUT_MS,
    val minSpeedPercent: Int = DEFAULT_MIN_SPEED_PERCENT,
    val maxSpeedPercent: Int = DEFAULT_MAX_SPEED_PERCENT,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val controlMode: ControlMode = ControlMode.DPAD,
    val releaseToStop: Boolean = true,
    val hapticFeedback: Boolean = true,
    val sendSpeedCommands: Boolean = true,
    val appendNewline: Boolean = false,
    val protocol: CommandProtocol = CommandProtocol.DEFAULT
) {
    companion object {
        const val DEFAULT_DEVICE_NAME = "Yash_3641"
        const val DEFAULT_TIMEOUT_MS = 10_000L
        const val DEFAULT_MIN_SPEED_PERCENT = 25
        const val DEFAULT_MAX_SPEED_PERCENT = 100
        const val SUPPORTED_FIRMWARE_VERSION = "1.1.0"
    }
}

data class CarControlUiState(
    val connectionState: BluetoothConnectionState = BluetoothConnectionState.Disconnected,
    val isBluetoothAvailable: Boolean = true,
    val isBluetoothEnabled: Boolean = false,
    val hasBluetoothPermissions: Boolean = false,
    val pairedDevices: List<BluetoothDeviceInfo> = emptyList(),
    val selectedDeviceAddress: String? = null,
    val speedPercent: Int = 65,
    val effectivePwm: Int = 0,
    val currentDirection: MovementDirection = MovementDirection.STOP,
    val lastCommandSent: String? = null,
    val batteryStatus: BatteryStatus = BatteryStatus.Unavailable,
    val settings: AppSettings = AppSettings(),
    val errorMessage: String? = null,
    val statusNotice: String? = null
) {
    val isConnected: Boolean
        get() = connectionState is BluetoothConnectionState.Connected

    val isConnecting: Boolean
        get() = connectionState is BluetoothConnectionState.Connecting

    val activeDeviceName: String
        get() = when (val state = connectionState) {
            is BluetoothConnectionState.Connected -> state.deviceName
            is BluetoothConnectionState.Connecting -> state.deviceName
            else -> pairedDevices.firstOrNull { it.address == selectedDeviceAddress }?.name
                ?: settings.targetDeviceName
        }
}

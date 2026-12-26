package com.mythical.robocarcontrol.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.mythical.robocarcontrol.domain.model.AppSettings
import com.mythical.robocarcontrol.domain.model.CommandProtocol
import com.mythical.robocarcontrol.domain.model.ControlMode
import com.mythical.robocarcontrol.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists user-configurable app, Bluetooth, speed, theme, and protocol settings locally.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun updateSettings(newSettings: AppSettings) {
        val sanitizedMin = newSettings.minSpeedPercent.coerceIn(0, 90)
        val sanitizedMax = newSettings.maxSpeedPercent.coerceIn(sanitizedMin + 5, 100)
        val sanitized = newSettings.copy(
            targetDeviceName = newSettings.targetDeviceName.trim().ifEmpty { AppSettings.DEFAULT_DEVICE_NAME },
            connectionTimeoutMs = newSettings.connectionTimeoutMs.coerceIn(3_000L, 30_000L),
            minSpeedPercent = sanitizedMin,
            maxSpeedPercent = sanitizedMax,
            protocol = newSettings.protocol.sanitized()
        )
        prefs.edit()
            .putString(KEY_DEVICE_NAME, sanitized.targetDeviceName)
            .putLong(KEY_TIMEOUT_MS, sanitized.connectionTimeoutMs)
            .putInt(KEY_MIN_SPEED, sanitized.minSpeedPercent)
            .putInt(KEY_MAX_SPEED, sanitized.maxSpeedPercent)
            .putString(KEY_THEME_MODE, sanitized.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, sanitized.dynamicColor)
            .putString(KEY_CONTROL_MODE, sanitized.controlMode.name)
            .putBoolean(KEY_RELEASE_TO_STOP, sanitized.releaseToStop)
            .putBoolean(KEY_HAPTIC_FEEDBACK, sanitized.hapticFeedback)
            .putBoolean(KEY_SEND_SPEED_COMMANDS, sanitized.sendSpeedCommands)
            .putBoolean(KEY_APPEND_NEWLINE, sanitized.appendNewline)
            .putString(KEY_CMD_FORWARD, sanitized.protocol.forward)
            .putString(KEY_CMD_BACKWARD, sanitized.protocol.backward)
            .putString(KEY_CMD_LEFT, sanitized.protocol.left)
            .putString(KEY_CMD_RIGHT, sanitized.protocol.right)
            .putString(KEY_CMD_STOP, sanitized.protocol.stop)
            .putString(KEY_CMD_FWD_LEFT, sanitized.protocol.forwardLeft)
            .putString(KEY_CMD_FWD_RIGHT, sanitized.protocol.forwardRight)
            .putString(KEY_CMD_BWD_LEFT, sanitized.protocol.backwardLeft)
            .putString(KEY_CMD_BWD_RIGHT, sanitized.protocol.backwardRight)
            .putString(KEY_CMD_SPEED_PREFIX, sanitized.protocol.speedPrefix)
            .apply()
        _settings.value = sanitized
    }

    fun resetProtocolToDefaults() {
        updateSettings(_settings.value.copy(protocol = CommandProtocol.DEFAULT))
    }

    private fun loadSettings(): AppSettings {
        val defaults = AppSettings()
        val protocol = CommandProtocol(
            forward = prefs.getString(KEY_CMD_FORWARD, defaults.protocol.forward) ?: "F",
            backward = prefs.getString(KEY_CMD_BACKWARD, defaults.protocol.backward) ?: "B",
            left = prefs.getString(KEY_CMD_LEFT, defaults.protocol.left) ?: "L",
            right = prefs.getString(KEY_CMD_RIGHT, defaults.protocol.right) ?: "R",
            stop = prefs.getString(KEY_CMD_STOP, defaults.protocol.stop) ?: "S",
            forwardLeft = prefs.getString(KEY_CMD_FWD_LEFT, defaults.protocol.forwardLeft) ?: "G",
            forwardRight = prefs.getString(KEY_CMD_FWD_RIGHT, defaults.protocol.forwardRight) ?: "I",
            backwardLeft = prefs.getString(KEY_CMD_BWD_LEFT, defaults.protocol.backwardLeft) ?: "H",
            backwardRight = prefs.getString(KEY_CMD_BWD_RIGHT, defaults.protocol.backwardRight) ?: "J",
            speedPrefix = prefs.getString(KEY_CMD_SPEED_PREFIX, defaults.protocol.speedPrefix) ?: "V"
        ).sanitized()

        val themeName = prefs.getString(KEY_THEME_MODE, defaults.themeMode.name)
        val controlName = prefs.getString(KEY_CONTROL_MODE, defaults.controlMode.name)

        return AppSettings(
            targetDeviceName = prefs.getString(KEY_DEVICE_NAME, defaults.targetDeviceName)
                ?: AppSettings.DEFAULT_DEVICE_NAME,
            connectionTimeoutMs = prefs.getLong(KEY_TIMEOUT_MS, defaults.connectionTimeoutMs),
            minSpeedPercent = prefs.getInt(KEY_MIN_SPEED, defaults.minSpeedPercent),
            maxSpeedPercent = prefs.getInt(KEY_MAX_SPEED, defaults.maxSpeedPercent),
            themeMode = runCatching { ThemeMode.valueOf(themeName ?: "") }.getOrDefault(ThemeMode.DARK),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, defaults.dynamicColor),
            controlMode = runCatching { ControlMode.valueOf(controlName ?: "") }.getOrDefault(ControlMode.DPAD),
            releaseToStop = prefs.getBoolean(KEY_RELEASE_TO_STOP, defaults.releaseToStop),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC_FEEDBACK, defaults.hapticFeedback),
            sendSpeedCommands = prefs.getBoolean(KEY_SEND_SPEED_COMMANDS, defaults.sendSpeedCommands),
            appendNewline = prefs.getBoolean(KEY_APPEND_NEWLINE, defaults.appendNewline),
            protocol = protocol
        )
    }

    companion object {
        private const val PREFS_NAME = "robo_car_control_prefs"
        private const val KEY_DEVICE_NAME = "device_name"
        private const val KEY_TIMEOUT_MS = "timeout_ms"
        private const val KEY_MIN_SPEED = "min_speed"
        private const val KEY_MAX_SPEED = "max_speed"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_CONTROL_MODE = "control_mode"
        private const val KEY_RELEASE_TO_STOP = "release_to_stop"
        private const val KEY_HAPTIC_FEEDBACK = "haptic_feedback"
        private const val KEY_SEND_SPEED_COMMANDS = "send_speed_commands"
        private const val KEY_APPEND_NEWLINE = "append_newline"
        private const val KEY_CMD_FORWARD = "cmd_forward"
        private const val KEY_CMD_BACKWARD = "cmd_backward"
        private const val KEY_CMD_LEFT = "cmd_left"
        private const val KEY_CMD_RIGHT = "cmd_right"
        private const val KEY_CMD_STOP = "cmd_stop"
        private const val KEY_CMD_FWD_LEFT = "cmd_fwd_left"
        private const val KEY_CMD_FWD_RIGHT = "cmd_fwd_right"
        private const val KEY_CMD_BWD_LEFT = "cmd_bwd_left"
        private const val KEY_CMD_BWD_RIGHT = "cmd_bwd_right"
        private const val KEY_CMD_SPEED_PREFIX = "cmd_speed_prefix"
    }
}

package com.mythical.robocarcontrol.data.repository

import com.mythical.robocarcontrol.domain.controller.SpeedMapper
import com.mythical.robocarcontrol.domain.model.AppSettings
import com.mythical.robocarcontrol.domain.model.MovementDirection

/**
 * Translates high-level RC car actions into protocol commands and sends them over Bluetooth.
 */
class CarControlRepository(
    private val bluetoothRepository: BluetoothRepository
) {
    suspend fun sendMovement(
        direction: MovementDirection,
        settings: AppSettings
    ): Result<String> {
        val command = settings.protocol.commandFor(direction)
        return bluetoothRepository.sendCommand(
            command = command,
            appendNewline = settings.appendNewline
        ).map { command }
    }

    suspend fun sendSpeed(
        speedPercent: Int,
        settings: AppSettings
    ): Result<Pair<String, Int>> {
        val pwm = SpeedMapper.percentToPwm(
            speedPercent = speedPercent,
            minSpeedPercent = settings.minSpeedPercent,
            maxSpeedPercent = settings.maxSpeedPercent
        )
        val command = settings.protocol.speedCommand(pwm)
        return bluetoothRepository.sendCommand(
            command = command,
            appendNewline = true
        ).map { command to pwm }
    }

    suspend fun sendStop(settings: AppSettings): Result<String> =
        sendMovement(MovementDirection.STOP, settings)
}

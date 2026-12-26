package com.mythical.robocarcontrol.domain.controller

import com.mythical.robocarcontrol.domain.model.MovementDirection
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure domain logic for converting UI speed percentages and joystick vectors
 * into PWM values and discrete 8-way RC car movement commands.
 */
object SpeedMapper {

    const val MIN_PWM = 0
    const val MAX_PWM = 255

    /**
     * Converts a 0–100% slider speed into a 0–255 PWM value while honoring
     * configurable minimum and maximum movement percentages.
     *
     * - 0% always maps to PWM 0 (full stop).
     * - Any positive percentage maps smoothly between [minSpeedPercent] and [maxSpeedPercent]
     *   in PWM space so DC motors receive enough starting torque to overcome static friction.
     */
    fun percentToPwm(
        speedPercent: Int,
        minSpeedPercent: Int,
        maxSpeedPercent: Int
    ): Int {
        val clampedSpeed = speedPercent.coerceIn(0, 100)
        if (clampedSpeed == 0) return MIN_PWM

        val safeMin = minSpeedPercent.coerceIn(0, 95)
        val safeMax = maxSpeedPercent.coerceIn(safeMin + 5, 100)

        val minPwm = ((safeMin / 100f) * MAX_PWM).roundToInt()
        val maxPwm = ((safeMax / 100f) * MAX_PWM).roundToInt()

        val ratio = clampedSpeed / 100f
        return (minPwm + (maxPwm - minPwm) * ratio).roundToInt().coerceIn(MIN_PWM, MAX_PWM)
    }

    /**
     * Maps normalized analog joystick coordinates (x: -1..1 right, y: -1..1 up)
     * to one of the 8 movement directions or STOP inside the deadzone.
     */
    fun joystickToDirection(
        normalizedX: Float,
        normalizedY: Float,
        deadZone: Float = 0.22f
    ): MovementDirection {
        val magnitude = hypot(normalizedX, normalizedY)
        if (magnitude < deadZone) return MovementDirection.STOP

        val angleDeg = Math.toDegrees(atan2(normalizedY.toDouble(), normalizedX.toDouble()))
        return when {
            angleDeg >= -22.5 && angleDeg < 22.5 -> MovementDirection.RIGHT
            angleDeg >= 22.5 && angleDeg < 67.5 -> MovementDirection.FORWARD_RIGHT
            angleDeg >= 67.5 && angleDeg < 112.5 -> MovementDirection.FORWARD
            angleDeg >= 112.5 && angleDeg < 157.5 -> MovementDirection.FORWARD_LEFT
            angleDeg >= 157.5 || angleDeg < -157.5 -> MovementDirection.LEFT
            angleDeg >= -157.5 && angleDeg < -112.5 -> MovementDirection.BACKWARD_LEFT
            angleDeg >= -112.5 && angleDeg < -67.5 -> MovementDirection.BACKWARD
            else -> MovementDirection.BACKWARD_RIGHT
        }
    }

    /**
     * Validates a speed command payload (`V0`..`V255`) using the given prefix.
     */
    fun isValidSpeedCommand(command: String, prefix: String = "V"): Boolean {
        if (!command.startsWith(prefix)) return false
        val numeric = command.removePrefix(prefix).toIntOrNull() ?: return false
        return numeric in MIN_PWM..MAX_PWM
    }
}

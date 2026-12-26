package com.mythical.robocarcontrol

import com.mythical.robocarcontrol.domain.controller.SpeedMapper
import com.mythical.robocarcontrol.domain.model.AppSettings
import com.mythical.robocarcontrol.domain.model.CommandProtocol
import com.mythical.robocarcontrol.domain.model.FirmwareCodeProvider
import com.mythical.robocarcontrol.domain.model.MovementDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarProtocolAndSpeedTest {

    @Test
    fun percentToPwm_zeroAlwaysReturnsZero() {
        assertEquals(0, SpeedMapper.percentToPwm(0, minSpeedPercent = 30, maxSpeedPercent = 100))
    }

    @Test
    fun percentToPwm_respectsMinAndMaxRange() {
        val low = SpeedMapper.percentToPwm(1, minSpeedPercent = 25, maxSpeedPercent = 100)
        val mid = SpeedMapper.percentToPwm(50, minSpeedPercent = 25, maxSpeedPercent = 100)
        val high = SpeedMapper.percentToPwm(100, minSpeedPercent = 25, maxSpeedPercent = 100)
        assertTrue("Expected low PWM > 60, got $low", low > 60)
        assertTrue("Expected mid PWM in (low, high)", mid in (low + 1) until high)
        assertEquals(255, high)
    }

    @Test
    fun joystickToDirection_handlesDeadzoneAndAllEightDirections() {
        assertEquals(MovementDirection.STOP, SpeedMapper.joystickToDirection(0.0f, 0.0f))
        assertEquals(MovementDirection.STOP, SpeedMapper.joystickToDirection(0.1f, -0.1f))
        assertEquals(MovementDirection.FORWARD, SpeedMapper.joystickToDirection(0.0f, 1.0f))
        assertEquals(MovementDirection.BACKWARD, SpeedMapper.joystickToDirection(0.0f, -1.0f))
        assertEquals(MovementDirection.RIGHT, SpeedMapper.joystickToDirection(1.0f, 0.0f))
        assertEquals(MovementDirection.LEFT, SpeedMapper.joystickToDirection(-1.0f, 0.0f))
        assertEquals(MovementDirection.FORWARD_RIGHT, SpeedMapper.joystickToDirection(0.7f, 0.7f))
        assertEquals(MovementDirection.FORWARD_LEFT, SpeedMapper.joystickToDirection(-0.7f, 0.7f))
        assertEquals(MovementDirection.BACKWARD_LEFT, SpeedMapper.joystickToDirection(-0.7f, -0.7f))
        assertEquals(MovementDirection.BACKWARD_RIGHT, SpeedMapper.joystickToDirection(0.7f, -0.7f))
    }

    @Test
    fun defaultProtocol_matchesEsp32CommandsExactly() {
        val protocol = CommandProtocol.DEFAULT
        assertEquals("F", protocol.commandFor(MovementDirection.FORWARD))
        assertEquals("B", protocol.commandFor(MovementDirection.BACKWARD))
        assertEquals("L", protocol.commandFor(MovementDirection.LEFT))
        assertEquals("R", protocol.commandFor(MovementDirection.RIGHT))
        assertEquals("S", protocol.commandFor(MovementDirection.STOP))
        assertEquals("G", protocol.commandFor(MovementDirection.FORWARD_LEFT))
        assertEquals("I", protocol.commandFor(MovementDirection.FORWARD_RIGHT))
        assertEquals("H", protocol.commandFor(MovementDirection.BACKWARD_LEFT))
        assertEquals("J", protocol.commandFor(MovementDirection.BACKWARD_RIGHT))
        assertEquals("V180", protocol.speedCommand(180))
    }

    @Test
    fun isValidSpeedCommand_validatesBoundsAndPrefix() {
        assertTrue(SpeedMapper.isValidSpeedCommand("V0"))
        assertTrue(SpeedMapper.isValidSpeedCommand("V180"))
        assertTrue(SpeedMapper.isValidSpeedCommand("V255"))
        assertFalse(SpeedMapper.isValidSpeedCommand("V256"))
        assertFalse(SpeedMapper.isValidSpeedCommand("V-5"))
        assertFalse(SpeedMapper.isValidSpeedCommand("F"))
        assertFalse(SpeedMapper.isValidSpeedCommand("Vabc"))
    }

    @Test
    fun yash3641Defaults_matchHardwareAndInAppSketch() {
        assertEquals("Yash_3641", AppSettings.DEFAULT_DEVICE_NAME)
        assertEquals(8, FirmwareCodeProvider.pinMappings.size)
        assertTrue(FirmwareCodeProvider.yash3641Sketch.contains("Yash_3641"))
        assertTrue(FirmwareCodeProvider.yash3641Sketch.contains("#define IN1 5"))
        assertTrue(FirmwareCodeProvider.yash3641Sketch.contains("#define IN8 27"))
    }
}

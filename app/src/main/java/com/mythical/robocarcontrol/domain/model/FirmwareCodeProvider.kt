package com.mythical.robocarcontrol.domain.model

data class PinMappingRow(
    val driverPin: String,
    val esp32Gpio: String,
    val wheel: String
)

object FirmwareCodeProvider {

    val pinMappings: List<PinMappingRow> = listOf(
        PinMappingRow("IN1", "GPIO 5", "Left Front"),
        PinMappingRow("IN2", "GPIO 18", "Left Front"),
        PinMappingRow("IN3", "GPIO 19", "Left Rear"),
        PinMappingRow("IN4", "GPIO 21", "Left Rear"),
        PinMappingRow("IN5", "GPIO 13", "Right Front"),
        PinMappingRow("IN6", "GPIO 12", "Right Front"),
        PinMappingRow("IN7", "GPIO 14", "Right Rear"),
        PinMappingRow("IN8", "GPIO 27", "Right Rear")
    )

    val yash3641Sketch: String = """
/*
 * Robo Car Control — ESP32-WROOM-32 Firmware (Yash_3641 8-Pin Hardware)
 * Firmware Version: 1.1.0
 *
 * Exact 8-pin 4-motor wiring (NO separate ENA/ENB pins required):
 *   IN1 = 5   (Left Front)    IN5 = 13  (Right Front)
 *   IN2 = 18                  IN6 = 12
 *   IN3 = 19  (Left Rear)     IN7 = 14  (Right Rear)
 *   IN4 = 21                  IN8 = 27
 *
 * Commands: F, B, L, R, S (+ diagonals G, I, H, J & optional V<0..255>)
 */

#include "BluetoothSerial.h"

BluetoothSerial SerialBT;

static const char* BT_DEVICE_NAME = "Yash_3641";

#define IN1 5    // Left Front
#define IN2 18
#define IN3 19   // Left Rear
#define IN4 21
#define IN5 13   // Right Front
#define IN6 12
#define IN7 14   // Right Rear
#define IN8 27

// 1 = PWM speed on IN pins, 0 = pure digitalWrite ON/OFF
#define ENABLE_IN_PIN_PWM 1

static const uint32_t PWM_FREQ_HZ   = 20000;
static const uint8_t  PWM_RES_BITS  = 8;
static const float DIAGONAL_RATIO   = 0.35f;

static const int MOTOR_PINS[8] = {IN1, IN2, IN3, IN4, IN5, IN6, IN7, IN8};

uint8_t currentSpeed = 255;
bool wasClientConnected = false;
String speedBuffer = "";
bool readingSpeed = false;

static void initMotorPins() {
#if ENABLE_IN_PIN_PWM == 1
  for (int i = 0; i < 8; i++) {
  #if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
    ledcAttach(MOTOR_PINS[i], PWM_FREQ_HZ, PWM_RES_BITS);
    ledcWrite(MOTOR_PINS[i], 0);
  #else
    ledcSetup(i, PWM_FREQ_HZ, PWM_RES_BITS);
    ledcAttachPin(MOTOR_PINS[i], i);
    ledcWrite(i, 0);
  #endif
  }
#else
  for (int i = 0; i < 8; i++) {
    pinMode(MOTOR_PINS[i], OUTPUT);
    digitalWrite(MOTOR_PINS[i], LOW);
  }
#endif
}

static void writePin(int pinIndex, uint8_t duty) {
#if ENABLE_IN_PIN_PWM == 1
  #if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
    ledcWrite(MOTOR_PINS[pinIndex], duty);
  #else
    ledcWrite(pinIndex, duty);
  #endif
#else
  digitalWrite(MOTOR_PINS[pinIndex], duty > 0 ? HIGH : LOW);
#endif
}

static void setLeftSide(int16_t signedSpeed) {
  int16_t spd = constrain(signedSpeed, -255, 255);
  if (spd > 0) {
    writePin(0, 0); writePin(1, (uint8_t)spd);
    writePin(2, 0); writePin(3, (uint8_t)spd);
  } else if (spd < 0) {
    writePin(0, (uint8_t)(-spd)); writePin(1, 0);
    writePin(2, (uint8_t)(-spd)); writePin(3, 0);
  } else {
    writePin(0, 0); writePin(1, 0);
    writePin(2, 0); writePin(3, 0);
  }
}

static void setRightSide(int16_t signedSpeed) {
  int16_t spd = constrain(signedSpeed, -255, 255);
  if (spd > 0) {
    writePin(4, 0); writePin(5, (uint8_t)spd);
    writePin(6, 0); writePin(7, (uint8_t)spd);
  } else if (spd < 0) {
    writePin(4, (uint8_t)(-spd)); writePin(5, 0);
    writePin(6, (uint8_t)(-spd)); writePin(7, 0);
  } else {
    writePin(4, 0); writePin(5, 0);
    writePin(6, 0); writePin(7, 0);
  }
}

void carStop() { setLeftSide(0); setRightSide(0); Serial.println("Stopped"); }

void carForward() {
  setRightSide(currentSpeed);
  delay(50);
  setLeftSide(currentSpeed);
  Serial.println("Moving Forward");
}

void carBackward() {
  setRightSide(-((int16_t)currentSpeed));
  delay(50);
  setLeftSide(-((int16_t)currentSpeed));
  Serial.println("Moving Backward");
}

void carTurnLeft() {
  setLeftSide(0);
  setRightSide(currentSpeed);
  Serial.println("Turning Left");
}

void carTurnRight() {
  setRightSide(0);
  setLeftSide(currentSpeed);
  Serial.println("Turning Right");
}

void carForwardLeft() {
  setLeftSide((int16_t)(currentSpeed * DIAGONAL_RATIO));
  setRightSide(currentSpeed);
}

void carForwardRight() {
  setLeftSide(currentSpeed);
  setRightSide((int16_t)(currentSpeed * DIAGONAL_RATIO));
}

void carBackwardLeft() {
  setLeftSide(-((int16_t)(currentSpeed * DIAGONAL_RATIO)));
  setRightSide(-((int16_t)currentSpeed));
}

void carBackwardRight() {
  setLeftSide(-((int16_t)currentSpeed));
  setRightSide(-((int16_t)(currentSpeed * DIAGONAL_RATIO)));
}

static void handleSpeedBuffer() {
  if (speedBuffer.length() > 0) {
    long val = speedBuffer.toInt();
    if (val >= 0 && val <= 255) currentSpeed = (uint8_t)val;
  }
  speedBuffer = "";
  readingSpeed = false;
}

void setup() {
  Serial.begin(115200);
  initMotorPins();
  carStop();
  SerialBT.begin(BT_DEVICE_NAME);
  Serial.print("Bluetooth Car Ready: ");
  Serial.println(BT_DEVICE_NAME);
}

void loop() {
  bool clientConnected = SerialBT.hasClient();
  if (clientConnected && !wasClientConnected) {
    wasClientConnected = true;
    carStop();
  } else if (!clientConnected && wasClientConnected) {
    wasClientConnected = false;
    carStop();
  }

  while (SerialBT.available() > 0) {
    char cmd = (char)SerialBT.read();
    if (readingSpeed) {
      if (isDigit(cmd) && speedBuffer.length() < 3) {
        speedBuffer += cmd;
        continue;
      } else {
        handleSpeedBuffer();
        if (cmd == '\n' || cmd == '\r') continue;
      }
    }
    if (cmd == '\n' || cmd == '\r' || cmd == ' ') continue;
    char upper = (char)toupper(cmd);
    if (upper == 'V') { readingSpeed = true; speedBuffer = ""; continue; }
    switch (upper) {
      case 'F': carForward(); break;
      case 'B': carBackward(); break;
      case 'L': carTurnLeft(); break;
      case 'R': carTurnRight(); break;
      case 'G': carForwardLeft(); break;
      case 'I': carForwardRight(); break;
      case 'H': carBackwardLeft(); break;
      case 'J': carBackwardRight(); break;
      case 'S': carStop(); break;
    }
  }
}
""".trimIndent()
}

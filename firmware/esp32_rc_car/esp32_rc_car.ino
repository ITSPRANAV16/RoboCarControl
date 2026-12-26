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
 * Polarity (matches Yash_3641 original sketch):
 *   Forward:  IN1/3/5/7 = LOW,  IN2/4/6/8 = HIGH (50 ms stagger right -> left)
 *   Backward: IN1/3/5/7 = HIGH, IN2/4/6/8 = LOW  (50 ms stagger right -> left)
 *   Left:     Left STOP (LOW/LOW),  Right FORWARD (LOW/HIGH)
 *   Right:    Right STOP (LOW/LOW), Left FORWARD  (LOW/HIGH)
 *   Stop:     All 8 pins LOW
 *
 * Supported Commands:
 *   Single-char: F, B, L, R, S  (and diagonals: G, I, H, J)
 *   Speed (optional): V<0..255>\n  (e.g. V180)
 *
 * Safety:
 *   - All motors initialize LOW (stopped) on boot
 *   - Automatic motor STOP on Bluetooth disconnect & fresh reconnect
 *   - Invalid commands ignored safely
 */

#include "BluetoothSerial.h"

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error "Bluetooth Classic is not enabled in this ESP32 board configuration."
#endif

BluetoothSerial SerialBT;

// ============================================================================
// USER CONFIGURATION
// ============================================================================
static const char* BT_DEVICE_NAME = "Yash_3641";

// Exact 8-pin 4-motor mapping
#define IN1 5    // Left Front
#define IN2 18
#define IN3 19   // Left Rear
#define IN4 21
#define IN5 13   // Right Front
#define IN6 12
#define IN7 14   // Right Rear
#define IN8 27

// Set to 1 to enable PWM speed control directly on the 8 IN pins,
// or 0 for pure digitalWrite ON/OFF matching the original Yash_3641 sketch.
#define ENABLE_IN_PIN_PWM 1

static const uint32_t PWM_FREQ_HZ   = 20000;
static const uint8_t  PWM_RES_BITS  = 8;
static const float DIAGONAL_RATIO   = 0.35f;

static const int MOTOR_PINS[8] = {IN1, IN2, IN3, IN4, IN5, IN6, IN7, IN8};

// ============================================================================
// INTERNAL STATE
// ============================================================================
uint8_t currentSpeed = 255;
bool wasClientConnected = false;
String speedBuffer = "";
bool readingSpeed = false;

// ============================================================================
// PWM / DIGITAL OUTPUT HELPERS (ESP32 Arduino Core 2.x & 3.x compatible)
// ============================================================================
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

// Channel helpers matching Yash_3641 polarity:
//   Forward  => first pin LOW, second pin HIGH
//   Backward => first pin HIGH, second pin LOW
static void setLeftSide(int16_t signedSpeed) {
  int16_t spd = constrain(signedSpeed, -255, 255);
  if (spd > 0) {
    writePin(0, 0);          writePin(1, (uint8_t)spd);   // IN1, IN2 (LF)
    writePin(2, 0);          writePin(3, (uint8_t)spd);   // IN3, IN4 (LR)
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
    writePin(4, 0);          writePin(5, (uint8_t)spd);   // IN5, IN6 (RF)
    writePin(6, 0);          writePin(7, (uint8_t)spd);   // IN7, IN8 (RR)
  } else if (spd < 0) {
    writePin(4, (uint8_t)(-spd)); writePin(5, 0);
    writePin(6, (uint8_t)(-spd)); writePin(7, 0);
  } else {
    writePin(4, 0); writePin(5, 0);
    writePin(6, 0); writePin(7, 0);
  }
}

// ============================================================================
// MOVEMENT FUNCTIONS
// ============================================================================
void carStop() {
  setLeftSide(0);
  setRightSide(0);
  Serial.println("Stopped");
}

void carForward() {
  setRightSide(currentSpeed);
  delay(50);  // Staggered activation (prevents current spike)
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
  Serial.println("Forward Left");
}

void carForwardRight() {
  setLeftSide(currentSpeed);
  setRightSide((int16_t)(currentSpeed * DIAGONAL_RATIO));
  Serial.println("Forward Right");
}

void carBackwardLeft() {
  setLeftSide(-((int16_t)(currentSpeed * DIAGONAL_RATIO)));
  setRightSide(-((int16_t)currentSpeed));
  Serial.println("Backward Left");
}

void carBackwardRight() {
  setLeftSide(-((int16_t)currentSpeed));
  setRightSide(-((int16_t)(currentSpeed * DIAGONAL_RATIO)));
  Serial.println("Backward Right");
}

static void handleSpeedBuffer() {
  if (speedBuffer.length() > 0) {
    long val = speedBuffer.toInt();
    if (val >= 0 && val <= 255) {
      currentSpeed = (uint8_t)val;
      Serial.print("Speed PWM = ");
      Serial.println(currentSpeed);
    }
  }
  speedBuffer = "";
  readingSpeed = false;
}

// ============================================================================
// ARDUINO SETUP & LOOP
// ============================================================================
void setup() {
  Serial.begin(115200);
  initMotorPins();
  carStop();

  if (!SerialBT.begin(BT_DEVICE_NAME)) {
    Serial.println("[ERR] Bluetooth SPP failed to start.");
  } else {
    Serial.print("Bluetooth Car Ready: ");
    Serial.println(BT_DEVICE_NAME);
  }
}

void loop() {
  // Auto-stop safety on Bluetooth connect/disconnect transitions
  bool clientConnected = SerialBT.hasClient();
  if (clientConnected && !wasClientConnected) {
    wasClientConnected = true;
    speedBuffer = "";
    readingSpeed = false;
    carStop();
    Serial.println("[BT] Client connected. Motors held at STOP.");
  } else if (!clientConnected && wasClientConnected) {
    wasClientConnected = false;
    speedBuffer = "";
    readingSpeed = false;
    carStop();
    Serial.println("[BT] Client disconnected. Emergency STOP engaged.");
  }

  while (SerialBT.available() > 0) {
    char cmd = (char)SerialBT.read();

    // Optional speed packet parsing: V<0..255>\n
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
    if (upper == 'V') {
      readingSpeed = true;
      speedBuffer = "";
      continue;
    }

    Serial.println(upper);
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
      default: break;
    }
  }
}

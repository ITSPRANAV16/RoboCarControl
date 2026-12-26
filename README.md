<div align="center">
  <img src="docs/app_logo.jpg" alt="Robo Car Control Logo" width="140" />
  <h1>Robo Car Control</h1>
  <p>
    A <strong>Material 3 Expressive</strong> Android app built with <strong>Kotlin</strong> and <strong>Jetpack Compose</strong> to control a 4-wheel <strong>ESP32-WROOM-32</strong> RC car over <strong>Bluetooth Classic RFCOMM SPP</strong>.
  </p>
  <p>
    <img alt="Android API 26+" src="https://img.shields.io/badge/Android-API%2026%2B%20(Target%2037)-3DDC84?logo=android&logoColor=white" />
    <img alt="Kotlin 2.2.10" src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white" />
    <img alt="Material 3 Expressive" src="https://img.shields.io/badge/Material%203-Expressive%201.5.0-4FD8EB" />
    <img alt="ESP32-WROOM-32" src="https://img.shields.io/badge/ESP32--WROOM--32-Firmware%20v1.1.0-E7352C?logo=espressif&logoColor=white" />
  </p>
</div>

Includes the complete Arduino IDE sketch (`firmware/esp32_rc_car/esp32_rc_car.ino`), an in-app firmware & pin-mapping viewer, hardware wiring guide, protocol spec, and unit tests.

---

## Features

- **Material 3 Expressive UI**:
  - Uses `MaterialExpressiveTheme` with `MotionScheme.expressive()`, Dark robotics dashboard default (`Light` & `System` modes supported), optional Android 12+ dynamic wallpaper colors, adaptive `NavigationSuiteScaffold`, `LoadingIndicator`, segmented connected lists, and spring-animated corner-radius morphing.
- **Bluetooth Classic RFCOMM SPP (`00001101-0000-1000-8000-00805F9B34FB`)**:
  - Paired device discovery and highlighting for default car name **`Yash_3641`** (configurable in Settings).
  - Runtime permissions for Android 12+ (`BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` with `neverForLocation`) and legacy support for Android 8.0–11 (`minSdk 26`).
  - Configurable connection timeout (`3–30 s`), Bluetooth adapter/ACL disconnect monitoring, retry handling, and coroutine-based `Dispatchers.IO` socket management.
- **Multiple Drive Modes & Landscape Cockpit**:
  - **Connected 8-Way D-Pad**: Forward (`F`), Backward (`B`), Left (`L`), Right (`R`), diagonals (`G`, `I`, `H`, `J`), and Stop (`S`) with press-and-hold and configurable **Stop When Released**.
  - **Analog Joystick**: Smooth drag pad with `0.22f` deadzone, 8-sector directional mapping, and optional haptic feedback.
  - **Full-Screen Landscape Cockpit**: Dedicated landscape driving mode (`SENSOR_LANDSCAPE`) with status pill, D-Pad/Joystick toggle, oversized speed slider, and `STOP ALL` button; automatically stops motors and restores orientation on exit.
- **Speed Control & Protocol Customization**:
  - `0–100%` slider smoothly mapped between configurable **Slowest Speed** (`25%` default) and **Top Speed** (`100%` default) into `0–255` PWM (`V<pwm>\n`), with `0%` always outputting `0`.
  - Raw single-byte movement commands by default (`appendNewline = false`) for compatibility with both `v1.1.0` and original `Yash_3641` sketches, plus customizable command characters and a toggle to disable speed packets.
- **In-App ESP32 Code & Wiring Viewer**:
  - Built-in **Car Code (ESP32)** screen (Settings → **Car Setup & Code** → **View & Copy Car Code**) displaying the 8-pin `Yash_3641` GPIO table and full Arduino sketch with one-tap clipboard copy.
- **Honest Telemetry & Safety**:
  - Battery status displays **Unavailable** unless the ESP32 sends real `BAT:<voltage>:<percent>` telemetry (`0.1–30 V`, `0–100%`).
  - Prominent **EMERGENCY STOP** button (transmits dual stop pulses 40 ms apart).
  - Automatic motor stop on fresh connect, manual disconnect, link loss, and app backgrounding (`onStop()`).

---

## Hardware & Protocol Summary

### 8-Pin ESP32-WROOM-32 Motor Mapping (`Yash_3641`)

Matches [`firmware/esp32_rc_car/esp32_rc_car.ino`](firmware/esp32_rc_car/esp32_rc_car.ino) and [`docs/WIRING_AND_HARDWARE.md`](docs/WIRING_AND_HARDWARE.md) (no separate `ENA`/`ENB` pins required):

| Driver Pin | ESP32 GPIO | Wheel |
|---|---|---|
| `IN1` / `IN2` | `GPIO 5` / `GPIO 18` | Left Front |
| `IN3` / `IN4` | `GPIO 19` / `GPIO 21` | Left Rear |
| `IN5` / `IN6` | `GPIO 13` / `GPIO 12` | Right Front |
| `IN7` / `IN8` | `GPIO 14` / `GPIO 27` | Right Rear |

- Set `ENABLE_IN_PIN_PWM` to `1` (default) for 20 kHz 8-bit LEDC PWM directly on the 8 `IN` pins (ESP32 Arduino Core 2.x & 3.x compatible), or `0` for pure digital `HIGH`/`LOW` control.
- `carForward()` and `carBackward()` use a 50 ms right-to-left stagger to reduce startup current spikes.

### Bluetooth Commands

| Command | Action | Notes |
|---|---|---|
| `F` / `B` | Forward / Backward | Sent as raw single ASCII byte by default |
| `L` / `R` | Turn Left / Turn Right | Inner side stopped, outer side forward |
| `G` / `I` | Forward Left / Forward Right | Inner wheels at `35%` (`DIAGONAL_RATIO = 0.35f`) |
| `H` / `J` | Backward Left / Backward Right | Inner wheels at `35%` (`DIAGONAL_RATIO = 0.35f`) |
| `S` | Stop all 4 wheels | Also triggered automatically on connect/disconnect |
| `V<0..255>\n` | Set PWM speed (e.g. `V180\n`) | Optional; disable **Speed Slider Commands** for digital-only firmware |
| `BAT:<V>:<%>` | Incoming battery telemetry (ESP32 → App) | Optional; e.g. `BAT:7.42:81` |

See [`docs/BLUETOOTH_PROTOCOL.md`](docs/BLUETOOTH_PROTOCOL.md) and [`docs/WIRING_AND_HARDWARE.md`](docs/WIRING_AND_HARDWARE.md) for complete details.

---

## Project Architecture (MVVM)

```text
app/src/main/java/com/mythical/robocarcontrol/
├── data/
│   ├── bluetooth/BluetoothConnectionManager.kt
│   └── repository/
│       ├── BluetoothRepository.kt
│       ├── CarControlRepository.kt
│       └── SettingsRepository.kt
├── domain/
│   ├── controller/SpeedMapper.kt
│   └── model/
│       ├── CarModels.kt
│       └── FirmwareCodeProvider.kt
├── ui/
│   ├── components/
│   │   ├── AnalogJoystick.kt
│   │   ├── DirectionalPad.kt
│   │   ├── ExpressiveListComponents.kt
│   │   └── StatusComponents.kt
│   ├── navigation/RoboCarApp.kt
│   ├── screens/
│   │   ├── BluetoothDeviceScreen.kt
│   │   ├── DashboardScreen.kt
│   │   ├── FirmwareCodeScreen.kt
│   │   ├── FullScreenControlScreen.kt
│   │   └── SettingsScreen.kt
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   └── viewmodel/CarControlViewModel.kt
├── utils/BluetoothPermissions.kt
└── MainActivity.kt

app/src/test/java/com/mythical/robocarcontrol/
├── CarProtocolAndSpeedTest.kt
└── ExampleUnitTest.kt

firmware/esp32_rc_car/esp32_rc_car.ino
docs/
├── app_logo.jpg
├── BLUETOOTH_PROTOCOL.md
└── WIRING_AND_HARDWARE.md
```

---

## Tech Stack

- **Android Gradle Plugin:** `9.5.3` • **Gradle Wrapper:** `9.6.0`
- **Kotlin:** `2.2.10` • **Coroutines:** `1.10.2`
- **Jetpack Compose BOM:** `2026.02.01` • **Material 3:** `1.5.0` (with Adaptive Navigation Suite)
- **Navigation Compose:** `2.9.6` • **Lifecycle Compose:** `2.11.1`
- **SDK Levels:** `minSdk 26` • `compileSdk 37` • `targetSdk 37` • Java `11`

---

## Quick Start

1. **Flash ESP32 Firmware**: Verify motor wiring in [`docs/WIRING_AND_HARDWARE.md`](docs/WIRING_AND_HARDWARE.md) and upload [`firmware/esp32_rc_car/esp32_rc_car.ino`](firmware/esp32_rc_car/esp32_rc_car.ino) (or copy the sketch directly from **Settings → View & Copy Car Code** inside the app).
2. **Pair on Android**: Open Android Bluetooth Settings and pair with **`Yash_3641`** (or your custom device name).
3. **Run the App**: Open the project in Android Studio, install on an Android 8.0+ (`API 26+`) device, grant Nearby Devices permission in the **Devices** tab, and tap **Connect**.

---

## Building & Testing

### Run Unit Tests
```powershell
.\gradlew.bat testDebugUnitTest
```

### Build Debug APK
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Build Release APK
```powershell
.\gradlew.bat assembleRelease
```
> **Note:** `app/build.gradle.kts` currently configures `release` with `signingConfigs.getByName("debug")` and R8 optimization (`androidx.**`, `kotlin.**`, `kotlinx.**`) for convenient local device installation. Replace the signing configuration with a dedicated production keystore (or use Android Studio → **Build → Generate Signed Bundle / APK**) before publishing.

---

© TEAM ALPHA — Robo Car Control

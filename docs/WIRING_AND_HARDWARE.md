# Hardware Configuration & Wiring Guide (`Yash_3641`)

## Bluetooth Identity

- **Device Name:** `Yash_3641`
- **Profile:** Bluetooth Classic RFCOMM SPP (`00001101-0000-1000-8000-00805F9B34FB`)

## Exact 8-Pin 4-Motor Mapping

Matches [`firmware/esp32_rc_car/esp32_rc_car.ino`](../firmware/esp32_rc_car/esp32_rc_car.ino) and the in-app **View & Copy ESP32 Code** screen.

| Driver Pin | ESP32-WROOM-32 GPIO | Wheel |
|---|---|---|
| `IN1` | `GPIO 5` | Left Front |
| `IN2` | `GPIO 18` | Left Front |
| `IN3` | `GPIO 19` | Left Rear |
| `IN4` | `GPIO 21` | Left Rear |
| `IN5` | `GPIO 13` | Right Front |
| `IN6` | `GPIO 12` | Right Front |
| `IN7` | `GPIO 14` | Right Rear |
| `IN8` | `GPIO 27` | Right Rear |

No separate `ENA` / `ENB` PWM pins are required. Speed control (`ENABLE_IN_PIN_PWM = 1`) applies LEDC PWM directly on the 8 `IN` pins, or set `ENABLE_IN_PIN_PWM = 0` for pure digital `HIGH`/`LOW` matching the original `Yash_3641` sketch.

## Movement Polarity

| Command | Action | Left Side (`IN1/2`, `IN3/4`) | Right Side (`IN5/6`, `IN7/8`) |
|---|---|---|---|
| `F` | Forward | `LOW / HIGH` | `LOW / HIGH` (50 ms lead) |
| `B` | Backward | `HIGH / LOW` | `HIGH / LOW` (50 ms lead) |
| `L` | Turn Left | `LOW / LOW` (STOP) | `LOW / HIGH` (FWD) |
| `R` | Turn Right | `LOW / HIGH` (FWD) | `LOW / LOW` (STOP) |
| `S` | Stop | `LOW / LOW` | `LOW / LOW` |

## Safety Notes

1. **Common Ground:** Connect motor driver battery `GND` to ESP32 `GND`.
2. **Power:** Do not feed raw motor battery voltage (> 5V) directly into ESP32 `3V3`.
3. **Auto-Stop:** Firmware automatically calls `carStop()` on boot, on reconnect, and whenever Bluetooth disconnects.
4. **First Test:** Keep wheels elevated when testing direction polarity after flashing.

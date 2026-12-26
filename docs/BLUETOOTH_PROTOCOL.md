# Bluetooth Classic SPP Command Protocol (`Yash_3641`)

## Transport

- **Profile:** Bluetooth Classic RFCOMM Serial Port Profile (SPP)
- **UUID:** `00001101-0000-1000-8000-00805F9B34FB`
- **Default Device Name:** `Yash_3641`

## Single-Character Basic Commands

Sent as **raw ASCII single bytes** by default (`appendNewline = false`) so both the upgraded `v1.1.0` firmware and the original `Yash_3641` `SerialBT.read()` sketch respond cleanly:

| Command | Action |
|---|---|
| `F` | Forward (staggered right → left) |
| `B` | Backward (staggered right → left) |
| `L` | Turn Left (left stopped, right forward) |
| `R` | Turn Right (right stopped, left forward) |
| `S` | Stop all 4 wheels |

## Extended Commands (Firmware `v1.1.0`)

| Command | Action |
|---|---|
| `G` | Forward Left (inner wheels 35%) |
| `I` | Forward Right (inner wheels 35%) |
| `H` | Backward Left (inner wheels 35%) |
| `J` | Backward Right (inner wheels 35%) |
| `V<0..255>\n` | Set PWM speed (e.g. `V180\n`) |

> For an unmodified pure-digital `Yash_3641` board, disable **Send Speed Commands (V0–V255)** in **Settings → Motor Control Preferences**.

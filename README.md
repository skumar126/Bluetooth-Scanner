# BLE Scanner (Android / Kotlin)

A small Jetpack Compose Android app that scans for nearby Bluetooth Low Energy (BLE) devices and shows their name, MAC address, and signal strength (RSSI).

## Features

- Requests the correct Bluetooth permissions for Android 12+ (`BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`) and Android 11 and below (`ACCESS_FINE_LOCATION`).
- Prompts the user to enable Bluetooth if it is off.
- Starts/stops a low-latency BLE scan and deduplicates devices by MAC address.
- Sorts devices by strongest signal first and refreshes RSSI as advertisements arrive.
- Filters the list by device name or MAC address and clears the results.
- Handles scan failures and permission denials with an in-app snackbar message.
- Follows the device's Day/Night theme automatically (app colors and system bars).

## Requirements

- Android Studio with Android SDK Platform 36 and Build Tools 36.0.0 (or newer).
- JDK 17 or newer.
- A physical Android device with BLE support. BLE scanning does not work reliably on the emulator.

## Build and run

```bash
git clone https://github.com/skumar126/Bluetooth-Scanner.git
cd Bluetooth-Scanner
./gradlew assembleDebug
```

Install the APK from `app/build/outputs/apk/debug/app-debug.apk`, or open the project in Android Studio and run the `app` configuration on your device.

## How it works

- `BleScannerManager` wraps `BluetoothLeScanner`, owns the `ScanCallback`, and centralizes permission/Bluetooth state checks.
- `ScannerViewModel` stores scan results in a `StateFlow` and exposes scanning state and user-facing messages.
- `ScannerScreen` is the Compose UI: status card, start/stop control, filter field, and device list.
- `MainActivity` launches the runtime permission and "enable Bluetooth" system dialogs and passes results back to the ViewModel.

## Permissions

Declared in `app/src/main/AndroidManifest.xml`:

| API level | Permissions requested at runtime |
| --- | --- |
| 31+ (Android 12+) | `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` |
| 30 and below | `ACCESS_FINE_LOCATION` |

`BLUETOOTH_SCAN` uses `neverForLocation` because this app does not derive location from BLE advertisements. Location is still required on older Android versions by the platform.

## Troubleshooting

- **"Bluetooth permissions were denied"**: allow the permissions in Android Settings → Apps → BLE Scanner → Permissions, then tap Start scan again.
- **No devices appear**: make sure Bluetooth is on, the device is not in airplane mode with Bluetooth disabled, and nearby BLE peripherals are advertising. Some devices only advertise while paired/connected to another device.
- **Scan fails immediately**: toggle Bluetooth off and on, then restart the app. Some phones throttle repeated scans.
- **App installs but has no launcher icon**: ensure you installed the `debug` APK and that the device supports BLE (`android.hardware.bluetooth_le`).

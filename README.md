# BLE Scanner (Kotlin Multiplatform)

A small Compose Multiplatform app that scans for nearby Bluetooth Low Energy (BLE) devices and shows their name, address, and signal strength (RSSI). The UI and scan logic are shared between Android and iOS; only the Bluetooth implementation is platform-specific.

## Features

- Requests the correct Bluetooth permissions for Android 12+ (`BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`) and Android 11 and below (`ACCESS_FINE_LOCATION`).
- Prompts the user to enable Bluetooth if it is off.
- Starts/stops a low-latency BLE scan and deduplicates devices by MAC address.
- Sorts devices by strongest signal first and refreshes RSSI as advertisements arrive.
- Filters the list by device name or MAC address and clears the results.
- Handles scan failures and permission denials with an in-app snackbar message.
- Follows the device's Day/Night theme automatically (app colors and system bars).
- Shared Kotlin codebase for Android and iOS (Compose Multiplatform UI + shared ViewModel).

## Project structure

- `shared/src/commonMain` — models, device classifier, scanner abstraction, ViewModel, settings and Compose UI.
- `shared/src/androidMain` — Android BLE scanner (`BluetoothLeScanner`) and SharedPreferences-backed settings.
- `shared/src/iosMain` — iOS BLE scanner (CoreBluetooth), NSUserDefaults-backed settings and the Compose view controller.
- `app/` — thin Android application shell (permissions, Bluetooth-enable dialog, edge-to-edge).
- `iosApp/` — SwiftUI shell and Xcode project that hosts the shared Compose UI.

## Requirements

- Android Studio with Android SDK Platform 36 and Build Tools 36.0.0 (or newer).
- JDK 17 or newer.
- Xcode 16+ (on macOS) to build and run the iOS app on a device or simulator.
- A physical device with BLE support. BLE scanning does not work reliably on emulators.

## Build and run

Android:

```bash
./gradlew :app:assembleDebug
```

Install the APK from `app/build/outputs/apk/debug/app-debug.apk`, or open the project in Android Studio and run the `app` configuration.

iOS:

1. Open `iosApp/iosApp.xcodeproj` in Xcode.
2. Select the `iosApp` target and a device or simulator, then press Run.
3. The "Build Kotlin framework" script phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, which builds the shared framework for the selected target.

You can also compile the iOS Kotlin sources directly with `./gradlew :shared:compileKotlinIosSimulatorArm64` (linking the framework still requires Xcode).

## How it works

- `AndroidBleScanner` / `IosBleScanner` implement the shared `BleScanner` interface with `BluetoothLeScanner` / CoreBluetooth.
- `ScannerViewModel` (common) stores scan results in a `StateFlow` and exposes scanning state and user-facing messages.
- `ScannerScreen` / `SettingsScreen` (common) are the Compose UI: status card, start/stop control, filter field and device list.
- `MainActivity` (Android) launches the runtime permission and "enable Bluetooth" dialogs; iOS prompts for Bluetooth via its Info.plist usage description.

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

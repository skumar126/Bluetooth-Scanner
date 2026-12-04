package com.skumar.bluetoothscanner.ble

/**
 * Platform-neutral BLE advertisement. On Android [identifier] is the MAC address; on iOS it is
 * the peripheral's UUID, which is stable for a given device while the app is installed.
 */
data class ScanRecord(
    val identifier: String,
    val name: String?,
    val rssi: Int,
    val serviceUuids: List<String>,
    val advertisingBytes: ByteArray?,
)

/** Implemented by `androidMain` (BluetoothLeScanner) and `iosMain` (CoreBluetooth). */
interface BleScanner {
    val isBluetoothEnabled: Boolean
    val hasRequiredPermissions: Boolean

    fun startScan(onResult: (ScanRecord) -> Unit, onError: (String) -> Unit): Boolean
    fun stopScan()
}

/** Small key/value store for user settings, backed by SharedPreferences / NSUserDefaults. */
interface SettingsStore {
    fun getInt(key: String, default: Int): Int
    fun setInt(key: String, value: Int)
    fun getString(key: String, default: String): String
    fun setString(key: String, value: String)
}

/**
 * Platform hooks. Android passes its `Context`; iOS passes `null`.
 */
expect class PlatformComponents(platformContext: Any?) {
    val bleScanner: BleScanner
    val settings: SettingsStore
}

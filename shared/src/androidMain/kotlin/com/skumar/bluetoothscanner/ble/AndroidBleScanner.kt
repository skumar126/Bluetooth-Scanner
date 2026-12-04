package com.skumar.bluetoothscanner.ble

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Android implementation of [BleScanner] using BluetoothLeScanner. */
class AndroidBleScanner(context: Context) : BleScanner {

    private val appContext = context.applicationContext
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    override val isBluetoothEnabled: Boolean
        get() = adapter?.isEnabled == true

    val requiredPermissions: Array<String>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    override val hasRequiredPermissions: Boolean
        get() = requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
        }

    override fun startScan(
        onResult: (ScanRecord) -> Unit,
        onError: (String) -> Unit,
    ): Boolean {
        if (isScanning) return true

        if (!hasRequiredPermissions) {
            onError("Bluetooth permissions are required to scan for devices.")
            return false
        }

        val leScanner = adapter?.bluetoothLeScanner
        if (leScanner == null) {
            onError("BLE is not supported on this device.")
            return false
        }

        if (!isBluetoothEnabled) {
            onError("Bluetooth is turned off. Enable it to scan for devices.")
            return false
        }

        this.onResult = onResult
        this.onError = onError
        this.scanner = leScanner

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        return try {
            leScanner.startScan(null, settings, scanCallback)
            isScanning = true
            true
        } catch (_: SecurityException) {
            onError("Permission denied while starting the scan.")
            reset()
            false
        }
    }

    override fun stopScan() {
        try {
            if (isScanning) scanner?.stopScan(scanCallback)
        } catch (_: SecurityException) {
            // Permissions may have been revoked while the scan was running.
        } finally {
            reset()
        }
    }

    private fun reset() {
        scanner = null
        onResult = null
        onError = null
        isScanning = false
    }

    private var scanner: BluetoothLeScanner? = null
    private var isScanning = false
    private var onResult: ((ScanRecord) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    private val scanCallback = object : ScanCallback() {

        override fun onScanResult(callbackType: Int, result: android.bluetooth.le.ScanResult) {
            result.toScanRecord()?.let { onResult?.invoke(it) }
        }

        override fun onBatchScanResults(results: MutableList<android.bluetooth.le.ScanResult>) {
            results.forEach { result -> result.toScanRecord()?.let { onResult?.invoke(it) } }
        }

        override fun onScanFailed(errorCode: Int) {
            val message = when (errorCode) {
                ScanCallback.SCAN_FAILED_ALREADY_STARTED -> "A BLE scan is already running."
                ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED ->
                    "Bluetooth could not start the scan. Try turning Bluetooth off and on."
                ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED -> "BLE scanning is not supported on this device."
                ScanCallback.SCAN_FAILED_INTERNAL_ERROR -> "An internal Bluetooth error stopped the scan."
                else -> "BLE scan failed (error code $errorCode)."
            }

            val errorHandler = onError
            reset()
            errorHandler?.invoke(message)
        }
    }

    private fun android.bluetooth.le.ScanResult.toScanRecord(): ScanRecord? {
        val address = device.address ?: return null
        val deviceName = try {
            device.name
        } catch (_: SecurityException) {
            null
        }
        return ScanRecord(
            identifier = address,
            name = deviceName,
            rssi = rssi,
            serviceUuids = scanRecord?.serviceUuids?.map { it.toString() } ?: emptyList(),
            advertisingBytes = scanRecord?.bytes,
        )
    }
}

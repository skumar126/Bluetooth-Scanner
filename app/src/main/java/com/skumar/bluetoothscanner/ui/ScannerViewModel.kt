package com.skumar.bluetoothscanner.ui

import android.app.Application
import android.bluetooth.le.ScanResult
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.skumar.bluetoothscanner.ble.BleScannerManager
import com.skumar.bluetoothscanner.model.LeDevice
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val bleScanner = BleScannerManager(application)
    private val devicesById = LinkedHashMap<String, LeDevice>()

    private val _devices = MutableStateFlow<List<LeDevice>>(emptyList())
    val devices: StateFlow<List<LeDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _permissionGranted = MutableStateFlow(bleScanner.hasRequiredPermissions())
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _bluetoothEnabled = MutableStateFlow(bleScanner.isBluetoothEnabled)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun notify(message: String) = sendMessage(message)

    /** Re-read the permission and Bluetooth state after returning from a system dialog. */
    fun refreshState() {
        _permissionGranted.value = bleScanner.hasRequiredPermissions()
        _bluetoothEnabled.value = bleScanner.isBluetoothEnabled
    }

    fun startScan() {
        refreshState()

        if (!_permissionGranted.value) {
            sendMessage("Grant Bluetooth permissions to start scanning.")
            return
        }
        if (!_bluetoothEnabled.value) {
            sendMessage("Turn on Bluetooth to start scanning.")
            return
        }

        val started = bleScanner.startScan(
            onResult = ::handleScanResult,
            onError = { message ->
                _isScanning.value = false
                sendMessage(message)
            },
        )

        _isScanning.value = started
        if (started) sendMessage("Scanning for nearby BLE devices…")
    }

    fun stopScan() {
        bleScanner.stopScan()
        _isScanning.value = false
        sendMessage("Scan stopped.")
    }

    fun clearDevices() {
        devicesById.clear()
        _devices.value = emptyList()
        sendMessage("Device list cleared.")
    }

    private fun handleScanResult(result: ScanResult) {
        val address = result.device.address ?: return
        val name = try {
            result.device.name
        } catch (_: SecurityException) {
            null
        }
        val previous = devicesById[address]

        val device = LeDevice(
            address = address,
            name = name?.takeIf { it.isNotBlank() } ?: previous?.name,
            rssi = result.rssi,
            lastSeenMillis = System.currentTimeMillis(),
            serviceUuids = result.scanRecord?.serviceUuids?.map { it.toString() }
                ?: previous?.serviceUuids
                ?: emptyList(),
        )

        devicesById[address] = device
        _devices.value = devicesById.values.sortedByDescending { it.rssi }
    }

    private fun sendMessage(message: String) {
        viewModelScope.launch {
            _messages.emit(message)
        }
    }

    override fun onCleared() {
        bleScanner.stopScan()
        super.onCleared()
    }
}

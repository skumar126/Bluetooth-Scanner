package com.skumar.bluetoothscanner.ui

import android.app.Application
import android.bluetooth.le.ScanResult
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.skumar.bluetoothscanner.ble.BleScannerManager
import com.skumar.bluetoothscanner.model.DeviceClassifier
import com.skumar.bluetoothscanner.model.DeviceOs
import com.skumar.bluetoothscanner.model.DeviceType
import com.skumar.bluetoothscanner.model.LeDevice
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SortMode { SIGNAL, TRUST }

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        /** BLE can emit hundreds of adverts per second; repaint at most 4x per second. */
        private const val UI_UPDATE_INTERVAL_MS = 250L
    }

    private val bleScanner = BleScannerManager(application)
    private val devicesById = LinkedHashMap<String, LeDevice>()

    // Adverts are parsed and deduplicated off the main thread. Newest packets win if the
    // consumer falls behind, since the UI only needs the most recent value per device.
    private val scanResults = Channel<ScanResult>(
        capacity = 512,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    init {
        viewModelScope.launch(Dispatchers.Default) {
            for (result in scanResults) {
                handleScanResult(result)
                scheduleDevicePublish()
            }
        }
    }

    private val prefs = application.getSharedPreferences("scan_settings", Context.MODE_PRIVATE)

    private val _devices = MutableStateFlow<List<LeDevice>>(emptyList())
    val devices: StateFlow<List<LeDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _permissionGranted = MutableStateFlow(bleScanner.hasRequiredPermissions())
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _bluetoothEnabled = MutableStateFlow(bleScanner.isBluetoothEnabled)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    private val _scanDurationSeconds = MutableStateFlow(prefs.getInt("scan_duration_seconds", 30))
    val scanDurationSeconds: StateFlow<Int> = _scanDurationSeconds.asStateFlow()

    private val _sortMode = MutableStateFlow(
        runCatching { SortMode.valueOf(prefs.getString("sort_mode", SortMode.SIGNAL.name)!!) }
            .getOrDefault(SortMode.SIGNAL)
    )
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    private val _filter = MutableStateFlow("")
    val filter: StateFlow<String> = _filter.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var scanTimerJob: Job? = null
    private var publishJob: Job? = null

    fun notify(message: String) = sendMessage(message)

    fun setScanDuration(seconds: Int) {
        val value = seconds.coerceAtLeast(0)
        _scanDurationSeconds.value = value
        prefs.edit().putInt("scan_duration_seconds", value).apply()
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
        prefs.edit().putString("sort_mode", mode.name).apply()
        publishDevices()
    }

    fun setFilter(query: String) {
        _filter.value = query
    }

    /** Coalesce bursts of adverts into a single, trailing UI update. */
    private fun scheduleDevicePublish() {
        if (publishJob?.isActive == true) return
        publishJob = viewModelScope.launch(Dispatchers.Default) {
            delay(UI_UPDATE_INTERVAL_MS)
            publishDevices()
        }
    }

    private fun publishDevices() {
        val sorted = synchronized(devicesById) {
            devicesById.values.sortedWith(
                when (_sortMode.value) {
                    SortMode.SIGNAL -> compareByDescending<LeDevice> { it.rssi }
                    SortMode.TRUST -> compareByDescending<LeDevice> { it.trustScore }
                        .thenByDescending { it.rssi }
                }
            )
        }
        _devices.value = sorted
    }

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
            onResult = { result -> scanResults.trySend(result) },
            onError = { message ->
                cancelScanTimer()
                _isScanning.value = false
                sendMessage(message)
            },
        )

        _isScanning.value = started
        if (started) {
            sendMessage("Scanning for nearby BLE devices…")
            scheduleScanTimer()
        }
    }

    fun stopScan() {
        cancelScanTimer()
        bleScanner.stopScan()
        _isScanning.value = false
        sendMessage("Scan stopped.")
    }

    private fun scheduleScanTimer() {
        cancelScanTimer()
        val seconds = _scanDurationSeconds.value
        if (seconds <= 0) return
        scanTimerJob = viewModelScope.launch {
            delay(seconds * 1000L)
            if (_isScanning.value) {
                bleScanner.stopScan()
                _isScanning.value = false
                sendMessage("Scan stopped automatically after $seconds seconds.")
            }
        }
    }

    private fun cancelScanTimer() {
        scanTimerJob?.cancel()
        scanTimerJob = null
    }

    fun clearDevices() {
        publishJob?.cancel()
        publishJob = null
        synchronized(devicesById) { devicesById.clear() }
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
        val now = System.currentTimeMillis()

        synchronized(devicesById) {
            val previous = devicesById[address]
            val deviceName = name?.takeIf { it.isNotBlank() } ?: previous?.name
            val serviceUuids = result.scanRecord?.serviceUuids?.map { it.toString() }
                ?: previous?.serviceUuids
                ?: emptyList()
            val appearance = DeviceClassifier.appearanceFromAdvertisingData(result.scanRecord?.bytes)
            val manufacturerIds = buildSet {
                result.scanRecord?.manufacturerSpecificData?.let { data ->
                    for (index in 0 until data.size()) add(data.keyAt(index))
                }
            }

            val classifiedType = DeviceClassifier.classify(deviceName, serviceUuids, appearance)
            // Advertisements are intermittent: keep the last known type instead of flickering
            // back to UNKNOWN when a later packet omits the name or appearance.
            val deviceType = if (classifiedType == DeviceType.UNKNOWN) {
                previous?.deviceType ?: DeviceType.UNKNOWN
            } else {
                classifiedType
            }
            val classifiedOs = DeviceClassifier.classifyOs(deviceName, manufacturerIds, serviceUuids)
            val deviceOs = if (classifiedOs == DeviceOs.UNKNOWN) {
                previous?.deviceOs ?: DeviceOs.UNKNOWN
            } else {
                classifiedOs
            }

            devicesById[address] = LeDevice(
                address = address,
                name = deviceName,
                rssi = result.rssi,
                lastSeenMillis = now,
                firstSeenMillis = previous?.firstSeenMillis ?: now,
                seenCount = (previous?.seenCount ?: 0) + 1,
                serviceUuids = serviceUuids,
                deviceType = deviceType,
                deviceOs = deviceOs,
                appearance = if (appearance != 0) appearance else previous?.appearance ?: 0,
            )
        }
    }

    private fun sendMessage(message: String) {
        viewModelScope.launch {
            _messages.emit(message)
        }
    }

    override fun onCleared() {
        cancelScanTimer()
        publishJob?.cancel()
        scanResults.close()
        bleScanner.stopScan()
        super.onCleared()
    }
}

package com.skumar.bluetoothscanner.ui

import com.skumar.bluetoothscanner.ble.BleScanner
import com.skumar.bluetoothscanner.ble.ScanRecord
import com.skumar.bluetoothscanner.ble.SettingsStore
import com.skumar.bluetoothscanner.model.DeviceClassifier
import com.skumar.bluetoothscanner.model.DeviceType
import com.skumar.bluetoothscanner.model.LeDevice
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

enum class SortMode { SIGNAL, TRUST }

/** Shared between Android and iOS. Holds no platform-specific imports. */
@OptIn(kotlin.time.ExperimentalTime::class)
class ScannerViewModel(
    private val bleScanner: BleScanner,
    private val settings: SettingsStore,
) {
    companion object {
        /** BLE can emit hundreds of adverts per second; repaint at most 4x per second. */
        private const val UI_UPDATE_INTERVAL_MS = 250L
        private const val KEY_SCAN_DURATION = "scan_duration_seconds"
        private const val KEY_SORT_MODE = "sort_mode"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val devicesLock = SynchronizedObject()
    private val devicesById = LinkedHashMap<String, LeDevice>()

    // Adverts are parsed and deduplicated off the main thread. Newest packets win if the
    // consumer falls behind, since the UI only needs the most recent value per device.
    private val scanResults = Channel<ScanRecord>(
        capacity = 512,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    init {
        scope.launch {
            for (record in scanResults) {
                handleScanResult(record)
                scheduleDevicePublish()
            }
        }
    }

    private val _devices = MutableStateFlow<List<LeDevice>>(emptyList())
    val devices: StateFlow<List<LeDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _permissionGranted = MutableStateFlow(bleScanner.hasRequiredPermissions)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _bluetoothEnabled = MutableStateFlow(bleScanner.isBluetoothEnabled)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    private val _scanDurationSeconds = MutableStateFlow(settings.getInt(KEY_SCAN_DURATION, 30))
    val scanDurationSeconds: StateFlow<Int> = _scanDurationSeconds.asStateFlow()

    private val _sortMode = MutableStateFlow(
        runCatching { SortMode.valueOf(settings.getString(KEY_SORT_MODE, SortMode.SIGNAL.name)) }
            .getOrDefault(SortMode.SIGNAL),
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
        settings.setInt(KEY_SCAN_DURATION, value)
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
        settings.setString(KEY_SORT_MODE, mode.name)
        publishDevices()
    }

    fun setFilter(query: String) {
        _filter.value = query
    }

    /** Coalesce bursts of adverts into a single, trailing UI update. */
    private fun scheduleDevicePublish() {
        if (publishJob?.isActive == true) return
        publishJob = scope.launch(Dispatchers.Default) {
            delay(UI_UPDATE_INTERVAL_MS)
            publishDevices()
        }
    }

    private fun publishDevices() {
        val sorted = synchronized(devicesLock) {
            devicesById.values.sortedWith(
                when (_sortMode.value) {
                    SortMode.SIGNAL -> compareByDescending<LeDevice> { it.rssi }
                    SortMode.TRUST -> compareByDescending<LeDevice> { it.trustScore }
                        .thenByDescending { it.rssi }
                },
            )
        }
        _devices.value = sorted
    }

    /** Re-read the permission and Bluetooth state after returning from a system dialog. */
    fun refreshState() {
        _permissionGranted.value = bleScanner.hasRequiredPermissions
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
            onResult = { record -> scanResults.trySend(record) },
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
        scanTimerJob = scope.launch {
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
        synchronized(devicesLock) { devicesById.clear() }
        _devices.value = emptyList()
        sendMessage("Device list cleared.")
    }

    private fun handleScanResult(record: ScanRecord) {
        val now = Clock.System.now().toEpochMilliseconds()
        synchronized(devicesLock) {
            val previous = devicesById[record.identifier]
            val deviceName = record.name?.takeIf { it.isNotBlank() } ?: previous?.name
            val serviceUuids = record.serviceUuids.takeIf { it.isNotEmpty() }
                ?: previous?.serviceUuids
                ?: emptyList()
            val appearance = DeviceClassifier.appearanceFromAdvertisingData(record.advertisingBytes)

            val classifiedType = DeviceClassifier.classify(deviceName, serviceUuids, appearance)
            // Advertisements are intermittent: keep the last known type instead of flickering
            // back to UNKNOWN when a later packet omits the name or appearance.
            val deviceType = if (classifiedType == DeviceType.UNKNOWN) {
                previous?.deviceType ?: DeviceType.UNKNOWN
            } else {
                classifiedType
            }

            devicesById[record.identifier] = LeDevice(
                address = record.identifier,
                name = deviceName,
                rssi = record.rssi,
                lastSeenMillis = now,
                firstSeenMillis = previous?.firstSeenMillis ?: now,
                seenCount = (previous?.seenCount ?: 0) + 1,
                serviceUuids = serviceUuids,
                deviceType = deviceType,
                appearance = if (appearance != 0) appearance else previous?.appearance ?: 0,
            )
        }
    }

    private fun sendMessage(message: String) {
        scope.launch {
            _messages.emit(message)
        }
    }

    /** Call when the UI is disposed so scans and timers do not outlive the screen. */
    fun close() {
        cancelScanTimer()
        publishJob?.cancel()
        scanResults.close()
        bleScanner.stopScan()
        scope.cancel()
    }
}

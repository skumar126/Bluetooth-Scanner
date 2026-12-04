package com.skumar.bluetoothscanner.ble

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreBluetooth.CBAdvertisementDataLocalNameKey
import platform.CoreBluetooth.CBAdvertisementDataServiceUUIDsKey
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerDelegateProtocol
import platform.CoreBluetooth.CBCentralManagerScanOptionAllowDuplicatesKey
import platform.CoreBluetooth.CBManagerStatePoweredOff
import platform.CoreBluetooth.CBManagerStatePoweredOn
import platform.CoreBluetooth.CBManagerStateUnauthorized
import platform.CoreBluetooth.CBManagerStateUnsupported
import platform.CoreBluetooth.CBPeripheral
import platform.CoreBluetooth.CBUUID
import platform.Foundation.NSNumber
import platform.darwin.NSObject

/** iOS implementation of [BleScanner] backed by CoreBluetooth. */
@OptIn(ExperimentalForeignApi::class)
class IosBleScanner : BleScanner {

    private var onResult: ((ScanRecord) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null
    private var scanning = false

    private val delegate = object : NSObject(), CBCentralManagerDelegateProtocol {

        override fun centralManagerDidUpdateState(central: CBCentralManager) {
            when (central.state) {
                CBManagerStatePoweredOff -> notifyError("Bluetooth is turned off. Enable it to scan for devices.")
                CBManagerStateUnauthorized -> notifyError("Bluetooth permission was denied in iOS Settings.")
                CBManagerStateUnsupported -> notifyError("BLE scanning is not supported on this device.")
                else -> Unit
            }
        }

        override fun centralManager(
            central: CBCentralManager,
            didDiscoverPeripheral: CBPeripheral,
            advertisementData: Map<Any?, *>,
            RSSI: NSNumber,
        ) {
            val identifier = didDiscoverPeripheral.identifier.UUIDString
            val name = (advertisementData[CBAdvertisementDataLocalNameKey] as? String)
                ?: didDiscoverPeripheral.name
            val uuids = (advertisementData[CBAdvertisementDataServiceUUIDsKey] as? List<*>)
                ?.mapNotNull { (it as? CBUUID)?.UUIDString }
                ?: emptyList()

            onResult?.invoke(
                ScanRecord(
                    identifier = identifier,
                    name = name,
                    rssi = RSSI.intValue,
                    serviceUuids = uuids,
                    advertisingBytes = null,
                ),
            )
        }
    }

    private val centralManager = CBCentralManager(delegate = delegate, queue = null)

    override val isBluetoothEnabled: Boolean
        get() = centralManager.state == CBManagerStatePoweredOn

    /** iOS asks for Bluetooth access automatically via NSBluetoothAlwaysUsageDescription. */
    override val hasRequiredPermissions: Boolean
        get() = true

    override fun startScan(
        onResult: (ScanRecord) -> Unit,
        onError: (String) -> Unit,
    ): Boolean {
        if (scanning) return true

        if (!isBluetoothEnabled) {
            onError("Bluetooth is unavailable. Turn it on to scan for devices.")
            return false
        }

        this.onResult = onResult
        this.onError = onError
        this.scanning = true

        centralManager.scanForPeripheralsWithServices(
            serviceUUIDs = null,
            options = mapOf<Any?, Any?>(CBCentralManagerScanOptionAllowDuplicatesKey to true),
        )
        return true
    }

    override fun stopScan() {
        centralManager.stopScan()
        scanning = false
        onResult = null
        onError = null
    }

    private fun notifyError(message: String) {
        val handler = onError
        scanning = false
        handler?.invoke(message)
    }
}

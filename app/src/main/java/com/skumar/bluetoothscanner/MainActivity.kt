package com.skumar.bluetoothscanner

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.skumar.bluetoothscanner.ble.AndroidBleScanner
import com.skumar.bluetoothscanner.ble.PlatformComponents
import com.skumar.bluetoothscanner.ui.ScannerApp
import com.skumar.bluetoothscanner.ui.ScannerViewModel

class MainActivity : ComponentActivity() {

    private val components by lazy { PlatformComponents(this) }
    private val viewModel by lazy { ScannerViewModel(components.bleScanner, components.settings) }
    private val requiredPermissions by lazy {
        (components.bleScanner as AndroidBleScanner).requiredPermissions
    }

    private var startScanAfterResult = false

    private val requestPermissions: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            viewModel.refreshState()
            if (startScanAfterResult) {
                if (results.values.all { it }) {
                    viewModel.startScan()
                } else {
                    viewModel.notify("Bluetooth permissions were denied.")
                }
            }
            startScanAfterResult = false
        }

    private val enableBluetooth: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.refreshState()
            if (startScanAfterResult) {
                if (viewModel.bluetoothEnabled.value) {
                    viewModel.startScan()
                } else {
                    viewModel.notify("Bluetooth is still off.")
                }
            }
            startScanAfterResult = false
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Let the system bars follow the device's Day/Night theme as well.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            ScannerApp(
                viewModel = viewModel,
                onRequestPermissions = {
                    startScanAfterResult = true
                    requestPermissions.launch(requiredPermissions)
                },
                onEnableBluetooth = {
                    startScanAfterResult = true
                    enableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState()
    }
}

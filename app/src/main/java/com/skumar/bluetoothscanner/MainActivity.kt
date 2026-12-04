package com.skumar.bluetoothscanner

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import com.skumar.bluetoothscanner.ble.BleScannerManager
import com.skumar.bluetoothscanner.ui.ScannerScreen
import com.skumar.bluetoothscanner.ui.ScannerViewModel
import com.skumar.bluetoothscanner.ui.SettingsScreen
import com.skumar.bluetoothscanner.ui.theme.BluetoothScannerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ScannerViewModel by lazy {
        ViewModelProvider(this).get(ScannerViewModel::class.java)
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

        val requiredPermissions = BleScannerManager(this).requiredPermissions

        setContent {
            BluetoothScannerTheme {
                var showSettings by remember { mutableStateOf(false) }
                if (showSettings) {
                    SettingsScreen(
                        viewModel = viewModel,
                        onBack = { showSettings = false },
                    )
                } else {
                    ScannerScreen(
                        viewModel = viewModel,
                        onRequestPermissions = {
                            startScanAfterResult = true
                            requestPermissions.launch(requiredPermissions)
                        },
                        onEnableBluetooth = {
                            startScanAfterResult = true
                            enableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        },
                        onOpenSettings = { showSettings = true },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState()
    }
}

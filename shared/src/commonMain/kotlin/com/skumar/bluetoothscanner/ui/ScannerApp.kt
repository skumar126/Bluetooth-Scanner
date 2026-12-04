package com.skumar.bluetoothscanner.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.skumar.bluetoothscanner.ble.PlatformComponents
import com.skumar.bluetoothscanner.ui.theme.BluetoothScannerTheme

/** Shared entry point used by both the Android activity and the iOS view controller. */
@Composable
fun ScannerApp(
    viewModel: ScannerViewModel,
    onRequestPermissions: () -> Unit = {},
    onEnableBluetooth: () -> Unit = {},
) {
    LaunchedEffect(Unit) { viewModel.refreshState() }
    DisposableEffect(viewModel) {
        onDispose { viewModel.close() }
    }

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
                onRequestPermissions = onRequestPermissions,
                onEnableBluetooth = onEnableBluetooth,
                onOpenSettings = { showSettings = true },
            )
        }
    }
}

/** Convenience overload for platforms that do not need to keep a ViewModel reference. */
@Composable
fun ScannerApp(
    platformContext: Any? = null,
    onRequestPermissions: () -> Unit = {},
    onEnableBluetooth: () -> Unit = {},
) {
    val components = remember { PlatformComponents(platformContext) }
    val viewModel = remember { ScannerViewModel(components.bleScanner, components.settings) }
    ScannerApp(
        viewModel = viewModel,
        onRequestPermissions = onRequestPermissions,
        onEnableBluetooth = onEnableBluetooth,
    )
}

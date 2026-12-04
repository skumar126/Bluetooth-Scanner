package com.skumar.bluetoothscanner.ui

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Hosts the shared Compose UI inside a native iOS view controller. */
fun AppViewController(): UIViewController = ComposeUIViewController {
    ScannerApp()
}

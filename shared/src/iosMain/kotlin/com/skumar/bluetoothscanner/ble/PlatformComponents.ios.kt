package com.skumar.bluetoothscanner.ble

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSUserDefaults

@OptIn(ExperimentalForeignApi::class)
actual class PlatformComponents actual constructor(platformContext: Any?) {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual val bleScanner: BleScanner = IosBleScanner()

    actual val settings: SettingsStore = object : SettingsStore {
        override fun getInt(key: String, default: Int): Int =
            if (defaults.objectForKey(key) != null) defaults.integerForKey(key).toInt() else default

        override fun setInt(key: String, value: Int) {
            defaults.setInteger(value.toLong(), forKey = key)
        }

        override fun getString(key: String, default: String): String =
            defaults.stringForKey(key) ?: default

        override fun setString(key: String, value: String) {
            defaults.setObject(value, forKey = key)
        }
    }
}

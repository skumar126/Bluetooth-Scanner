package com.skumar.bluetoothscanner.ble

import android.content.Context
import android.content.SharedPreferences

actual class PlatformComponents actual constructor(platformContext: Any?) {
    private val context = (platformContext as Context).applicationContext
    private val preferences: SharedPreferences =
        context.getSharedPreferences("scan_settings", Context.MODE_PRIVATE)

    actual val bleScanner: BleScanner = AndroidBleScanner(context)

    actual val settings: SettingsStore = object : SettingsStore {
        override fun getInt(key: String, default: Int): Int = preferences.getInt(key, default)

        override fun setInt(key: String, value: Int) {
            preferences.edit().putInt(key, value).apply()
        }

        override fun getString(key: String, default: String): String =
            preferences.getString(key, default) ?: default

        override fun setString(key: String, value: String) {
            preferences.edit().putString(key, value).apply()
        }
    }
}

package com.skumar.bluetoothscanner.model

/**
 * Best-guess operating system of a discovered device. BLE advertisements rarely state this
 * directly, so [UNKNOWN] is used whenever there is no usable clue in the advertisement.
 */
enum class DeviceOs(val label: String) {
    WINDOWS("Windows"),
    IOS("iOS"),
    ANDROID("Android"),
    UNKNOWN("Unknown"),
}

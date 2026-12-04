package com.skumar.bluetoothscanner.model

/**
 * Coarse device categories shown in the scan results. The classification is a best guess based
 * on the information a device puts in its advertisements; [UNKNOWN] is used when nothing
 * conclusive is available.
 */
enum class DeviceType(val label: String) {
    PHONE("Phone"),
    HEADPHONES("Headphones"),
    TV("TV"),
    WATCH("Watch"),
    TABLET("Tablet"),
    LAPTOP("Laptop"),
    SPEAKER("Speaker"),
    KEYBOARD("Keyboard"),
    MOUSE("Mouse"),
    CAMERA("Camera"),
    VEHICLE("Vehicle"),
    HEALTH("Health"),
    UNKNOWN("Device"),
}

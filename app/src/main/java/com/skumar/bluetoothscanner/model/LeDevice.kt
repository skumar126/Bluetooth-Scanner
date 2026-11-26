package com.skumar.bluetoothscanner.model

data class LeDevice(
    val address: String,
    val name: String?,
    val rssi: Int,
    val lastSeenMillis: Long,
    val serviceUuids: List<String>,
) {
    val displayName: String
        get() = name?.takeIf { it.isNotBlank() } ?: "Unknown device"
}

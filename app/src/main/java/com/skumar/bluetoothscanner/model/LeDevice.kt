package com.skumar.bluetoothscanner.model

data class LeDevice(
    val address: String,
    val name: String?,
    val rssi: Int,
    val lastSeenMillis: Long,
    val firstSeenMillis: Long = lastSeenMillis,
    val seenCount: Int = 1,
    val serviceUuids: List<String>,
    /** Best-guess category derived from appearance, advertised name and service UUIDs. */
    val deviceType: DeviceType = DeviceType.UNKNOWN,
    /** Best-guess OS derived from the advertised name, manufacturer ID and service UUIDs. */
    val deviceOs: DeviceOs = DeviceOs.UNKNOWN,
    /** Raw GAP appearance value from the advertisement, or 0 when not advertised. */
    val appearance: Int = 0,
) {
    val displayName: String
        get() = name?.takeIf { it.isNotBlank() } ?: "Unknown device"

    /** How long this device has been observed, in milliseconds. */
    val observedMillis: Long
        get() = (lastSeenMillis - firstSeenMillis).coerceAtLeast(0L)

    /**
     * Trust is earned through consistent, repeated advertisements over time
     * (peer-style evidence), mirroring the "performance vs. trust" idea: a
     * device that keeps showing up reliably is more trustworthy than one that
     * only flashes a strong signal once.
     */
    val trustScore: Float
        get() {
            val countComponent = (seenCount.coerceAtMost(10) / 10f)
            val longevityComponent = (observedMillis / 30_000f).coerceIn(0f, 1f)
            return (countComponent * 0.7f + longevityComponent * 0.3f).coerceIn(0f, 1f)
        }

    val trustLevel: String
        get() = when {
            trustScore >= 0.7f -> "High"
            trustScore >= 0.35f -> "Medium"
            else -> "Low"
        }
}
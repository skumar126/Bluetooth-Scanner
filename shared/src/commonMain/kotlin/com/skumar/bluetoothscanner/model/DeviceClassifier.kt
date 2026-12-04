package com.skumar.bluetoothscanner.model

/**
 * Best-effort device type detection from the data available in BLE advertisements.
 *
 * Advertising data is often incomplete: a device may only include its name in some
 * advertisements, or include a Bluetooth SIG "appearance" value in others. Because of that the
 * classifier checks signals in order of reliability and returns [DeviceType.UNKNOWN] when there
 * is nothing to go on. Callers should keep the last non-unknown result for a device.
 */
object DeviceClassifier {

    /**
     * Reads the GAP appearance field (AD type 0x19, little endian) from raw advertisement bytes.
     * Android does not expose a public getter for this value, so it has to be parsed manually.
     */
    fun appearanceFromAdvertisingData(bytes: ByteArray?): Int {
        if (bytes == null) return APPEARANCE_UNKNOWN

        var offset = 0
        while (offset + 1 < bytes.size) {
            val fieldLength = bytes[offset].toInt() and 0xFF
            if (fieldLength == 0 || offset + fieldLength >= bytes.size) break

            val fieldType = bytes[offset + 1].toInt() and 0xFF
            if (fieldType == AD_TYPE_APPEARANCE && fieldLength >= 3) {
                return (bytes[offset + 2].toInt() and 0xFF) or
                    ((bytes[offset + 3].toInt() and 0xFF) shl 8)
            }
            offset += 1 + fieldLength
        }
        return APPEARANCE_UNKNOWN
    }

    fun classify(name: String?, serviceUuids: List<String>, appearance: Int): DeviceType {
        if (appearance != APPEARANCE_UNKNOWN) {
            val fromAppearance = fromAppearance(appearance)
            if (fromAppearance != DeviceType.UNKNOWN) return fromAppearance
        }

        val fromName = fromName(name.orEmpty())
        if (fromName != DeviceType.UNKNOWN) return fromName

        return fromServiceUuids(serviceUuids)
    }

    /**
     * The appearance value is laid out as a 10-bit category and a 6-bit subcategory
     * (Bluetooth SIG, GAP Appearance characteristic).
     */
    private fun fromAppearance(appearance: Int): DeviceType {
        val category = (appearance shr 6) and 0x3FF
        val subcategory = appearance and 0x3F

        return when (category) {
            0x01 -> DeviceType.PHONE // Generic Phone
            0x02 -> if (subcategory == 0x07) DeviceType.TABLET else DeviceType.LAPTOP
            0x03 -> DeviceType.WATCH // Generic Watch / Sports Watch / Smartwatch
            0x05 -> DeviceType.TV // Generic Display
            // Thermometer, heart rate, glucose meter, running/walking and cycling sensors.
            0x0C, 0x0D, 0x10, 0x11, 0x12 -> DeviceType.HEALTH
            0x0F -> when (subcategory) { // Human Interface Device
                0x01 -> DeviceType.KEYBOARD
                0x02 -> DeviceType.MOUSE
                0x05 -> DeviceType.TABLET // digitizer tablet
                else -> DeviceType.UNKNOWN
            }
            0x21 -> DeviceType.SPEAKER // Audio Sink
            0x23 -> DeviceType.VEHICLE // Motorized Vehicle
            0x25 -> DeviceType.HEADPHONES // Wearable Audio Device: earbud, headset, headphones
            0x28 -> DeviceType.TV // Display Equipment: television, monitor, projector
            else -> DeviceType.UNKNOWN
        }
    }

    private fun fromName(name: String): DeviceType {
        if (name.isBlank()) return DeviceType.UNKNOWN
        return NAME_RULES.firstOrNull { (_, pattern) -> pattern.containsMatchIn(name) }?.type
            ?: DeviceType.UNKNOWN
    }

    private fun fromServiceUuids(uuids: List<String>): DeviceType {
        if (uuids.isEmpty()) return DeviceType.UNKNOWN

        // UUIDs are compared as 16-bit values so both the short and the full 128-bit form work.
        val shortIds = uuids.mapNotNull { uuid ->
            val hex = uuid.substringBefore('-').takeLast(4)
            hex.toIntOrNull(16)
        }.toSet()

        return when {
            shortIds.any { it in HEALTH_SERVICE_UUIDS } -> DeviceType.HEALTH
            else -> DeviceType.UNKNOWN
        }
    }

    private data class NameRule(val type: DeviceType, val pattern: Regex)

    private const val APPEARANCE_UNKNOWN = 0
    private const val AD_TYPE_APPEARANCE = 0x19

    // 0x180D heart rate, 0x1818 weight scale, 0x1822 cycling power,
    // 0x1824 indoor cycling, 0x1826 fitness machine.
    private val HEALTH_SERVICE_UUIDS = setOf(0x180D, 0x1818, 0x1822, 0x1824, 0x1826)

    private fun rule(type: DeviceType, pattern: String): NameRule =
        NameRule(type, Regex(pattern, RegexOption.IGNORE_CASE))

    // Ordered from most to least specific: e.g. "Galaxy Watch" must not be read as a phone
    // just because it contains a phone brand.
    private val NAME_RULES = listOf(
        rule(
            DeviceType.HEADPHONES,
            "airpods|headphones?|headsets?|earbuds?|earphones?|buds|wh-\\d|wf-\\d|beats|jabra|soundcore",
        ),
        rule(DeviceType.WATCH, "watch|fitbit|amazfit|mi band|wearable|smartband"),
        rule(
            DeviceType.TV,
            "\\btv\\b|television|chromecast|fire tv|roku|bravia|qled|\\boled\\b|set.top box",
        ),
        rule(DeviceType.TABLET, "tablet|ipad|kindle|surface pro|digitizer"),
        rule(DeviceType.LAPTOP, "laptop|macbook|chromebook|notebook|thinkpad"),
        rule(DeviceType.KEYBOARD, "keyboard|keypad"),
        rule(DeviceType.MOUSE, "mouse|trackpad"),
        rule(
            DeviceType.SPEAKER,
            "speaker|soundbar|homepod|\\becho\\b|sonos|jbl|boombox|soundlink",
        ),
        rule(DeviceType.CAMERA, "camera|gopro|webcam|\\bcam\\b"),
        rule(
            DeviceType.VEHICLE,
            "\\bcar\\b|vehicle|bmw|audi|tesla|toyota|honda|volvo|chevrolet",
        ),
        rule(
            DeviceType.HEALTH,
            "fitness|heart rate|blood pressure|glucose|thermometer|\\bscale\\b|health",
        ),
        rule(
            DeviceType.PHONE,
            "phone|iphone|pixel|galaxy|samsung|oneplus|xiaomi|redmi|motorola|nokia|htc|android",
        ),
    )
}

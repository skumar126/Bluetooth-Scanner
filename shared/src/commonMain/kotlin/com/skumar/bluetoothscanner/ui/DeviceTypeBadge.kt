package com.skumar.bluetoothscanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skumar.bluetoothscanner.model.DeviceType

/** Circular icon badge showing the (best-guess) kind of a discovered device. */
@Composable
fun DeviceTypeBadge(type: DeviceType, modifier: Modifier = Modifier) {
    val icon = when (type) {
        DeviceType.PHONE -> "📱"
        DeviceType.HEADPHONES -> "🎧"
        DeviceType.TV -> "📺"
        DeviceType.WATCH -> "⌚"
        DeviceType.TABLET -> "📟"
        DeviceType.LAPTOP -> "💻"
        DeviceType.SPEAKER -> "🔊"
        DeviceType.KEYBOARD -> "⌨️"
        DeviceType.MOUSE -> "🖱️"
        DeviceType.CAMERA -> "📷"
        DeviceType.VEHICLE -> "🚗"
        DeviceType.HEALTH -> "❤️"
        DeviceType.UNKNOWN -> "❓"
    }

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .semantics { contentDescription = "${type.label} icon" },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = icon, fontSize = 20.sp)
    }
}

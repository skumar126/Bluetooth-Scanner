package com.skumar.bluetoothscanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.skumar.bluetoothscanner.model.DeviceType
import com.skumar.bluetoothscanner.R

/** Circular icon badge showing the (best-guess) kind of a discovered device. */
@Composable
fun DeviceTypeBadge(type: DeviceType, modifier: Modifier = Modifier) {
    val iconRes = when (type) {
        DeviceType.PHONE -> R.drawable.ic_device_phone
        DeviceType.HEADPHONES -> R.drawable.ic_device_headphones
        DeviceType.TV -> R.drawable.ic_device_tv
        DeviceType.WATCH -> R.drawable.ic_device_watch
        DeviceType.TABLET -> R.drawable.ic_device_tablet
        DeviceType.LAPTOP -> R.drawable.ic_device_laptop
        DeviceType.SPEAKER -> R.drawable.ic_device_speaker
        DeviceType.KEYBOARD -> R.drawable.ic_device_keyboard
        DeviceType.MOUSE -> R.drawable.ic_device_mouse
        DeviceType.CAMERA -> R.drawable.ic_device_camera
        DeviceType.VEHICLE -> R.drawable.ic_device_car
        DeviceType.HEALTH -> R.drawable.ic_device_health
        DeviceType.UNKNOWN -> R.drawable.ic_device_unknown
    }

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = "${type.label} icon",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

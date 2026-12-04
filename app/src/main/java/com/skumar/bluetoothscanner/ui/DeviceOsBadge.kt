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
import com.skumar.bluetoothscanner.model.DeviceOs
import com.skumar.bluetoothscanner.R

/** Circular icon badge showing the (best-guess) operating system of a discovered device. */
@Composable
fun DeviceOsBadge(os: DeviceOs, modifier: Modifier = Modifier) {
    val iconRes = when (os) {
        DeviceOs.WINDOWS -> R.drawable.ic_os_windows
        DeviceOs.IOS -> R.drawable.ic_os_ios
        DeviceOs.ANDROID -> R.drawable.ic_os_android
        DeviceOs.UNKNOWN -> R.drawable.ic_device_unknown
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
            contentDescription = "${os.label} icon",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

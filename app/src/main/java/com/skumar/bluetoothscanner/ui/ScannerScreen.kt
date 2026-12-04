package com.skumar.bluetoothscanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skumar.bluetoothscanner.model.DeviceOs
import com.skumar.bluetoothscanner.model.LeDevice
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val devices by viewModel.devices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val permissionGranted by viewModel.permissionGranted.collectAsState()
    val bluetoothEnabled by viewModel.bluetoothEnabled.collectAsState()
    val scanDurationSeconds by viewModel.scanDurationSeconds.collectAsState()
    val filter by viewModel.filter.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val visibleDevices = remember(devices, filter) {
        val query = filter.trim()
        if (query.isEmpty()) {
            devices
        } else {
            devices.filter { device ->
                device.displayName.contains(query, ignoreCase = true) ||
                    device.address.contains(query, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BLE Scanner") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusCard(
                permissionGranted = permissionGranted,
                bluetoothEnabled = bluetoothEnabled,
                isScanning = isScanning,
                scanDurationSeconds = scanDurationSeconds,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        when {
                            !permissionGranted -> onRequestPermissions()
                            !bluetoothEnabled -> onEnableBluetooth()
                            isScanning -> viewModel.stopScan()
                            else -> viewModel.startScan()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (isScanning) "Stop scan" else "Start scan")
                }

                OutlinedButton(
                    onClick = { viewModel.clearDevices() },
                    enabled = devices.isNotEmpty(),
                ) {
                    Text("Clear")
                }
            }

            Text(
                text = "${visibleDevices.size} device(s) found",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (visibleDevices.isEmpty()) {
                EmptyState(isScanning = isScanning, hasFilter = filter.isNotBlank())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = visibleDevices, key = { it.address }) { device ->
                        DeviceRow(device)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    permissionGranted: Boolean,
    bluetoothEnabled: Boolean,
    isScanning: Boolean,
    scanDurationSeconds: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusLine("Bluetooth", if (bluetoothEnabled) "On" else "Off", bluetoothEnabled)
            StatusLine(
                "Permissions",
                if (permissionGranted) "Granted" else "Required",
                permissionGranted,
            )
            StatusLine("Scanning", if (isScanning) "Active" else "Idle", isScanning)
            Text(
                text = "Auto-stop: " + if (scanDurationSeconds > 0) "${scanDurationSeconds}s" else "disabled",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String, ok: Boolean) {
    val color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color,
        )
    }
}

@Composable
private fun EmptyState(isScanning: Boolean, hasFilter: Boolean) {
    val message = when {
        hasFilter -> "No devices match your filter."
        isScanning -> "Scanning for nearby BLE devices…\nThey will appear here as they are found."
        else -> "No devices yet.\nTap \"Start scan\" to find nearby BLE devices."
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DeviceRow(device: LeDevice) {
    val signalStrength = ((device.rssi + 100) / 70f).coerceIn(0f, 1f)
    val signalColor = when {
        device.rssi >= -60 -> Color(0xFF2E7D32)
        device.rssi >= -80 -> Color(0xFFF9A825)
        else -> Color(0xFFC62828)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceOsBadge(device.deviceOs)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${device.deviceType.label} · ${device.deviceOs.label} · ${device.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                TowerSignalIcon(strength = signalStrength, color = signalColor)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${device.rssi} dBm",
                    style = MaterialTheme.typography.labelLarge,
                    color = signalColor,
                )
            }
        }
    }
}

/** Four-bar "tower" signal icon showing signal strength in place of the old progress bar. */
@Composable
private fun TowerSignalIcon(strength: Float, color: Color, modifier: Modifier = Modifier) {
    val activeBars = (strength * 4).roundToInt().coerceIn(0, 4)
    val barHeights = listOf(6.dp, 10.dp, 14.dp, 18.dp)

    Row(
        modifier = modifier
            .height(18.dp)
            .semantics { contentDescription = "Signal strength: $activeBars of 4 bars" },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        barHeights.forEachIndexed { index, barHeight ->
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (index < activeBars) color
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
            )
        }
    }
}

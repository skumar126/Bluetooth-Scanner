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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.skumar.bluetoothscanner.model.LeDevice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
) {
    val devices by viewModel.devices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val permissionGranted by viewModel.permissionGranted.collectAsState()
    val bluetoothEnabled by viewModel.bluetoothEnabled.collectAsState()

    var filter by remember { mutableStateOf("") }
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

            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                label = { Text("Filter by name or MAC address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = device.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${device.rssi} dBm",
                    style = MaterialTheme.typography.labelLarge,
                    color = signalColor,
                )
            }

            Text(
                text = device.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LinearProgressIndicator(
                progress = { signalStrength },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = signalColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

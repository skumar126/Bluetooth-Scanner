package com.skumar.bluetoothscanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E8FF),
    onPrimaryContainer = Color(0xFF0D3C66),
    secondary = Color(0xFF00838F),
    onSecondary = Color.White,
    surfaceVariant = Color(0xFFE8EEF5),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF002B4D),
    primaryContainer = Color(0xFF1B3D63),
    onPrimaryContainer = Color(0xFFD7E8FF),
    secondary = Color(0xFF80DEEA),
    onSecondary = Color(0xFF00363D),
    surfaceVariant = Color(0xFF2A3038),
)

@Composable
fun BluetoothScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
